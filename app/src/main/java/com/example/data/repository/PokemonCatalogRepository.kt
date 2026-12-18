package com.example.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.example.data.local.AbilityEntity
import com.example.data.local.CatalogSyncMetaEntity
import com.example.data.local.MoveEntity
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.PokemonSpeciesEntity
import com.example.data.local.SeedCatalog
import com.example.data.remote.ApiListItem
import com.example.data.remote.PokemonApiParser
import com.example.data.remote.PokemonApiService
import com.example.domain.model.CatalogCachePolicy
import com.example.domain.model.CatalogSyncState
import com.example.domain.model.PokedexCatalogRow
import com.example.domain.model.PokedexFilterState
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.StarterCatalogConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import retrofit2.Response

class PokemonCatalogRepository(
  private val db: PokeRealmDatabase,
  private val api: PokemonApiService,
  val cachePolicy: CatalogCachePolicy = CatalogCachePolicy(),
  private val clock: () -> Long = { System.currentTimeMillis() },
  private val backoffDelay: suspend (Long) -> Unit = { delay(it) },
) {
  private val speciesDao = db.speciesDao()
  private val metaDao = db.catalogSyncMetaDao()
  private val moveAbilityDao = db.moveAbilityDao()

  private val syncMutex = Mutex()
  private val detailInFlightMutex = Mutex()
  private val detailInFlightMap = mutableMapOf<Int, CompletableDeferred<PokemonSpecies?>>()

  private val moveInFlightMutex = Mutex()
  private val moveInFlightMap = mutableMapOf<String, CompletableDeferred<PokemonMove?>>()

  private val abilityInFlightMutex = Mutex()
  private val abilityInFlightMap = mutableMapOf<String, CompletableDeferred<String>>()

  private val _activeSyncProgress = MutableStateFlow(ActiveProgress())

  private data class ActiveProgress(
    val isSyncing: Boolean = false,
    val phaseLabel: String = "",
    val fetchedListCount: Int = 0,
    val totalApiCount: Int = 0,
    val errorMessage: String? = null,
  )

  private data class TypeClassificationResult(
    val membersByPokemonId: Map<Int, MutableList<Pair<Int, String>>>,
    val succeededTypesCount: Int,
  ) {
    val isComplete: Boolean
      get() = succeededTypesCount >= ALL_POKEMON_TYPES.size
  }

  val syncState: Flow<CatalogSyncState> =
    combine(
      metaDao.observeMeta(),
      speciesDao.observeSpeciesCount(),
      speciesDao.observeDetailedCount(),
      _activeSyncProgress,
    ) { meta, cachedCount, detailedCount, active ->
      val resolvedTotal = maxOf(active.totalApiCount, meta?.totalApiCount ?: 0, cachedCount)
      val resolvedListCount =
        if (active.isSyncing && active.fetchedListCount > 0) active.fetchedListCount
        else maxOf(meta?.syncedListCount ?: 0, cachedCount)
      CatalogSyncState(
        isSyncing = active.isSyncing,
        phaseLabel = active.phaseLabel,
        syncedListCount = resolvedListCount,
        totalApiCount = resolvedTotal,
        typesSynced = meta?.typesSynced ?: false,
        detailedCount = detailedCount,
        lastFullSyncAt = meta?.lastFullSyncAt ?: 0L,
        errorMessage = active.errorMessage ?: meta?.lastError,
        isCacheValid = isMetaCacheValid(meta, cachedCount, now = clock()),
      )
    }

  fun observePagedCatalog(filter: PokedexFilterState): Flow<PagingData<PokedexCatalogRow>> =
    Pager(
      config =
        PagingConfig(
          pageSize = 36,
          prefetchDistance = 18,
          initialLoadSize = 54,
          enablePlaceholders = false,
        ),
      pagingSourceFactory = { speciesDao.observePagedCatalog(filter) },
    ).flow.map { pagingData -> pagingData.map { it.toDomain() } }

  suspend fun getCatalogCount(): Int = withContext(Dispatchers.IO) { speciesDao.countSpecies() }

  suspend fun isCatalogCacheValid(now: Long = clock()): Boolean =
    withContext(Dispatchers.IO) {
      val meta = metaDao.getMetaOnce()
      val cachedCount = speciesDao.countSpecies()
      val untypedCount = speciesDao.countUntypedSpecies()
      isMetaCacheValid(meta, cachedCount, untypedCount, now)
    }

  private fun isMetaCacheValid(
    meta: CatalogSyncMetaEntity?,
    cachedSpeciesCount: Int,
    untypedSpeciesCount: Int = 0,
    now: Long,
  ): Boolean {
    if (meta == null) return false
    if (meta.lastFullSyncAt <= 0L) return false
    if (meta.totalApiCount <= 0 || meta.syncedListCount <= 0) return false
    if (meta.syncedListCount < meta.totalApiCount) return false
    if (cachedSpeciesCount < meta.totalApiCount) return false
    if (!meta.typesSynced || meta.typesSyncedCount < ALL_POKEMON_TYPES.size) return false
    val allowedUntypedThreshold = maxOf(25, cachedSpeciesCount / 10)
    if (cachedSpeciesCount > 20 && untypedSpeciesCount > allowedUntypedThreshold) return false
    val age = now - meta.lastFullSyncAt
    return age in 0L until cachePolicy.cacheValidityMs
  }

  /**
   * Cache-first synchronization of the full Pokémon catalog from
   * https://free-api-server.vercel.app/pokemon.
   *
   * Skips all network requests when [catalog_sync_meta] confirms the catalog + all 18 types are
   * present and within [CatalogCachePolicy.cacheValidityMs] unless [forceRefresh] is true.
   */
  suspend fun syncFullCatalog(
    forceRefresh: Boolean = false,
    initialDetailBatchSize: Int = cachePolicy.initialDetailBatchSize,
  ): Result<Int> =
    withContext(Dispatchers.IO) {
      syncMutex.withLock {
        val existingMeta = metaDao.getMetaOnce()
        val existingSpeciesCount = speciesDao.countSpecies()
        val existingUntypedCount = speciesDao.countUntypedSpecies()
        val startTime = clock()

        if (!forceRefresh &&
          existingMeta != null &&
          isMetaCacheValid(existingMeta, existingSpeciesCount, existingUntypedCount, startTime)
        ) {
          val validCount = existingMeta.syncedListCount
          _activeSyncProgress.value =
            ActiveProgress(
              isSyncing = false,
              phaseLabel = "Catalog up to date",
              fetchedListCount = validCount,
              totalApiCount = existingMeta.totalApiCount,
              errorMessage = null,
            )
          return@withLock Result.success(validCount)
        }

        _activeSyncProgress.value =
          ActiveProgress(
            isSyncing = true,
            phaseLabel = "Fetching Pokémon catalog...",
            fetchedListCount = existingMeta?.syncedListCount ?: 0,
            totalApiCount = existingMeta?.totalApiCount ?: 0,
            errorMessage = null,
          )

        var observedTotalCount = existingMeta?.totalApiCount ?: 0
        var observedSyncedCount = existingMeta?.syncedListCount ?: 0
        var observedTypesCount = existingMeta?.typesSyncedCount ?: 0
        var partialTypesSucceeded = existingMeta?.typesSynced ?: false
        val needsTypeRepair =
          existingMeta?.typesSynced != true ||
            (existingSpeciesCount > 20 && existingUntypedCount > maxOf(25, existingSpeciesCount / 10))

        val result: Result<Int> =
          try {
          val collected = LinkedHashMap<Int, ApiListItem>()
          val cachedCatalogEntities =
            if (!forceRefresh && existingMeta != null && existingMeta.totalApiCount > 0 &&
              existingMeta.syncedListCount >= existingMeta.totalApiCount &&
              needsTypeRepair
            ) {
              speciesDao.getAllSpeciesOnce().filter { it.isCatalogSynced }
            } else {
              emptyList()
            }

          val canReuseCompleteList =
            !forceRefresh &&
              existingMeta != null &&
              existingMeta.totalApiCount > 0 &&
              existingMeta.syncedListCount >= existingMeta.totalApiCount &&
              cachedCatalogEntities.size >= existingMeta.totalApiCount &&
              needsTypeRepair

          if (canReuseCompleteList) {
            cachedCatalogEntities.forEach { entity ->
              collected[entity.id] = ApiListItem(name = entity.name, id = entity.id)
            }
            observedTotalCount = maxOf(observedTotalCount, collected.size)
            observedSyncedCount = collected.size
          } else {
            var offset = 0
            var pageIndex = 0
            var totalCount = if (forceRefresh) 0 else (existingMeta?.totalApiCount ?: 0)

            while (true) {
              val pageResp =
                fetchWithRetry { api.getPokemonList(type = "pokemon", limit = PAGE_LIMIT, offset = offset) }
              if (!pageResp.isSuccessful) {
                error("Catalog API HTTP ${pageResp.code()}")
              }
              val rawBody = pageResp.body()?.use { it.string() }.orEmpty()
              val page = PokemonApiParser.parsePokemonPage(rawBody)
              if (page.totalCount > 0) {
                totalCount = maxOf(totalCount, page.totalCount)
                observedTotalCount = maxOf(observedTotalCount, totalCount)
              }
              if (page.results.isEmpty()) {
                if (pageIndex == 0 && totalCount > 0) {
                  error("Empty catalog response from API")
                }
                break
              }

              val pageEntities = mutableListOf<PokemonSpeciesEntity>()
              var addedNewCount = 0
              val batchStamp = clock()
              page.results.forEachIndexed { idx, item ->
                val resolvedId = item.id ?: return@forEachIndexed
                if (!collected.containsKey(resolvedId)) {
                  collected[resolvedId] = item
                  addedNewCount++
                  pageEntities.add(
                    PokemonSpeciesEntity(
                      id = resolvedId,
                      name = item.name,
                      primaryType = null,
                      secondaryType = null,
                      baseHp = null,
                      baseAttack = null,
                      baseDefense = null,
                      baseSpecialAttack = null,
                      baseSpecialDefense = null,
                      baseSpeed = null,
                      height = null,
                      weight = null,
                      spriteUrl = null,
                      artworkUrl = null,
                      baseExp = null,
                      catchRate = null,
                      evolvesToId = null,
                      evolvesToName = null,
                      evolveLevel = null,
                      abilityName = null,
                      abilityDescription = "",
                      abilitiesJson = "[]",
                      description = null,
                      movesJson = "[]",
                      isCatalogSynced = true,
                      isDetailSynced = false,
                      catalogOrder = offset + idx + 1,
                      lastUpdated = batchStamp,
                    )
                  )
                }
              }

              if (pageEntities.isNotEmpty()) {
                speciesDao.mergeCatalogEntriesPreserveDetails(pageEntities)
              }

              observedSyncedCount = collected.size
              pageIndex++
              _activeSyncProgress.value =
                ActiveProgress(
                  isSyncing = true,
                  phaseLabel = "Synced ${collected.size} / ${maxOf(totalCount, collected.size)} Pokémon",
                  fetchedListCount = collected.size,
                  totalApiCount = maxOf(totalCount, collected.size),
                  errorMessage = null,
                )

              if (addedNewCount == 0) break
              offset += page.results.size
              if (page.nextUrl == null && (totalCount <= 0 || collected.size >= totalCount)) break
              if (totalCount > 0 && offset >= totalCount && page.results.size < PAGE_LIMIT) break
            }

            if (collected.isEmpty()) {
              error("Catalog API returned 0 Pokémon")
            }
          }

          val finalListCount = collected.size
          val finalTotalCount = maxOf(observedTotalCount, finalListCount)
          observedSyncedCount = finalListCount
          observedTotalCount = finalTotalCount

          // Phase 2: Classify all catalog entries by Pokémon type (all 18 types required for completion)
          val isCacheExpired =
            existingMeta == null ||
              existingMeta.lastFullSyncAt <= 0L ||
              (startTime - existingMeta.lastFullSyncAt) !in 0L until cachePolicy.cacheValidityMs
          val shouldFetchTypes = forceRefresh || needsTypeRepair || isCacheExpired
          if (shouldFetchTypes && collected.isNotEmpty()) {
            _activeSyncProgress.value =
              ActiveProgress(
                isSyncing = true,
                phaseLabel = "Classifying elemental types...",
                fetchedListCount = finalListCount,
                totalApiCount = finalTotalCount,
                errorMessage = null,
              )
            val typeResult = fetchAllTypeClassifications(collected)
            val typeStamp = clock()
            if (typeResult.membersByPokemonId.isNotEmpty()) {
              val typedEntities =
                collected.entries.mapNotNull { (id, item) ->
                  val slots =
                    typeResult.membersByPokemonId[id]
                      ?.sortedBy { it.first }
                      ?.map { it.second }
                      ?.distinct()
                      .orEmpty()
                  if (slots.isEmpty()) null
                  else {
                    PokemonSpeciesEntity(
                      id = id,
                      name = item.name,
                      primaryType = slots.firstOrNull(),
                      secondaryType = slots.getOrNull(1),
                      baseHp = null,
                      baseAttack = null,
                      baseDefense = null,
                      baseSpecialAttack = null,
                      baseSpecialDefense = null,
                      baseSpeed = null,
                      height = null,
                      weight = null,
                      spriteUrl = null,
                      artworkUrl = null,
                      baseExp = null,
                      catchRate = null,
                      evolvesToId = null,
                      evolvesToName = null,
                      evolveLevel = null,
                      abilityName = null,
                      abilityDescription = "",
                      abilitiesJson = "[]",
                      description = null,
                      movesJson = "[]",
                      isCatalogSynced = true,
                      isDetailSynced = false,
                      catalogOrder = 0, // preserve existing list catalogOrder
                      lastUpdated = typeStamp,
                    )
                  }
                }
              speciesDao.mergeCatalogEntriesPreserveDetails(typedEntities)
            }
            observedTypesCount = typeResult.succeededTypesCount
            partialTypesSucceeded = typeResult.isComplete
            if (!typeResult.isComplete) {
              error("Incomplete type sync (${typeResult.succeededTypesCount}/${ALL_POKEMON_TYPES.size})")
            }
          } else if (existingMeta?.typesSynced == true) {
            observedTypesCount = existingMeta.typesSyncedCount
            partialTypesSucceeded = true
          }

          // Phase 3: Enrich priority classic trio, zone bosses, and an initial batch of catalog entries
          val priorityIds =
            (listOf(1, 4, 7) + SeedCatalog.zones.map { it.bossSpeciesId }).distinct()
          ensureDetailsForIds(priorityIds)
          if (initialDetailBatchSize > 0) {
            enrichNextDetailBatch(initialDetailBatchSize)
          }

          val completedAt = clock()
          val detailedCount = speciesDao.countDetailedSpecies()
          metaDao.upsertMeta(
            CatalogSyncMetaEntity(
              id = 1,
              totalApiCount = finalTotalCount,
              syncedListCount = finalListCount,
              typesSynced = true,
              typesSyncedCount = ALL_POKEMON_TYPES.size,
              detailedCount = detailedCount,
              lastFullSyncAt = completedAt,
              lastError = null,
            )
          )
            Result.success(finalListCount)
          } catch (e: CancellationException) {
            _activeSyncProgress.value =
              _activeSyncProgress.value.copy(
                isSyncing = false,
                phaseLabel = "",
                errorMessage = null,
              )
            throw e
          } catch (e: Exception) {
            Result.failure(e)
          }

        result.onFailure { err ->
          val prev = metaDao.getMetaOnce()
          val cachedTotal = speciesDao.countSpecies()
          val keepPreviousLastFullSyncAt =
            if (forceRefresh && prev != null && prev.lastFullSyncAt > 0L && prev.typesSynced) {
              prev.lastFullSyncAt
            } else {
              0L
            }
          metaDao.upsertMeta(
            CatalogSyncMetaEntity(
              id = 1,
              totalApiCount = maxOf(prev?.totalApiCount ?: 0, observedTotalCount, cachedTotal),
              syncedListCount = maxOf(prev?.syncedListCount ?: 0, observedSyncedCount),
              typesSynced =
                if (forceRefresh && prev?.typesSynced == true && prev.lastFullSyncAt > 0L) true
                else partialTypesSucceeded,
              typesSyncedCount = maxOf(prev?.typesSyncedCount ?: 0, observedTypesCount),
              detailedCount = speciesDao.countDetailedSpecies(),
              lastFullSyncAt = keepPreviousLastFullSyncAt,
              lastError = err.message ?: "Network error during catalog sync",
            )
          )
          _activeSyncProgress.value =
            ActiveProgress(
              isSyncing = false,
              phaseLabel = "",
              fetchedListCount = maxOf(observedSyncedCount, cachedTotal),
              totalApiCount = maxOf(prev?.totalApiCount ?: 0, observedTotalCount, cachedTotal),
              errorMessage = err.message ?: "Sync failed",
            )
        }.onSuccess { count ->
          _activeSyncProgress.value =
            ActiveProgress(
              isSyncing = false,
              phaseLabel = "Synced $count Pokémon",
              fetchedListCount = count,
              totalApiCount = maxOf(observedTotalCount, count),
              errorMessage = null,
            )
        }

        result
      }
    }

  private suspend fun fetchAllTypeClassifications(
    catalog: Map<Int, ApiListItem>,
  ): TypeClassificationResult = coroutineScope {
    val result = HashMap<Int, MutableList<Pair<Int, String>>>(catalog.size)
    val nameToId =
      catalog.entries.associate { (id, item) -> item.name.lowercase().trim() to id }
    var succeededTypes = 0

    ALL_POKEMON_TYPES.chunked(3).forEach { chunk ->
      val parsedChunk =
        chunk
          .map { typeName ->
            async(Dispatchers.IO) {
              val resp =
                try {
                  fetchWithRetry(maxAttempts = 3, initialDelayMs = 450L) {
                    api.getTypeDetail(value = typeName)
                  }
                } catch (e: CancellationException) {
                  throw e
                } catch (_: Exception) {
                  null
                }
              val body = resp?.takeIf { it.isSuccessful }?.body()?.use { it.string() } ?: return@async null
              PokemonApiParser.parseTypeMembers(
                raw = body,
                fallbackTypeName = typeName,
                nameToIdLookup = nameToId,
              )
            }
          }
          .awaitAll()

      for (membership in parsedChunk) {
        if (membership != null) {
          succeededTypes++
          for ((pokemonId, slot) in membership.members) {
            if (catalog.containsKey(pokemonId)) {
              result.getOrPut(pokemonId) { mutableListOf() }.add(slot to membership.typeName)
            }
          }
        }
      }
    }
    TypeClassificationResult(
      membersByPokemonId = result,
      succeededTypesCount = succeededTypes,
    )
  }

  suspend fun ensureDetailsForIds(ids: List<Int>) =
    withContext(Dispatchers.IO) {
      if (ids.isEmpty()) return@withContext
      val existing = speciesDao.getSpeciesByIds(ids).associateBy { it.id }
      val toFetch = ids.distinct().filter { id ->
        val entity = existing[id]
        entity != null && !entity.isDetailSynced
      }
      toFetch.chunked(4).forEach { chunk ->
        coroutineScope {
          chunk.map { id -> async { enrichSpeciesDetail(id) } }.awaitAll()
        }
      }
    }

  suspend fun enrichNextDetailBatch(batchSize: Int = cachePolicy.backgroundDetailBatchSize): Int =
    withContext(Dispatchers.IO) {
      val unsyncedIds = speciesDao.getUnsyncedDetailIds(batchSize)
      if (unsyncedIds.isEmpty()) return@withContext 0
      var count = 0
      unsyncedIds.chunked(4).forEach { chunk ->
        coroutineScope {
          val fetched = chunk.map { id -> async { enrichSpeciesDetail(id) } }.awaitAll()
          count += fetched.count { it != null && it.isDetailSynced }
        }
      }
      val existingMeta = metaDao.getMetaOnce()
      val updatedDetailedCount = speciesDao.countDetailedSpecies()
      if (existingMeta != null && existingMeta.detailedCount != updatedDetailedCount) {
        metaDao.upsertMeta(existingMeta.copy(detailedCount = updatedDetailedCount))
      }
      count
    }

  suspend fun needsDetailOrCacheEnrichment(species: PokemonSpecies): Boolean =
    withContext(Dispatchers.IO) {
      if (!species.isDetailSynced) return@withContext true
      val primaryAbility = species.abilityName
      if (!primaryAbility.isNullOrBlank() && species.abilityDescription.isBlank()) {
        if (moveAbilityDao.getAbility(primaryAbility) == null) return@withContext true
      }
      val topMoves = species.learnableMoves.take(2)
      if (topMoves.any { it.description.isBlank() }) {
        val lowerNames = topMoves.map { it.name.trim().lowercase() }.distinct()
        val cachedMoves = moveAbilityDao.getMovesByLowerNames(lowerNames).associateBy {
          it.name.trim().lowercase()
        }
        if (topMoves.any { it.description.isBlank() && !cachedMoves.containsKey(it.name.trim().lowercase()) }) {
          return@withContext true
        }
      }
      false
    }

  /**
   * Hydrates a [PokemonSpecies] using [moves_cache] and [abilities_cache].
   * When [allowNetwork] is false, reads strictly from Room caches with zero API calls.
   */
  suspend fun hydrateMovesAndAbilities(
    species: PokemonSpecies,
    allowNetwork: Boolean = false,
  ): PokemonSpecies =
    withContext(Dispatchers.IO) {
      var updated = species
      val primaryAbility = updated.abilityName
      if (!primaryAbility.isNullOrBlank() && updated.abilityDescription.isBlank()) {
        val desc = getOrFetchAbilityDescription(primaryAbility, allowNetwork = allowNetwork)
        if (desc.isNotBlank()) {
          updated =
            updated.copy(
              abilityDescription = desc,
              abilities =
                updated.abilities.mapIndexed { idx, ab ->
                  if (idx == 0) ab.copy(description = desc) else ab
                },
            )
        }
      }

      if (updated.learnableMoves.isNotEmpty()) {
        val lowerNames = updated.learnableMoves.map { it.name.trim().lowercase() }.distinct()
        val cachedMoves =
          moveAbilityDao.getMovesByLowerNames(lowerNames).associateBy {
            it.name.trim().lowercase()
          }
        val updatedMoves =
          updated.learnableMoves.mapIndexed { idx, move ->
            val cached = cachedMoves[move.name.trim().lowercase()]
            when {
              cached != null -> cached.toDomain().copy(learnLevel = move.learnLevel)
              allowNetwork && idx < 2 && move.description.isBlank() ->
                getOrFetchMove(move, allowNetwork = true).copy(learnLevel = move.learnLevel)
              else -> move
            }
          }
        updated = updated.copy(learnableMoves = updatedMoves)
      }
      updated
    }

  suspend fun getOrFetchMove(
    fallbackMove: PokemonMove,
    allowNetwork: Boolean = true,
  ): PokemonMove =
    withContext(Dispatchers.IO) {
      val cached = moveAbilityDao.getMove(fallbackMove.name)
      if (cached != null) return@withContext cached.toDomain()
      if (!allowNetwork) return@withContext fallbackMove

      val key = fallbackMove.name.trim().lowercase()
      var isOwner = false
      val deferred: CompletableDeferred<PokemonMove?> =
        moveInFlightMutex.withLock {
          val afterLock = moveAbilityDao.getMove(fallbackMove.name)
          if (afterLock != null) {
            CompletableDeferred<PokemonMove?>(afterLock.toDomain())
          } else {
            val existing = moveInFlightMap[key]
            if (existing != null) {
              existing
            } else {
              isOwner = true
              CompletableDeferred<PokemonMove?>().also { moveInFlightMap[key] = it }
            }
          }
        }

      if (!isOwner) {
        return@withContext deferred.await() ?: fallbackMove
      }

      try {
        val slug = key.replace(" ", "-")
        val moveResp =
          try {
            fetchWithRetry(maxAttempts = 2) { api.getMoveDetail(value = slug) }
          } catch (e: CancellationException) {
            throw e
          } catch (_: Exception) {
            null
          }
        val rawMove = moveResp?.takeIf { it.isSuccessful }?.body()?.use { it.string() }.orEmpty()
        val parsed = PokemonApiParser.parseMoveDetail(rawMove, fallbackMove.name)
        if (parsed != null) {
          moveAbilityDao.upsertMove(
            MoveEntity(
              name = parsed.name,
              type = parsed.type,
              power = parsed.power,
              accuracy = parsed.accuracy,
              pp = parsed.maxPp,
              category = parsed.category,
              description = parsed.description,
              lastUpdated = clock(),
            )
          )
        }
        deferred.complete(parsed)
        parsed ?: fallbackMove
      } catch (e: CancellationException) {
        deferred.cancel(e)
        throw e
      } catch (_: Exception) {
        deferred.complete(null)
        fallbackMove
      } finally {
        moveInFlightMutex.withLock {
          if (moveInFlightMap[key] === deferred) {
            moveInFlightMap.remove(key)
          }
        }
      }
    }

  suspend fun getOrFetchAbilityDescription(
    abilityName: String,
    allowNetwork: Boolean = true,
  ): String =
    withContext(Dispatchers.IO) {
      if (abilityName.isBlank()) return@withContext ""
      val cached = moveAbilityDao.getAbility(abilityName)
      if (cached != null) return@withContext cached.description
      if (!allowNetwork) return@withContext ""

      val key = abilityName.trim().lowercase()
      var isOwner = false
      val deferred =
        abilityInFlightMutex.withLock {
          val afterLock = moveAbilityDao.getAbility(abilityName)
          if (afterLock != null) {
            CompletableDeferred(afterLock.description)
          } else {
            val existing = abilityInFlightMap[key]
            if (existing != null) {
              existing
            } else {
              isOwner = true
              CompletableDeferred<String>().also { abilityInFlightMap[key] = it }
            }
          }
        }

      if (!isOwner) {
        return@withContext deferred.await()
      }

      try {
        val slug = key.replace(" ", "-")
        val abResp =
          try {
            fetchWithRetry(maxAttempts = 2) { api.getAbilityDetail(value = slug) }
          } catch (e: CancellationException) {
            throw e
          } catch (_: Exception) {
            null
          }
        val desc =
          if (abResp != null && abResp.isSuccessful) {
            val rawAb = abResp.body()?.use { it.string() }.orEmpty()
            val parsedDesc = PokemonApiParser.parseAbilityDetail(rawAb)
            moveAbilityDao.upsertAbility(
              AbilityEntity(
                name = abilityName,
                description = parsedDesc,
                lastUpdated = clock(),
              )
            )
            parsedDesc
          } else {
            ""
          }
        deferred.complete(desc)
        desc
      } catch (e: CancellationException) {
        deferred.cancel(e)
        throw e
      } catch (_: Exception) {
        deferred.complete("")
        ""
      } finally {
        abilityInFlightMutex.withLock {
          if (abilityInFlightMap[key] === deferred) {
            abilityInFlightMap.remove(key)
          }
        }
      }
    }

  /**
   * Fetches and caches full species, ability, and top move details from the API on demand.
   * Skips API calls and Room writes if the species and its move/ability caches are already present,
   * unless [forceRefresh] is true. Concurrent callers for the same [speciesId] share one request.
   */
  suspend fun enrichSpeciesDetail(
    speciesId: Int,
    forceRefresh: Boolean = false,
  ): PokemonSpecies? =
    withContext(Dispatchers.IO) {
      val initialEntity = speciesDao.getSpeciesById(speciesId)
      val initialDomain = initialEntity?.toDomain()
      if (!forceRefresh && initialDomain != null && initialDomain.isDetailSynced &&
        !needsDetailOrCacheEnrichment(initialDomain)
      ) {
        return@withContext initialDomain
      }

      var isOwner = false
      val deferred =
        detailInFlightMutex.withLock {
          val existing = detailInFlightMap[speciesId]
          if (existing != null) {
            existing
          } else {
            isOwner = true
            CompletableDeferred<PokemonSpecies?>().also { detailInFlightMap[speciesId] = it }
          }
        }

      if (!isOwner) {
        return@withContext deferred.await()
      }

      try {
        val currentEntity = speciesDao.getSpeciesById(speciesId)
        val currentDomain = currentEntity?.toDomain()
        if (!forceRefresh && currentDomain != null && currentDomain.isDetailSynced &&
          !needsDetailOrCacheEnrichment(currentDomain)
        ) {
          deferred.complete(currentDomain)
          return@withContext currentDomain
        }

        var latest = currentDomain
        if (forceRefresh || latest == null || !latest.isDetailSynced) {
          val detailResp =
            try {
              fetchWithRetry(maxAttempts = 2) { api.getPokemonDetail(value = speciesId.toString()) }
            } catch (e: CancellationException) {
              throw e
            } catch (_: Exception) {
              null
            }
          val raw = detailResp?.takeIf { it.isSuccessful }?.body()?.use { it.string() }.orEmpty()
          if (raw.isNotBlank()) {
            PokemonApiParser.parsePokemonDetail(raw, fallback = latest)?.let { parsed ->
              latest = parsed
            }
          }
        }

        val resolved = latest
        if (resolved == null) {
          deferred.complete(null)
          return@withContext null
        }

        val enriched = hydrateMovesAndAbilities(resolved, allowNetwork = true)

        val changed =
          currentEntity == null ||
            currentDomain == null ||
            hasSpeciesContentChanged(currentDomain, enriched)

        val resultDomain =
          if (changed) {
            val stamped = enriched.copy(lastUpdated = clock())
            speciesDao.upsertSpecies(
              PokemonSpeciesEntity.fromDomain(
                species = stamped,
                catalogOrder = currentEntity?.catalogOrder ?: stamped.id,
              )
            )
            stamped
          } else {
            currentDomain
          }

        deferred.complete(resultDomain)
        resultDomain
      } catch (e: CancellationException) {
        deferred.cancel(e)
        throw e
      } catch (_: Exception) {
        val fallback = speciesDao.getSpeciesById(speciesId)?.toDomain()
        deferred.complete(fallback)
        fallback
      } finally {
        detailInFlightMutex.withLock {
          if (detailInFlightMap[speciesId] === deferred) {
            detailInFlightMap.remove(speciesId)
          }
        }
      }
    }

  private fun hasSpeciesContentChanged(
    previous: PokemonSpecies,
    updated: PokemonSpecies,
  ): Boolean = previous.copy(lastUpdated = 0L) != updated.copy(lastUpdated = 0L)

  internal suspend fun fetchWithRetry(
    maxAttempts: Int = 3,
    initialDelayMs: Long = 350L,
    maxRetryAfterMs: Long = 10_000L,
    call: suspend () -> Response<ResponseBody>,
  ): Response<ResponseBody> {
    var attempt = 0
    var delayMs = initialDelayMs.coerceAtLeast(0L)
    var lastError: Throwable? = null
    while (attempt < maxAttempts) {
      var retryAfterDelayMs: Long? = null
      try {
        val response = call()
        if (response.isSuccessful) {
          return response
        }
        val code = response.code()
        if (code in 400..499 && code != 429 && code != 408) {
          return response
        }
        if (code == 429 || code == 503) {
          retryAfterDelayMs =
            response.headers()["Retry-After"]
              ?.trim()
              ?.toLongOrNull()
              ?.coerceAtLeast(0L)
              ?.let { seconds -> minOf(seconds * 1000L, maxRetryAfterMs) }
        }
        lastError = IllegalStateException("HTTP $code")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        lastError = e
      }
      attempt++
      if (attempt < maxAttempts) {
        val baseWait = retryAfterDelayMs ?: delayMs
        val jitter = if (baseWait > 0L) kotlin.random.Random.nextLong(0L, (baseWait / 4L).coerceIn(1L, 150L) + 1L) else 0L
        backoffDelay(baseWait + jitter)
        delayMs = (delayMs * 2L).coerceAtMost(maxRetryAfterMs)
      }
    }
    throw (lastError ?: IllegalStateException("API request failed"))
  }

  companion object {
    const val PAGE_LIMIT = 200

    val ALL_POKEMON_TYPES: List<String> =
      listOf(
        "normal",
        "fire",
        "water",
        "grass",
        "electric",
        "ice",
        "fighting",
        "poison",
        "ground",
        "flying",
        "psychic",
        "bug",
        "rock",
        "ghost",
        "dragon",
        "dark",
        "steel",
        "fairy",
      )
  }
}
