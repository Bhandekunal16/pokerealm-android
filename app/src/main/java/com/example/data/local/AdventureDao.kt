package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AdventureDao {
  @Query("SELECT * FROM adventure_progress WHERE id = 1 LIMIT 1")
  fun observeProgress(): Flow<AdventureProgressEntity?>

  @Query("SELECT * FROM adventure_progress WHERE id = 1 LIMIT 1")
  suspend fun getProgressOnce(): AdventureProgressEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProgress(entity: AdventureProgressEntity)

  @Query("SELECT * FROM discovered_locations")
  fun observeLocations(): Flow<List<DiscoveredLocationEntity>>

  @Query("SELECT * FROM discovered_locations")
  suspend fun getLocationsOnce(): List<DiscoveredLocationEntity>

  @Query("SELECT * FROM discovered_locations WHERE locationId = :locationId LIMIT 1")
  suspend fun getLocationOnce(locationId: String): DiscoveredLocationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLocation(entity: DiscoveredLocationEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLocations(entities: List<DiscoveredLocationEntity>)

  @Query("SELECT * FROM adventure_puzzles")
  fun observeSolvedPuzzles(): Flow<List<SolvedPuzzleEntity>>

  @Query("SELECT * FROM adventure_puzzles")
  suspend fun getSolvedPuzzlesOnce(): List<SolvedPuzzleEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSolvedPuzzle(entity: SolvedPuzzleEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSolvedPuzzles(entities: List<SolvedPuzzleEntity>)

  @Query("SELECT * FROM adventure_treasures")
  fun observeCollectedTreasures(): Flow<List<CollectedTreasureEntity>>

  @Query("SELECT * FROM adventure_treasures")
  suspend fun getCollectedTreasuresOnce(): List<CollectedTreasureEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCollectedTreasure(entity: CollectedTreasureEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCollectedTreasures(entities: List<CollectedTreasureEntity>)

  @Query("SELECT * FROM adventure_quests")
  fun observeQuestStates(): Flow<List<AdventureQuestStateEntity>>

  @Query("SELECT * FROM adventure_quests")
  suspend fun getQuestStatesOnce(): List<AdventureQuestStateEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertQuestState(entity: AdventureQuestStateEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertQuestStates(entities: List<AdventureQuestStateEntity>)

  @Query("SELECT * FROM adventure_legendaries")
  fun observeCaughtLegendaries(): Flow<List<CaughtLegendaryEntity>>

  @Query("SELECT * FROM adventure_legendaries")
  suspend fun getCaughtLegendariesOnce(): List<CaughtLegendaryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCaughtLegendary(entity: CaughtLegendaryEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCaughtLegendaries(entities: List<CaughtLegendaryEntity>)

  @Query("DELETE FROM adventure_progress")
  suspend fun clearProgress()

  @Query("DELETE FROM discovered_locations")
  suspend fun clearLocations()

  @Query("DELETE FROM adventure_puzzles")
  suspend fun clearPuzzles()

  @Query("DELETE FROM adventure_treasures")
  suspend fun clearTreasures()

  @Query("DELETE FROM adventure_quests")
  suspend fun clearQuests()

  @Query("DELETE FROM adventure_legendaries")
  suspend fun clearLegendaries()

  @Transaction
  suspend fun clearAllAdventureData() {
    clearProgress()
    clearLocations()
    clearPuzzles()
    clearTreasures()
    clearQuests()
    clearLegendaries()
  }
}
