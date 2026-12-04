package com.example

import android.content.Context
import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.SeedCatalog
import com.example.data.remote.PokemonApiService
import com.example.data.repository.AdventureRepositoryImpl
import com.example.data.repository.GameRepository
import com.example.data.repository.PokemonCatalogRepository
import com.example.data.worker.CatalogSyncScheduler
import com.example.domain.model.CatalogCachePolicy
import com.example.domain.model.PokedexDiscoveryFilter
import com.example.domain.model.PokedexFilterState
import com.example.domain.model.PokedexSortOrder
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CatalogCacheRobolectricTest {

  private lateinit var context: Context
  private lateinit var db: PokeRealmDatabase
  private lateinit var fakeApi: CountingFakePokemonApiService
  private var fakeNowMs: Long = 1_700_000_000_000L

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, PokeRealmDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    fakeApi = CountingFakePokemonApiService()
    fakeNowMs = 1_700_000_000_000L
  }

  @After
  fun tearDown() {
    db.close()
  }

  private fun newRepository(
    policy: CatalogCachePolicy = CatalogCachePolicy(initialDetailBatchSize = 0),
  ): PokemonCatalogRepository =
    PokemonCatalogRepository(
      db = db,
      api = fakeApi,
      cachePolicy = policy,
      clock = { fakeNowMs },
    )

  @Test
  fun `first launch syncs full paginated catalog and 18 types, second launch performs zero listing or type API calls`() =
    runTest {
      val firstLaunchRepo = newRepository()
      assertFalse(firstLaunchRepo.isCatalogCacheValid())

      val firstSync = firstLaunchRepo.syncFullCatalog(forceRefresh = false, initialDetailBatchSize = 0)
      assertTrue(firstSync.isSuccess)
      assertEquals(5, db.speciesDao().countSpecies())
      assertEquals(2, fakeApi.listCalls.get()) // 2 pages
      assertEquals(18, fakeApi.typeCalls.get()) // all 18 types

      val meta = db.catalogSyncMetaDao().getMetaOnce()
      assertNotNull(meta)
      assertTrue(meta!!.typesSynced)
      assertEquals(18, meta.typesSyncedCount)
      assertEquals(fakeNowMs, meta.lastFullSyncAt)
      assertTrue(firstLaunchRepo.isCatalogCacheValid())

      // Reset counters and simulate cold second launch with a brand-new repository on same DB
      fakeApi.resetCounts()
      fakeNowMs += 3_600_000L // 1 hour later (well within 30-day TTL)

      val secondLaunchRepo = newRepository()
      assertTrue(secondLaunchRepo.isCatalogCacheValid())
      val secondSync = secondLaunchRepo.syncFullCatalog(forceRefresh = false, initialDetailBatchSize = 0)
      assertTrue(secondSync.isSuccess)
      assertEquals(5, secondSync.getOrNull())
      assertEquals(0, fakeApi.listCalls.get())
      assertEquals(0, fakeApi.typeCalls.get())
      assertEquals(0, fakeApi.detailCalls.get())
    }

  @Test
  fun `reopening detail screen triggers zero detail move ability calls and zero Room writes once cached`() =
    runTest {
      val repo = newRepository()
      assertTrue(repo.syncFullCatalog(forceRefresh = false, initialDetailBatchSize = 0).isSuccess)
      fakeApi.resetCounts()

      // First view enriches species #25 Pikachu + Static ability + Thunderbolt/Quick Attack
      val firstView = repo.enrichSpeciesDetail(25)
      assertNotNull(firstView)
      assertTrue(firstView!!.isDetailSynced)
      assertEquals(1, fakeApi.detailCalls.get())
      assertEquals(1, fakeApi.abilityCalls.get())
      assertEquals(2, fakeApi.moveCalls.get())

      val storedAfterFirst = db.speciesDao().getSpeciesById(25)!!
      val firstStamp = storedAfterFirst.lastUpdated

      // Advance clock and reopen detail screen multiple times
      fakeApi.resetCounts()
      fakeNowMs += 10_000L

      assertFalse(repo.needsDetailOrCacheEnrichment(storedAfterFirst.toDomain()))
      val secondView = repo.enrichSpeciesDetail(25)
      val thirdView = repo.enrichSpeciesDetail(25)

      assertEquals(firstView.displayName, secondView?.displayName)
      assertEquals(firstView.abilityDescription, thirdView?.abilityDescription)
      assertEquals(0, fakeApi.detailCalls.get())
      assertEquals(0, fakeApi.abilityCalls.get())
      assertEquals(0, fakeApi.moveCalls.get())
      // Verify Room row was NOT rewritten on cached revisit
      assertEquals(firstStamp, db.speciesDao().getSpeciesById(25)!!.lastUpdated)
    }

  @Test
  fun `search, sort, type filter, discovery filter, and offline battle encounter operate strictly from Room`() =
    runTest {
      val catalogRepo = newRepository()
      assertTrue(catalogRepo.syncFullCatalog(forceRefresh = false, initialDetailBatchSize = 0).isSuccess)
      assertNotNull(catalogRepo.enrichSpeciesDetail(25))
      assertNotNull(catalogRepo.enrichSpeciesDetail(4))

      val gameRepo = GameRepository(db, fakeApi, catalogRepo)
      gameRepo.markPokedexSeenAndCaught(speciesId = 25, caught = true)
      gameRepo.markPokedexSeenAndCaught(speciesId = 4, caught = false)

      // Go strictly offline
      fakeApi.resetCounts()
      fakeApi.offlineMode = true

      // Filter & sort from Room PagingSource while offline
      val fireDesc =
        db.speciesDao().observePagedCatalog(
          PokedexFilterState(typeFilter = "fire", sortOrder = PokedexSortOrder.NAME_DESC)
        )
      val firePage =
        fireDesc.load(PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false))
          as PagingSource.LoadResult.Page
      assertEquals(listOf("charmander"), firePage.data.map { it.species.name })

      val queryPage =
        db.speciesDao().observePagedCatalog(
          PokedexFilterState(query = "pika", discoveryFilter = PokedexDiscoveryFilter.CAPTURED)
        ).load(PagingSource.LoadParams.Refresh(key = null, loadSize = 20, placeholdersEnabled = false))
          as PagingSource.LoadResult.Page
      assertEquals(listOf(25), queryPage.data.map { it.species.id })

      // Hydrate detail and run offline wild & adventure encounters with 0 API calls
      val offlinePikachu = db.speciesDao().getSpeciesById(25)!!.toDomain()
      val hydrated = catalogRepo.hydrateMovesAndAbilities(offlinePikachu, allowNetwork = false)
      assertTrue(hydrated.abilityDescription.isNotBlank())
      assertTrue(hydrated.learnableMoves.first().description.isNotBlank())

      val wildEncounter =
        gameRepo.pickWildEncounterSpecies(SeedCatalog.zoneById("ember_ridge"), enrichOnline = false)
      assertNotNull(wildEncounter)

      val adventureRepo = AdventureRepositoryImpl(db, catalogRepo)
      val advMon = adventureRepo.resolveSpeciesForEncounter(25, enrichOnline = false)
      assertEquals(25, advMon.id)
      assertEquals(0, fakeApi.listCalls.get())
      assertEquals(0, fakeApi.detailCalls.get())
      assertEquals(0, fakeApi.moveCalls.get())
      assertEquals(0, fakeApi.abilityCalls.get())
    }

  @Test
  fun `manual force refresh preserves enriched details, catalog order, and discovered status without duplicates`() =
    runTest {
      val catalogRepo = newRepository()
      assertTrue(catalogRepo.syncFullCatalog(forceRefresh = false, initialDetailBatchSize = 0).isSuccess)
      val enrichedPikachu = catalogRepo.enrichSpeciesDetail(25)!!
      assertTrue(enrichedPikachu.isDetailSynced)

      val gameRepo = GameRepository(db, fakeApi, catalogRepo)
      gameRepo.markPokedexSeenAndCaught(speciesId = 25, caught = true)

      val beforeEntity = db.speciesDao().getSpeciesById(25)!!
      fakeApi.resetCounts()
      fakeNowMs += 5_000L

      val forced = catalogRepo.syncFullCatalog(forceRefresh = true, initialDetailBatchSize = 0)
      assertTrue(forced.isSuccess)
      assertEquals(2, fakeApi.listCalls.get())
      assertEquals(18, fakeApi.typeCalls.get())
      assertEquals(5, db.speciesDao().countSpecies()) // no duplicates

      val afterEntity = db.speciesDao().getSpeciesById(25)!!
      assertTrue(afterEntity.isDetailSynced)
      assertEquals(beforeEntity.baseHp, afterEntity.baseHp)
      assertEquals(beforeEntity.movesJson, afterEntity.movesJson)
      assertEquals(beforeEntity.catalogOrder, afterEntity.catalogOrder)
      assertTrue(db.pokedexDao().getEntry(25)?.caught == true)
      assertNull(db.pokedexDao().getEntry(1))
    }

  @Test
  fun `cache expiration after configurable 30-day TTL triggers refresh`() =
    runTest {
      val repo = newRepository(CatalogCachePolicy(cacheValidityMs = CatalogCachePolicy.DEFAULT_CACHE_TTL_MS))
      assertTrue(repo.syncFullCatalog(forceRefresh = false, initialDetailBatchSize = 0).isSuccess)
      assertTrue(repo.isCatalogCacheValid())

      // Day 29: still valid
      fakeNowMs += 29L * 24L * 60L * 60L * 1000L
      assertTrue(repo.isCatalogCacheValid())
      fakeApi.resetCounts()
      assertTrue(repo.syncFullCatalog(forceRefresh = false, initialDetailBatchSize = 0).isSuccess)
      assertEquals(0, fakeApi.listCalls.get())

      // Day 30 + 1ms: expired -> triggers refresh
      fakeNowMs += 1L * 24L * 60L * 60L * 1000L + 1L
      assertFalse(repo.isCatalogCacheValid())
      assertTrue(repo.syncFullCatalog(forceRefresh = false, initialDetailBatchSize = 0).isSuccess)
      assertEquals(2, fakeApi.listCalls.get())
      assertEquals(18, fakeApi.typeCalls.get())
      assertTrue(repo.isCatalogCacheValid())
    }

  @Test
  fun `partial sync failures do not mark cache fresh and recover cleanly on retry`() =
    runTest {
      // Case A: Page 2 fails -> incomplete pagination
      fakeApi.failListOffset = 3
      val repo = newRepository()
      val failedPageRes = repo.syncFullCatalog(forceRefresh = false, initialDetailBatchSize = 0)
      assertTrue(failedPageRes.isFailure)
      assertFalse(repo.isCatalogCacheValid())
      assertEquals(0L, db.catalogSyncMetaDao().getMetaOnce()?.lastFullSyncAt ?: 0L)
      assertEquals(3, db.speciesDao().countSpecies()) // Page 1 cached safely

      // Case B: Pagination recovers, but 1 of 18 type calls ("fire") fails -> typesSynced must stay false
      fakeApi.failListOffset = null
      fakeApi.failTypeName = "fire"
      val failedTypeRes = repo.syncFullCatalog(forceRefresh = false, initialDetailBatchSize = 0)
      assertTrue(failedTypeRes.isFailure)
      val metaAfterPartialTypes = db.catalogSyncMetaDao().getMetaOnce()!!
      assertFalse(metaAfterPartialTypes.typesSynced)
      assertEquals(17, metaAfterPartialTypes.typesSyncedCount)
      assertEquals(0L, metaAfterPartialTypes.lastFullSyncAt)
      assertFalse(repo.isCatalogCacheValid())
      assertEquals(5, db.speciesDao().countSpecies())

      // Case C: Type API recovers -> retry completes types WITHOUT re-fetching paginated listing
      fakeApi.resetCounts()
      fakeApi.failTypeName = null
      val recovered = repo.syncFullCatalog(forceRefresh = false, initialDetailBatchSize = 0)
      assertTrue(recovered.isSuccess)
      assertEquals(0, fakeApi.listCalls.get()) // reused complete paginated list already in Room
      assertEquals(18, fakeApi.typeCalls.get())
      assertTrue(repo.isCatalogCacheValid())
      assertTrue(db.catalogSyncMetaDao().getMetaOnce()!!.typesSynced)
    }

  @Test
  fun `concurrent move and ability requests are deduplicated and reused by battle encounters`() =
    runTest {
      val repo = newRepository()
      assertTrue(repo.syncFullCatalog(forceRefresh = false, initialDetailBatchSize = 0).isSuccess)
      fakeApi.resetCounts()
      fakeApi.moveDelayMs = 60L
      fakeApi.abilityDelayMs = 60L

      // Ivysaur (#2) and Venusaur (#3) are NOT in priorityIds, and both share Chlorophyll + Razor Leaf + Solar Beam
      val results =
        listOf(2, 3)
          .map { id -> async { repo.enrichSpeciesDetail(id) } }
          .awaitAll()

      assertEquals(2, results.filterNotNull().size)
      assertEquals(2, fakeApi.detailCalls.get())
      // Single-flight deduplication guarantees 1 ability fetch and 1 fetch per shared move across concurrent species
      assertEquals(1, fakeApi.abilityCallsBySlug["chlorophyll"]?.get() ?: 0)
      assertEquals(1, fakeApi.moveCallsBySlug["razor-leaf"]?.get() ?: 0)
      assertEquals(1, fakeApi.moveCallsBySlug["solar-beam"]?.get() ?: 0)

      // Subsequent battle / encounter creation reuses moves_cache & abilities_cache with 0 network calls
      fakeApi.resetCounts()
      val gameRepo = GameRepository(db, fakeApi, repo)
      gameRepo.startNewGame("Ashwin", starterSpeciesId = 1)
      val starter = db.ownedPokemonDao().getPartyOnce().first().toDomain()
      assertTrue(starter.moves.any { it.description.isNotBlank() })
      val advRepo = AdventureRepositoryImpl(db, repo)
      val cachedEnemy = advRepo.resolveSpeciesForEncounter(2, enrichOnline = true)
      assertEquals(2, cachedEnemy.id)
      assertTrue(cachedEnemy.abilityDescription.isNotBlank())
      assertTrue(cachedEnemy.learnableMoves.first().description.isNotBlank())
      assertEquals(0, fakeApi.moveCalls.get())
      assertEquals(0, fakeApi.abilityCalls.get())
      assertEquals(0, fakeApi.detailCalls.get())
    }

  @Test
  fun `workManager scheduler skips immediate one-time sync when cache is valid`() {
    runCatching {
      WorkManager.initialize(context, Configuration.Builder().build())
    }
    val wm = WorkManager.getInstance(context)
    wm.cancelAllWork().result.get()

    CatalogSyncScheduler.scheduleInitialAndPeriodicSync(
      context = context,
      shouldRunImmediateSync = false,
      policy = CatalogCachePolicy(periodicSyncIntervalDays = 7L),
    )
    val skippedOneTime = wm.getWorkInfosForUniqueWork(CatalogSyncScheduler.UNIQUE_ONE_TIME_WORK).get()
    assertTrue(skippedOneTime.isEmpty())
    val periodic = wm.getWorkInfosForUniqueWork(CatalogSyncScheduler.UNIQUE_PERIODIC_WORK).get()
    assertEquals(1, periodic.size)
    assertEquals(WorkInfo.State.ENQUEUED, periodic.first().state)

    CatalogSyncScheduler.scheduleInitialAndPeriodicSync(
      context = context,
      shouldRunImmediateSync = true,
      policy = CatalogCachePolicy(periodicSyncIntervalDays = 7L),
    )
    val enqueuedOneTime = wm.getWorkInfosForUniqueWork(CatalogSyncScheduler.UNIQUE_ONE_TIME_WORK).get()
    assertEquals(1, enqueuedOneTime.size)
  }

  @Test
  fun `api base url normalization strips pokemon suffix and prevents double path`() {
    assertEquals(
      "https://free-api-server.vercel.app/",
      PokemonApiService.normalizeBaseUrl("https://free-api-server.vercel.app/pokemon"),
    )
    assertEquals(
      "https://free-api-server.vercel.app/",
      PokemonApiService.normalizeBaseUrl("https://free-api-server.vercel.app/pokemon/"),
    )
    assertEquals(
      "https://free-api-server.vercel.app/",
      PokemonApiService.normalizeBaseUrl("https://free-api-server.vercel.app/"),
    )
  }

  @Test
  fun `all 115 fire-type pokemon are classified and repairs stale untyped catalog metadata`() =
    runTest {
      val fireIds = (1..115).toList()
      val nonFireIds = (116..220).toList()
      val allIds = fireIds + nonFireIds

      val bulkApi =
        object : PokemonApiService {
          val listRequests = AtomicInteger(0)
          val typeRequests = AtomicInteger(0)

          override suspend fun getPokemonList(type: String, limit: Int, offset: Int): Response<ResponseBody> {
            listRequests.incrementAndGet()
            val slice = allIds.drop(offset).take(limit)
            val next =
              if (offset + slice.size < allIds.size) {
                """"https://free-api-server.vercel.app/pokemon?offset=${offset + slice.size}&limit=$limit""""
              } else {
                "null"
              }
            val resultsJson =
              slice.joinToString(",") { id ->
                """{"name":"poke-$id","url":"https://pokeapi.co/api/v2/pokemon/$id/"}"""
              }
            val json = """{"data":{"count":${allIds.size},"next":$next,"results":[$resultsJson]}}"""
            return Response.success(json.toResponseBody("application/json".toMediaType()))
          }

          override suspend fun getPokemonDetail(type: String, value: String): Response<ResponseBody> =
            Response.error(404, "unused".toResponseBody("text/plain".toMediaType()))

          override suspend fun getMoveDetail(type: String, value: String): Response<ResponseBody> =
            Response.error(404, "unused".toResponseBody("text/plain".toMediaType()))

          override suspend fun getAbilityDetail(type: String, value: String): Response<ResponseBody> =
            Response.error(404, "unused".toResponseBody("text/plain".toMediaType()))

          override suspend fun getTypeDetail(type: String, value: String): Response<ResponseBody> {
            typeRequests.incrementAndGet()
            val members =
              when (value) {
                "fire" ->
                  fireIds.joinToString(",") { id ->
                    """{"pokemon":{"name":"poke-$id","url":"https://pokeapi.co/api/v2/pokemon/$id/"},"slot":1}"""
                  }
                "water" ->
                  nonFireIds.joinToString(",") { id ->
                    """{"pokemon":{"name":"poke-$id","url":"https://pokeapi.co/api/v2/pokemon/$id/"},"slot":1}"""
                  }
                else -> ""
              }
            return Response.success("""{"data":{"name":"$value","pokemon":[$members]}}""".toResponseBody("application/json".toMediaType()))
          }
        }

      // Simulate a stale partial DB state: all 220 rows exist, meta wrongly says typesSynced=true,
      // yet only 6 Fire-type rows have primaryType="fire" and the remaining 109 Fire rows are untyped.
      db.speciesDao().upsertAllSpecies(
        allIds.map { id ->
          com.example.data.local.PokemonSpeciesEntity(
            id = id,
            name = "poke-$id",
            primaryType = if (id <= 6) "fire" else null,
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
            catalogOrder = id,
            lastUpdated = fakeNowMs,
          )
        }
      )
      db.catalogSyncMetaDao().upsertMeta(
        com.example.data.local.CatalogSyncMetaEntity(
          id = 1,
          totalApiCount = allIds.size,
          syncedListCount = allIds.size,
          typesSynced = true,
          typesSyncedCount = 18,
          detailedCount = 0,
          lastFullSyncAt = fakeNowMs,
          lastError = null,
        )
      )

      val repo =
        PokemonCatalogRepository(
          db = db,
          api = bulkApi,
          cachePolicy = CatalogCachePolicy(initialDetailBatchSize = 0),
          clock = { fakeNowMs },
        )

      // Repository detects untyped catalog gap, invalidates stale cache flag, and repairs all 18 types
      assertFalse(repo.isCatalogCacheValid())
      val syncRes = repo.syncFullCatalog(forceRefresh = false, initialDetailBatchSize = 0)
      assertTrue(syncRes.isSuccess)
      assertEquals(0, bulkApi.listRequests.get()) // reuses existing complete list in Room
      assertEquals(18, bulkApi.typeRequests.get())
      assertTrue(repo.isCatalogCacheValid())

      val firePagingSource =
        db.speciesDao().observePagedCatalog(PokedexFilterState(typeFilter = "fire"))
      val firePage =
        firePagingSource.load(
          PagingSource.LoadParams.Refresh(key = null, loadSize = 200, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
      assertEquals(115, firePage.data.size)
    }

  private class CountingFakePokemonApiService : PokemonApiService {
    val listCalls = AtomicInteger(0)
    val detailCalls = AtomicInteger(0)
    val moveCalls = AtomicInteger(0)
    val abilityCalls = AtomicInteger(0)
    val typeCalls = AtomicInteger(0)
    val moveCallsBySlug = ConcurrentHashMap<String, AtomicInteger>()
    val abilityCallsBySlug = ConcurrentHashMap<String, AtomicInteger>()

    var offlineMode: Boolean = false
    var failListOffset: Int? = null
    var failTypeName: String? = null
    var moveDelayMs: Long = 0L
    var abilityDelayMs: Long = 0L

    fun resetCounts() {
      listCalls.set(0)
      detailCalls.set(0)
      moveCalls.set(0)
      abilityCalls.set(0)
      typeCalls.set(0)
      moveCallsBySlug.clear()
      abilityCallsBySlug.clear()
    }

    override suspend fun getPokemonList(type: String, limit: Int, offset: Int): Response<ResponseBody> {
      if (offlineMode) throw IOException("Offline")
      listCalls.incrementAndGet()
      if (failListOffset == offset) {
        return Response.error(503, "Unavailable".toResponseBody("text/plain".toMediaType()))
      }
      val json =
        when (offset) {
          0 ->
            """
            {"data":{"count":5,"next":"https://pokeapi.co/api/v2/pokemon?offset=2&limit=2","results":[
              {"name":"bulbasaur","url":"https://pokeapi.co/api/v2/pokemon/1/"},
              {"name":"ivysaur","url":"https://pokeapi.co/api/v2/pokemon/2/"},
              {"name":"venusaur","url":"https://pokeapi.co/api/v2/pokemon/3/"}
            ]}}
            """.trimIndent()
          2, 3 ->
            """
            {"data":{"count":5,"next":null,"results":[
              {"name":"charmander","url":"https://pokeapi.co/api/v2/pokemon/4/"},
              {"name":"pikachu","url":"https://pokeapi.co/api/v2/pokemon/25/"}
            ]}}
            """.trimIndent()
          else -> """{"data":{"count":5,"next":null,"results":[]}}"""
        }
      return Response.success(json.toResponseBody("application/json".toMediaType()))
    }

    override suspend fun getPokemonDetail(type: String, value: String): Response<ResponseBody> {
      if (offlineMode) throw IOException("Offline")
      detailCalls.incrementAndGet()
      val id = value.toIntOrNull() ?: 25
      val (name, typeName, ability, movesJson) =
        when (id) {
          1 -> Quad("bulbasaur", "grass", "overgrow", """[{"move":{"name":"tackle"}},{"move":{"name":"vine-whip"}}]""")
          2 -> Quad("ivysaur", "grass", "chlorophyll", """[{"move":{"name":"razor-leaf"}},{"move":{"name":"solar-beam"}}]""")
          3 -> Quad("venusaur", "grass", "chlorophyll", """[{"move":{"name":"razor-leaf"}},{"move":{"name":"solar-beam"}}]""")
          4 -> Quad("charmander", "fire", "blaze", """[{"move":{"name":"scratch"}},{"move":{"name":"ember"}}]""")
          else -> Quad("pikachu", "electric", "static", """[{"move":{"name":"thunder-shock"}},{"move":{"name":"quick-attack"}}]""")
        }
      val json =
        """
        {
          "id": $id,
          "name": "$name",
          "height": 7,
          "weight": 90,
          "base_experience": 112,
          "types": [{"slot": 1, "type": {"name": "$typeName"}}],
          "stats": [
            {"base_stat": 45, "stat": {"name": "hp"}},
            {"base_stat": 55, "stat": {"name": "attack"}},
            {"base_stat": 40, "stat": {"name": "defense"}},
            {"base_stat": 65, "stat": {"name": "special-attack"}},
            {"base_stat": 50, "stat": {"name": "special-defense"}},
            {"base_stat": 90, "stat": {"name": "speed"}}
          ],
          "abilities": [{"is_hidden": false, "slot": 1, "ability": {"name": "$ability"}}],
          "moves": $movesJson
        }
        """.trimIndent()
      return Response.success(json.toResponseBody("application/json".toMediaType()))
    }

    override suspend fun getMoveDetail(type: String, value: String): Response<ResponseBody> {
      if (offlineMode) throw IOException("Offline")
      if (moveDelayMs > 0L) delay(moveDelayMs)
      moveCalls.incrementAndGet()
      moveCallsBySlug.computeIfAbsent(value.lowercase()) { AtomicInteger(0) }.incrementAndGet()
      val json =
        """
        {
          "name": "$value",
          "type": {"name": "electric"},
          "power": 40,
          "accuracy": 100,
          "pp": 30,
          "damage_class": {"name": "physical"},
          "effect_entries": [{"language": {"name": "en"}, "short_effect": "Inflicts regular damage using $value."}]
        }
        """.trimIndent()
      return Response.success(json.toResponseBody("application/json".toMediaType()))
    }

    override suspend fun getAbilityDetail(type: String, value: String): Response<ResponseBody> {
      if (offlineMode) throw IOException("Offline")
      if (abilityDelayMs > 0L) delay(abilityDelayMs)
      abilityCalls.incrementAndGet()
      abilityCallsBySlug.computeIfAbsent(value.lowercase()) { AtomicInteger(0) }.incrementAndGet()
      val json =
        """
        {
          "effect_entries": [{"language": {"name": "en"}, "short_effect": "Powers up signature moves for $value."}]
        }
        """.trimIndent()
      return Response.success(json.toResponseBody("application/json".toMediaType()))
    }

    override suspend fun getTypeDetail(type: String, value: String): Response<ResponseBody> {
      if (offlineMode) throw IOException("Offline")
      typeCalls.incrementAndGet()
      if (failTypeName == value) {
        return Response.error(503, "Type Unavailable".toResponseBody("text/plain".toMediaType()))
      }
      val members =
        when (value) {
          "grass" -> """[{"pokemon":{"name":"bulbasaur","url":".../1/"},"slot":1},{"pokemon":{"name":"ivysaur","url":".../2/"},"slot":1},{"pokemon":{"name":"venusaur","url":".../3/"},"slot":1}]"""
          "fire" -> """[{"pokemon":{"name":"charmander","url":".../4/"},"slot":1}]"""
          "electric" -> """[{"pokemon":{"name":"pikachu","url":".../25/"},"slot":1}]"""
          else -> "[]"
        }
      return Response.success("""{"data":{"name":"$value","pokemon":$members}}""".toResponseBody("application/json".toMediaType()))
    }

    private data class Quad(val name: String, val type: String, val ability: String, val movesJson: String)
  }
}
