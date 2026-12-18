package com.example.data.local

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import com.example.domain.model.PokedexDiscoveryFilter
import com.example.domain.model.PokedexFilterState
import com.example.domain.model.PokedexSortOrder
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeciesDao {
  @Query("SELECT * FROM pokemon_species ORDER BY id ASC")
  fun observeAllSpecies(): Flow<List<PokemonSpeciesEntity>>

  @Query("SELECT * FROM pokemon_species ORDER BY id ASC")
  suspend fun getAllSpeciesOnce(): List<PokemonSpeciesEntity>

  @Query("SELECT * FROM pokemon_species WHERE id = :id LIMIT 1")
  suspend fun getSpeciesById(id: Int): PokemonSpeciesEntity?

  @Query("SELECT * FROM pokemon_species WHERE id IN (:ids) ORDER BY id ASC")
  suspend fun getSpeciesByIds(ids: List<Int>): List<PokemonSpeciesEntity>

  @Query("SELECT * FROM pokemon_species WHERE id IN (:ids) ORDER BY id ASC")
  fun observeSpeciesByIds(ids: List<Int>): Flow<List<PokemonSpeciesEntity>>

  @Query("SELECT * FROM pokemon_species WHERE LOWER(name) = LOWER(:name) LIMIT 1")
  suspend fun getSpeciesByName(name: String): PokemonSpeciesEntity?

  @Query("SELECT COUNT(*) FROM pokemon_species")
  suspend fun countSpecies(): Int

  @Query("SELECT COUNT(*) FROM pokemon_species")
  fun observeSpeciesCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM pokemon_species WHERE isDetailSynced = 1")
  suspend fun countDetailedSpecies(): Int

  @Query("SELECT COUNT(*) FROM pokemon_species WHERE isDetailSynced = 1")
  fun observeDetailedCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM pokemon_species WHERE primaryType IS NULL OR primaryType = ''")
  suspend fun countUntypedSpecies(): Int

  @Query("SELECT id FROM pokemon_species WHERE isDetailSynced = 0 ORDER BY id ASC LIMIT :limit")
  suspend fun getUnsyncedDetailIds(limit: Int): List<Int>

  @RawQuery(observedEntities = [PokemonSpeciesEntity::class, PokedexEntryEntity::class])
  fun observePagedCatalogRaw(query: SupportSQLiteQuery): PagingSource<Int, PokedexCatalogEntity>

  fun observePagedCatalog(filter: PokedexFilterState): PagingSource<Int, PokedexCatalogEntity> {
    val conditions = mutableListOf<String>()
    val args = mutableListOf<Any>()

    val trimmedQuery = filter.query.trim().removePrefix("#")
    if (trimmedQuery.isNotEmpty()) {
      conditions.add("(LOWER(s.name) LIKE ? OR CAST(s.id AS TEXT) LIKE ?)")
      val likeArg = "%${trimmedQuery.lowercase()}%"
      args.add(likeArg)
      args.add("%$trimmedQuery%")
    }

    val typeFilter = filter.typeFilter?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    if (typeFilter != null) {
      conditions.add("(LOWER(s.primaryType) = ? OR LOWER(s.secondaryType) = ?)")
      args.add(typeFilter)
      args.add(typeFilter)
    }

    when (filter.discoveryFilter) {
      PokedexDiscoveryFilter.ALL -> Unit
      PokedexDiscoveryFilter.DISCOVERED -> conditions.add("p.seen = 1")
      PokedexDiscoveryFilter.CAPTURED -> conditions.add("p.caught = 1")
      PokedexDiscoveryFilter.CATALOG_ONLY ->
        conditions.add("((p.seen IS NULL OR p.seen = 0) AND (p.caught IS NULL OR p.caught = 0))")
    }

    val whereClause = if (conditions.isEmpty()) "" else "WHERE ${conditions.joinToString(" AND ")}"
    val orderByClause =
      when (filter.sortOrder) {
        PokedexSortOrder.ID_ASC -> "ORDER BY s.id ASC"
        PokedexSortOrder.ID_DESC -> "ORDER BY s.id DESC"
        PokedexSortOrder.NAME_ASC -> "ORDER BY LOWER(s.name) ASC, s.id ASC"
        PokedexSortOrder.NAME_DESC -> "ORDER BY LOWER(s.name) DESC, s.id ASC"
      }

    val sql =
      """
      SELECT s.*, p.seen AS seen, p.caught AS caught, p.firstSeenAt AS firstSeenAt, p.caughtAt AS caughtAt
      FROM pokemon_species AS s
      LEFT JOIN pokedex_entries AS p ON s.id = p.speciesId
      $whereClause
      $orderByClause
      """.trimIndent()

    return observePagedCatalogRaw(SimpleSQLiteQuery(sql, args.toTypedArray()))
  }

  @RawQuery
  suspend fun getWildCandidatesRaw(query: SupportSQLiteQuery): List<PokemonSpeciesEntity>

  suspend fun getWildCandidatesForZone(
    preferredTypes: List<String>,
    maxStatTotal: Int,
    excludeIds: List<Int>,
    limit: Int = 80,
  ): List<PokemonSpeciesEntity> {
    val conditions = mutableListOf<String>()
    val args = mutableListOf<Any>()

    val normalizedTypes = preferredTypes.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
    if (normalizedTypes.isNotEmpty()) {
      val placeholders = normalizedTypes.joinToString(",") { "?" }
      conditions.add("(LOWER(primaryType) IN ($placeholders) OR LOWER(secondaryType) IN ($placeholders))")
      args.addAll(normalizedTypes)
      args.addAll(normalizedTypes)
    }

    if (excludeIds.isNotEmpty()) {
      val placeholders = excludeIds.joinToString(",") { "?" }
      conditions.add("id NOT IN ($placeholders)")
      args.addAll(excludeIds)
    }

    // Prefer core & regional species; if detailed stats exist, enforce zone stat budget
    conditions.add(
      "(baseHp IS NULL OR (COALESCE(baseHp,0) + COALESCE(baseAttack,0) + COALESCE(baseDefense,0) + COALESCE(baseSpecialAttack, COALESCE(baseAttack,0)) + COALESCE(baseSpecialDefense, COALESCE(baseDefense,0)) + COALESCE(baseSpeed,0)) <= ?)"
    )
    args.add(maxStatTotal)

    val whereClause = "WHERE ${conditions.joinToString(" AND ")}"
    val sql =
      """
      SELECT * FROM pokemon_species
      $whereClause
      ORDER BY CASE WHEN id <= 1025 THEN 0 ELSE 1 END ASC, isDetailSynced DESC, RANDOM()
      LIMIT ?
      """.trimIndent()
    args.add(limit)
    return getWildCandidatesRaw(SimpleSQLiteQuery(sql, args.toTypedArray()))
  }

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSpecies(species: PokemonSpeciesEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAllSpecies(list: List<PokemonSpeciesEntity>)

  @Transaction
  suspend fun mergeCatalogEntriesPreserveDetails(incoming: List<PokemonSpeciesEntity>) {
    if (incoming.isEmpty()) return
    val chunks = incoming.chunked(400)
    for (chunk in chunks) {
      val existingById = getSpeciesByIds(chunk.map { it.id }).associateBy { it.id }
      val toUpsert = mutableListOf<PokemonSpeciesEntity>()
      for (item in chunk) {
        val existing = existingById[item.id]
        if (existing == null) {
          toUpsert.add(item)
        } else {
          val resolvedPrimary = item.primaryType?.takeIf { it.isNotBlank() } ?: existing.primaryType
          val resolvedSecondary =
            if (!item.primaryType.isNullOrBlank()) {
              item.secondaryType
            } else {
              item.secondaryType ?: existing.secondaryType
            }
          val resolvedSprite = item.spriteUrl?.takeIf { it.isNotBlank() } ?: existing.spriteUrl
          val resolvedArtwork = item.artworkUrl?.takeIf { it.isNotBlank() } ?: existing.artworkUrl
          val resolvedCatalogSynced = existing.isCatalogSynced || item.isCatalogSynced
          val resolvedOrder = if (item.catalogOrder > 0) item.catalogOrder else existing.catalogOrder

          val hasChanged =
            existing.name != item.name ||
              existing.primaryType != resolvedPrimary ||
              existing.secondaryType != resolvedSecondary ||
              existing.spriteUrl != resolvedSprite ||
              existing.artworkUrl != resolvedArtwork ||
              existing.isCatalogSynced != resolvedCatalogSynced ||
              existing.catalogOrder != resolvedOrder

          if (hasChanged) {
            toUpsert.add(
              existing.copy(
                name = item.name,
                primaryType = resolvedPrimary,
                secondaryType = resolvedSecondary,
                spriteUrl = resolvedSprite,
                artworkUrl = resolvedArtwork,
                isCatalogSynced = resolvedCatalogSynced,
                catalogOrder = resolvedOrder,
                lastUpdated = maxOf(existing.lastUpdated, item.lastUpdated),
              )
            )
          }
        }
      }
      if (toUpsert.isNotEmpty()) {
        upsertAllSpecies(toUpsert)
      }
    }
  }
}

@Dao
interface CatalogSyncMetaDao {
  @Query("SELECT * FROM catalog_sync_meta WHERE id = 1 LIMIT 1")
  fun observeMeta(): Flow<CatalogSyncMetaEntity?>

  @Query("SELECT * FROM catalog_sync_meta WHERE id = 1 LIMIT 1")
  suspend fun getMetaOnce(): CatalogSyncMetaEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMeta(meta: CatalogSyncMetaEntity)
}

@Dao
interface MoveAbilityDao {
  @Query("SELECT * FROM moves_cache WHERE LOWER(name) = LOWER(:name) LIMIT 1")
  suspend fun getMove(name: String): MoveEntity?

  @Query("SELECT * FROM moves_cache WHERE LOWER(name) IN (:lowerNames)")
  suspend fun getMovesByLowerNames(lowerNames: List<String>): List<MoveEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMove(move: MoveEntity)

  @Query("SELECT * FROM abilities_cache WHERE LOWER(name) = LOWER(:name) LIMIT 1")
  suspend fun getAbility(name: String): AbilityEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAbility(ability: AbilityEntity)
}

@Dao
interface OwnedPokemonDao {
  @Query("SELECT * FROM owned_pokemon ORDER BY isInParty DESC, partySlot ASC, uid ASC")
  fun observeAllOwned(): Flow<List<OwnedPokemonEntity>>

  @Query("SELECT * FROM owned_pokemon WHERE isInParty = 1 ORDER BY partySlot ASC")
  fun observeParty(): Flow<List<OwnedPokemonEntity>>

  @Query("SELECT * FROM owned_pokemon ORDER BY isInParty DESC, partySlot ASC, uid ASC")
  suspend fun getAllOwnedOnce(): List<OwnedPokemonEntity>

  @Query("SELECT * FROM owned_pokemon WHERE isInParty = 1 ORDER BY partySlot ASC")
  suspend fun getPartyOnce(): List<OwnedPokemonEntity>

  @Query("SELECT * FROM owned_pokemon WHERE uid = :uid LIMIT 1")
  suspend fun getByUid(uid: Long): OwnedPokemonEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(pokemon: OwnedPokemonEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun updateAll(list: List<OwnedPokemonEntity>)

  @Query("DELETE FROM owned_pokemon WHERE uid = :uid")
  suspend fun deleteByUid(uid: Long): Int

  @Query("DELETE FROM owned_pokemon")
  suspend fun clearAll()
}

@Dao
interface InventoryDao {
  @Query("SELECT * FROM inventory_items ORDER BY category ASC, price ASC")
  fun observeInventory(): Flow<List<InventoryItemEntity>>

  @Query("SELECT * FROM inventory_items WHERE itemId = :itemId LIMIT 1")
  suspend fun getItem(itemId: String): InventoryItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(items: List<InventoryItemEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(item: InventoryItemEntity)

  @Query("DELETE FROM inventory_items")
  suspend fun clearAll()
}

@Dao
interface TrainerDao {
  @Query("SELECT * FROM trainer_profile WHERE id = 1 LIMIT 1")
  fun observeTrainer(): Flow<TrainerProfileEntity?>

  @Query("SELECT * FROM trainer_profile WHERE id = 1 LIMIT 1")
  suspend fun getTrainerOnce(): TrainerProfileEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTrainer(profile: TrainerProfileEntity)

  @Query("DELETE FROM trainer_profile")
  suspend fun clearTrainer()
}

@Dao
interface PokedexDao {
  @Query("SELECT * FROM pokedex_entries ORDER BY speciesId ASC")
  fun observeEntries(): Flow<List<PokedexEntryEntity>>

  @Query("SELECT * FROM pokedex_entries WHERE speciesId = :speciesId LIMIT 1")
  suspend fun getEntry(speciesId: Int): PokedexEntryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertEntry(entry: PokedexEntryEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertEntries(entries: List<PokedexEntryEntity>)

  @Query("DELETE FROM pokedex_entries")
  suspend fun clearAll()
}
