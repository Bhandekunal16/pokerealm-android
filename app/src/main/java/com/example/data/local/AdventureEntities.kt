package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "adventure_progress")
data class AdventureProgressEntity(
  @PrimaryKey val id: Int = 1,
  val currentLocationId: String,
  val playerX: Int,
  val playerY: Int,
  val currentWeather: String,
  val activeCheckpointLocationId: String? = null,
  val activeCheckpointX: Int? = null,
  val activeCheckpointY: Int? = null,
  val stepsInAdventure: Int = 0,
  val eventsTriggeredCount: Int = 0,
  /** Legacy Phase 5 column kept for non-destructive backward compatibility; live time uses device clock. */
  val gameDay: Int = 1,
  /** Legacy Phase 5 column kept for non-destructive backward compatibility; live time uses device clock. */
  val gameMinuteOfDay: Int = 480,
  val weatherRemainingMinutes: Int = 180,
  val lastUpdatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "discovered_locations")
data class DiscoveredLocationEntity(
  @PrimaryKey val locationId: String,
  val discovered: Boolean = false,
  val unlocked: Boolean = false,
  val bossDefeated: Boolean = false,
  val discoveredAt: Long? = null,
)

@Entity(tableName = "adventure_puzzles")
data class SolvedPuzzleEntity(
  @PrimaryKey val puzzleId: String,
  val locationId: String,
  val solvedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "adventure_treasures")
data class CollectedTreasureEntity(
  @PrimaryKey val treasureId: String,
  val locationId: String,
  val grantedKeyId: String? = null,
  val collectedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "adventure_quests")
data class AdventureQuestStateEntity(
  @PrimaryKey val questId: String,
  val status: String, // "ACTIVE" or "COMPLETED"
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "adventure_legendaries")
data class CaughtLegendaryEntity(
  @PrimaryKey val speciesId: Int,
  val locationId: String,
  val caughtAt: Long = System.currentTimeMillis(),
)
