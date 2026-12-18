package com.example.domain.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

enum class AdventureEnvironmentType(val label: String) {
  FOREST("Forest"),
  CAVE("Cave"),
  MOUNTAIN("Mountain"),
  BEACH("Beach"),
  ISLAND("Island"),
  ANCIENT_RUINS("Ancient Ruins"),
  ABANDONED_LAB("Abandoned Lab"),
  UNDERGROUND_TUNNEL("Underground Tunnel"),
  LEGENDARY_SHRINE("Legendary Shrine"),
  HIDDEN_VILLAGE("Hidden Village"),
}

enum class WeatherState(val label: String, val boostedTypes: List<String>) {
  CLEAR("Clear Skies", listOf("normal", "flying")),
  SUNLIGHT("Harsh Sunlight", listOf("fire", "grass")),
  RAIN("Coastal Rain", listOf("water", "electric")),
  STORM("Thunderstorm", listOf("electric", "dragon")),
  MIST("Mystic Mist", listOf("ghost", "psychic", "fairy")),
  ASHFALL("Volcanic Ash", listOf("fire", "rock", "steel")),
  SNOW("Alpine Snow", listOf("ice", "steel")),
}

enum class TimeOfDay(val label: String, val boostedTypes: List<String>) {
  DAWN("Dawn", listOf("grass", "flying", "fairy")),
  DAY("Day", listOf("normal", "fire", "water", "rock")),
  DUSK("Dusk", listOf("psychic", "fighting", "dragon")),
  NIGHT("Night", listOf("ghost", "dark", "ice", "poison"));

  companion object {
    /**
     * Centralized mapping from local hour of day (0..23) to [TimeOfDay]:
     * - DAWN (Morning): 05:00–11:59
     * - DAY:            12:00–16:59
     * - DUSK (Evening): 17:00–19:59
     * - NIGHT:          20:00–04:59
     */
    fun fromHour(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): TimeOfDay {
      val normalized = ((hourOfDay % 24) + 24) % 24
      return when (normalized) {
        in 5..11 -> DAWN
        in 12..16 -> DAY
        in 17..19 -> DUSK
        else -> NIGHT
      }
    }
  }
}

enum class AdventureTileType {
  PATH,
  GRASS,
  TREE,
  WATER,
  ROCK_WALL,
  SAND,
  LAVA_ROCK,
  SHRINE,
  MART,
  HOUSE,
  NPC,
  BOSS,
  SIGN,
  CHEST,
  SWITCH,
  LOCKED_DOOR,
  SECRET_WALL,
  MOVABLE_BOULDER,
  DUNGEON_ENTRANCE,
  CHECKPOINT,
  EXIT_PORTAL,
  LEGENDARY_ALTAR,
}

sealed interface UnlockRequirement {
  data object AlwaysUnlocked : UnlockRequirement

  data class RequiresBadges(val minBadges: Int) : UnlockRequirement

  data class RequiresLocationDiscovered(val locationId: String) : UnlockRequirement

  data class RequiresPuzzleSolved(val puzzleId: String) : UnlockRequirement

  data class RequiresQuestCompleted(val questId: String) : UnlockRequirement

  data class RequiresDiscoveredCount(val count: Int) : UnlockRequirement

  data class RequiresAll(val requirements: List<UnlockRequirement>) : UnlockRequirement

  data class RequiresAny(val requirements: List<UnlockRequirement>) : UnlockRequirement
}

enum class NpcRole(val label: String) {
  RANGER("Forest Ranger"),
  SCHOLAR("Ruins Scholar"),
  ELDER("Village Elder"),
  EXPLORER("Cavern Explorer"),
  SCIENTIST("Lab Researcher"),
  GUARDIAN("Shrine Guardian"),
}

data class AdventureNpc(
  val id: String,
  val name: String,
  val role: NpcRole,
  val x: Int,
  val y: Int,
  val dialogue: String,
  val completedDialogue: String,
  val questId: String? = null,
)

enum class ChestRarity(val label: String) {
  COMMON("Common Chest"),
  RARE("Rare Chest"),
  EPIC("Epic Chest"),
  LEGENDARY("Legendary Chest"),
}

enum class TreasureRewardType {
  ITEM,
  COINS,
  KEY,
}

data class Treasure(
  val id: String,
  val locationId: String,
  val x: Int,
  val y: Int,
  val name: String,
  val description: String,
  val rewardType: TreasureRewardType,
  val rarity: ChestRarity = ChestRarity.COMMON,
  val itemId: String? = null,
  val quantity: Int = 1,
  val coins: Int = 0,
  val keyId: String? = null,
  val isHidden: Boolean = false,
  val requiresPuzzleId: String? = null,
  val requiredTimes: Set<TimeOfDay> = emptySet(),
  val requiredWeathers: Set<WeatherState> = emptySet(),
)

data class AdventureEncounterEntry(
  val speciesId: Int,
  val minLevel: Int,
  val maxLevel: Int,
  val weight: Int = 10,
  val allowedTimes: Set<TimeOfDay> = TimeOfDay.entries.toSet(),
  val allowedWeathers: Set<WeatherState> = emptySet(),
  val requiresQuestId: String? = null,
)

enum class PuzzleType {
  SWITCH_SEQUENCE,
  KEY_DOOR,
  BOULDER_PLATE,
  SECRET_PASSAGE,
}

data class AdventurePuzzle(
  val id: String,
  val locationId: String,
  val title: String,
  val description: String,
  val puzzleType: PuzzleType,
  val triggerX: Int,
  val triggerY: Int,
  val targetX: Int,
  val targetY: Int,
  val requiredKeyId: String? = null,
  val requiredSwitchOrder: List<Int> = emptyList(),
  val hint: String,
  val rewardSummary: String,
  val extraTargetCoords: List<Pair<Int, Int>> = emptyList(),
)

data class LocationPortal(
  val x: Int,
  val y: Int,
  val destinationLocationId: String,
  val destinationX: Int,
  val destinationY: Int,
  val label: String,
  val requiresPuzzleId: String? = null,
  val isDungeonEntrance: Boolean = false,
)

data class LocationSign(
  val x: Int,
  val y: Int,
  val title: String,
  val message: String,
)

data class DungeonCheckpoint(
  val x: Int,
  val y: Int,
  val label: String,
)

data class AdventureLocation(
  val id: String,
  val name: String,
  val subtitle: String,
  val environment: AdventureEnvironmentType,
  val isDungeon: Boolean = false,
  val stageNumber: Int = 1,
  val totalStages: Int = 1,
  val parentOverworldId: String? = null,
  val unlockRequirement: UnlockRequirement = UnlockRequirement.AlwaysUnlocked,
  val unlockDescription: String = "Open for exploration",
  val connectedLocationIds: List<String>,
  val mapX: Float,
  val mapY: Float,
  val minLevel: Int,
  val maxLevel: Int,
  val preferredTypes: List<String>,
  val dayBonusTypes: List<String> = emptyList(),
  val nightBonusTypes: List<String> = emptyList(),
  val fallbackPoolIds: List<Int>,
  val maxBaseStatTotal: Int = 540,
  val weatherPool: List<WeatherState> = listOf(WeatherState.CLEAR),
  val spawnX: Int = 4,
  val spawnY: Int = 5,
  val bossTrainerName: String? = null,
  val bossSpeciesId: Int? = null,
  val bossLevel: Int? = null,
  val bossTileX: Int? = null,
  val bossTileY: Int? = null,
  val legendarySpeciesId: Int? = null,
  val legendaryLevel: Int? = null,
  val legendaryTileX: Int? = null,
  val legendaryTileY: Int? = null,
  val legendaryQuestId: String? = null,
  val grid: List<List<AdventureTileType>>,
  val npcs: List<AdventureNpc> = emptyList(),
  val treasures: List<Treasure> = emptyList(),
  val puzzles: List<AdventurePuzzle> = emptyList(),
  val portals: List<LocationPortal> = emptyList(),
  val signs: List<LocationSign> = emptyList(),
  val checkpoints: List<DungeonCheckpoint> = emptyList(),
  val encounterTable: List<AdventureEncounterEntry> = emptyList(),
) {
  private val npcsByCoord: Map<Long, AdventureNpc> by lazy(LazyThreadSafetyMode.PUBLICATION) {
    if (npcs.isEmpty()) emptyMap() else npcs.associateBy { coordKey(it.x, it.y) }
  }

  private val treasuresByCoord: Map<Long, Treasure> by lazy(LazyThreadSafetyMode.PUBLICATION) {
    if (treasures.isEmpty()) emptyMap() else treasures.associateBy { coordKey(it.x, it.y) }
  }

  private val portalsByCoord: Map<Long, LocationPortal> by lazy(LazyThreadSafetyMode.PUBLICATION) {
    if (portals.isEmpty()) emptyMap() else portals.associateBy { coordKey(it.x, it.y) }
  }

  private val signsByCoord: Map<Long, LocationSign> by lazy(LazyThreadSafetyMode.PUBLICATION) {
    if (signs.isEmpty()) emptyMap() else signs.associateBy { coordKey(it.x, it.y) }
  }

  private val puzzlesByTriggerCoord: Map<Long, AdventurePuzzle> by lazy(LazyThreadSafetyMode.PUBLICATION) {
    if (puzzles.isEmpty()) emptyMap()
    else buildMap(puzzles.size) {
      for (i in puzzles.indices) {
        val p = puzzles[i]
        putIfAbsent(coordKey(p.triggerX, p.triggerY), p)
      }
    }
  }

  private val puzzlesByTargetCoord: Map<Long, AdventurePuzzle> by lazy(LazyThreadSafetyMode.PUBLICATION) {
    if (puzzles.isEmpty()) emptyMap()
    else buildMap(puzzles.size) {
      for (i in puzzles.indices) {
        val p = puzzles[i]
        putIfAbsent(coordKey(p.targetX, p.targetY), p)
      }
    }
  }

  private val puzzlesByAffectingCoord: Map<Long, AdventurePuzzle> by lazy(LazyThreadSafetyMode.PUBLICATION) {
    if (puzzles.isEmpty()) emptyMap()
    else buildMap(puzzles.size * 2) {
      for (i in puzzles.indices) {
        val p = puzzles[i]
        putIfAbsent(coordKey(p.targetX, p.targetY), p)
        putIfAbsent(coordKey(p.triggerX, p.triggerY), p)
        for (j in p.extraTargetCoords.indices) {
          val extra = p.extraTargetCoords[j]
          putIfAbsent(coordKey(extra.first, extra.second), p)
        }
      }
    }
  }

  fun findNpcAt(x: Int, y: Int): AdventureNpc? = npcsByCoord[coordKey(x, y)]

  fun findTreasureAt(x: Int, y: Int): Treasure? = treasuresByCoord[coordKey(x, y)]

  fun findPortalAt(x: Int, y: Int): LocationPortal? = portalsByCoord[coordKey(x, y)]

  fun findSignAt(x: Int, y: Int): LocationSign? = signsByCoord[coordKey(x, y)]

  fun findPuzzleByTrigger(x: Int, y: Int): AdventurePuzzle? = puzzlesByTriggerCoord[coordKey(x, y)]

  fun findPuzzleByTarget(x: Int, y: Int): AdventurePuzzle? = puzzlesByTargetCoord[coordKey(x, y)]

  fun findPuzzleAffectingTile(x: Int, y: Int): AdventurePuzzle? = puzzlesByAffectingCoord[coordKey(x, y)]

  companion object {
    private fun coordKey(x: Int, y: Int): Long = (x.toLong() shl 32) or (y.toLong() and 0xffffffffL)
  }
}

data class AdventureMap(
  val locations: List<AdventureLocation>,
) {
  private val byIdMap: Map<String, AdventureLocation> = locations.associateBy { it.id }

  fun byId(id: String): AdventureLocation? = byIdMap[id]

  fun defaultLocation(): AdventureLocation = locations.first()

  fun overworldLocations(): List<AdventureLocation> = locations.filter { !it.isDungeon }

  fun dungeonLocations(): List<AdventureLocation> = locations.filter { it.isDungeon }
}

enum class AdventureQuestType {
  DISCOVER_LOCATION,
  SOLVE_PUZZLE,
  COLLECT_TREASURE,
  DEFEAT_BOSS,
  DISCOVER_LEGENDARY,
  EXPLORE_COUNT,
}

data class AdventureQuest(
  val id: String,
  val title: String,
  val description: String,
  val questType: AdventureQuestType,
  val targetLocationId: String? = null,
  val targetEntityId: String? = null,
  val targetCount: Int = 1,
  val rewardCoins: Int = 250,
  val rewardItemId: String? = null,
  val rewardItemQty: Int = 1,
  val isLegendaryMission: Boolean = false,
  val prerequisiteQuestId: String? = null,
)

enum class AdventureEventKind {
  RARE_ENCOUNTER,
  HIDDEN_CACHE,
  MYSTERIOUS_SHRINE,
  WEATHER_SHIFT,
  ROGUE_TRAINER,
}

data class AdventureEvent(
  val id: String,
  val title: String,
  val description: String,
  val kind: AdventureEventKind,
  val rewardCoins: Int = 0,
  val rewardItemId: String? = null,
  val speciesId: Int? = null,
  val bonusLevel: Int = 0,
  val newWeather: WeatherState? = null,
)

data class ExplorationProgress(
  val currentLocationId: String = "whispering_woods",
  val playerX: Int = 4,
  val playerY: Int = 5,
  val discoveredLocationIds: Set<String> = setOf("whispering_woods"),
  val unlockedLocationIds: Set<String> = setOf("whispering_woods", "crystal_cavern", "sunlit_cove"),
  val collectedTreasureIds: Set<String> = emptySet(),
  val solvedPuzzleIds: Set<String> = emptySet(),
  val activeQuestIds: Set<String> = emptySet(),
  val completedQuestIds: Set<String> = emptySet(),
  val defeatedBossLocationIds: Set<String> = emptySet(),
  val caughtLegendaryIds: Set<Int> = emptySet(),
  val collectedKeys: Set<String> = emptySet(),
  val activeCheckpointLocationId: String? = null,
  val activeCheckpointX: Int? = null,
  val activeCheckpointY: Int? = null,
  val currentWeather: WeatherState = WeatherState.CLEAR,
  val weatherRemainingMinutes: Int = 180,
  /** Legacy Phase 5 field retained for Room & cloud JSON backward compatibility. No longer authoritative; live time comes from the device clock. */
  val gameDay: Int = 1,
  /** Legacy Phase 5 field retained for Room & cloud JSON backward compatibility. No longer authoritative; live time comes from the device clock. */
  val gameMinuteOfDay: Int = 480,
  val stepsInAdventure: Int = 0,
  val eventsTriggeredCount: Int = 0,
  val lastUpdatedAt: Long = System.currentTimeMillis(),
)

data class AdventureBattleRequest(
  val species: PokemonSpecies,
  val level: Int,
  val locationId: String,
  val locationName: String,
  val isTrainerBattle: Boolean = false,
  val trainerName: String? = null,
  val isDungeonBoss: Boolean = false,
  val isLegendaryEncounter: Boolean = false,
  val weather: WeatherState = WeatherState.CLEAR,
  val customIntroLog: String? = null,
  val customRosterSpeciesLevels: List<Pair<Int, Int>> = emptyList(),
)

object AdventureProgressJsonCodec {
  fun encode(progress: ExplorationProgress): String {
    return JSONObject()
      .apply {
        put("currentLocationId", progress.currentLocationId)
        put("playerX", progress.playerX)
        put("playerY", progress.playerY)
        put("discoveredLocationIds", JSONArray(progress.discoveredLocationIds.toList()))
        put("unlockedLocationIds", JSONArray(progress.unlockedLocationIds.toList()))
        put("collectedTreasureIds", JSONArray(progress.collectedTreasureIds.toList()))
        put("solvedPuzzleIds", JSONArray(progress.solvedPuzzleIds.toList()))
        put("activeQuestIds", JSONArray(progress.activeQuestIds.toList()))
        put("completedQuestIds", JSONArray(progress.completedQuestIds.toList()))
        put("defeatedBossLocationIds", JSONArray(progress.defeatedBossLocationIds.toList()))
        put("caughtLegendaryIds", JSONArray(progress.caughtLegendaryIds.toList()))
        put("collectedKeys", JSONArray(progress.collectedKeys.toList()))
        put("activeCheckpointLocationId", progress.activeCheckpointLocationId ?: "")
        put("activeCheckpointX", progress.activeCheckpointX ?: -1)
        put("activeCheckpointY", progress.activeCheckpointY ?: -1)
        put("currentWeather", progress.currentWeather.name)
        put("weatherRemainingMinutes", progress.weatherRemainingMinutes)
        put("gameDay", progress.gameDay)
        put("gameMinuteOfDay", progress.gameMinuteOfDay)
        put("stepsInAdventure", progress.stepsInAdventure)
        put("eventsTriggeredCount", progress.eventsTriggeredCount)
        put("lastUpdatedAt", progress.lastUpdatedAt)
      }
      .toString()
  }

  fun decode(json: String): ExplorationProgress? {
    if (json.isBlank()) return null
    return decodeStrict(json).getOrNull()
  }

  fun decodeStrict(json: String): Result<ExplorationProgress> {
    val trimmed = json.trim()
    if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
      return Result.failure(CloudDataCorruptedException("Adventure progress JSON payload is blank or truncated."))
    }
    return try {
      val obj = JSONObject(trimmed)
      fun stringSet(key: String): Set<String> {
        val arr = obj.optJSONArray(key) ?: return emptySet()
        return buildSet {
          for (i in 0 until arr.length()) {
            val v = arr.optString(i, "")
            if (v.isNotBlank()) add(v)
          }
        }
      }
      fun intSet(key: String): Set<Int> {
        val arr = obj.optJSONArray(key) ?: return emptySet()
        return buildSet {
          for (i in 0 until arr.length()) {
            add(arr.optInt(i))
          }
        }
      }
      val locationId = obj.optString("currentLocationId", "").trim()
      if (locationId.isBlank()) {
        throw CloudDataCorruptedException("Adventure progress missing currentLocationId.")
      }
      val cpLoc = obj.optString("activeCheckpointLocationId", "").takeIf { it.isNotBlank() }
      val cpX = obj.optInt("activeCheckpointX", -1).takeIf { it >= 0 }
      val cpY = obj.optInt("activeCheckpointY", -1).takeIf { it >= 0 }
      val weatherRaw = obj.optString("currentWeather", "CLEAR")
      val weather =
        WeatherState.entries.firstOrNull { it.name == weatherRaw }
          ?: throw CloudDataCorruptedException("Adventure progress has invalid weather '$weatherRaw'.")

      Result.success(
        ExplorationProgress(
          currentLocationId = locationId,
          playerX = obj.optInt("playerX", 4),
          playerY = obj.optInt("playerY", 5),
          discoveredLocationIds = stringSet("discoveredLocationIds").ifEmpty { setOf("whispering_woods") },
          unlockedLocationIds =
            stringSet("unlockedLocationIds").ifEmpty {
              setOf("whispering_woods", "crystal_cavern", "sunlit_cove")
            },
          collectedTreasureIds = stringSet("collectedTreasureIds"),
          solvedPuzzleIds = stringSet("solvedPuzzleIds"),
          activeQuestIds = stringSet("activeQuestIds"),
          completedQuestIds = stringSet("completedQuestIds"),
          defeatedBossLocationIds = stringSet("defeatedBossLocationIds"),
          caughtLegendaryIds = intSet("caughtLegendaryIds"),
          collectedKeys = stringSet("collectedKeys"),
          activeCheckpointLocationId = cpLoc,
          activeCheckpointX = cpX,
          activeCheckpointY = cpY,
          currentWeather = weather,
          weatherRemainingMinutes = obj.optInt("weatherRemainingMinutes", 180).coerceIn(5, 1440),
          gameDay = obj.optInt("gameDay", 1).coerceAtLeast(1),
          gameMinuteOfDay = obj.optInt("gameMinuteOfDay", 480).coerceIn(0, 1439),
          stepsInAdventure = obj.optInt("stepsInAdventure", 0),
          eventsTriggeredCount = obj.optInt("eventsTriggeredCount", 0),
          lastUpdatedAt = obj.optLong("lastUpdatedAt", System.currentTimeMillis()),
        )
      )
    } catch (e: CloudDataCorruptedException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(CloudDataCorruptedException("Malformed adventure progress JSON payload.", e))
    }
  }
}
