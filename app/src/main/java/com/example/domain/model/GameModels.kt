package com.example.domain.model

import com.example.domain.battle.StatusCondition
import com.example.domain.battle.TypeEffectivenessCalculator
import org.json.JSONArray
import org.json.JSONObject

enum class ItemCategory {
  BALL,
  POTION,
  STONE,
}

data class PokemonMove(
  val name: String,
  val type: String,
  val power: Int,
  val accuracy: Int,
  val maxPp: Int,
  val currentPp: Int = maxPp,
  val category: String = "Physical",
  val description: String = "",
  val priority: Int = 0,
  val inflictedStatus: StatusCondition? = null,
  val statusChancePercent: Int = 0,
  val neverMisses: Boolean = false,
  val learnLevel: Int = 1,
  val healPercent: Int = 0,
  val recoilPercent: Int = 0,
  val drainPercent: Int = 0,
  val selfAttackStageDelta: Int = 0,
  val targetAttackStageDelta: Int = 0,
)

enum class EvolutionTrigger {
  LEVEL_UP,
  USE_ITEM,
  FRIENDSHIP,
  TRADE,
}

data class EvolutionRequirement(
  val trigger: EvolutionTrigger,
  val targetSpeciesId: Int,
  val targetSpeciesName: String,
  val minLevel: Int? = null,
  val itemId: String? = null,
  val minFriendship: Int? = null,
  val requiresTrade: Boolean = false,
) {
  val formattedTargetName: String
    get() =
      targetSpeciesName.split("-").joinToString(" ") { part ->
        part.replaceFirstChar { it.uppercase() }
      }

  fun describe(): String =
    when (trigger) {
      EvolutionTrigger.LEVEL_UP -> "Lv.${minLevel ?: 16} → $formattedTargetName"
      EvolutionTrigger.USE_ITEM -> {
        val itemLabel =
          (itemId ?: "Evolution Stone")
            .split("_")
            .joinToString(" ") { it.replaceFirstChar { ch -> ch.uppercase() } }
        "$itemLabel → $formattedTargetName"
      }
      EvolutionTrigger.FRIENDSHIP ->
        "High Friendship (${minFriendship ?: 160}+) → $formattedTargetName"
      EvolutionTrigger.TRADE ->
        "Trade / Linking Cord → $formattedTargetName"
    }
}

data class PokemonAbilityInfo(
  val name: String,
  val isHidden: Boolean = false,
  val slot: Int = 1,
  val description: String = "",
)

data class PokemonSpecies(
  val id: Int,
  val name: String,
  val primaryType: String? = null,
  val secondaryType: String? = null,
  val baseHp: Int? = null,
  val baseAttack: Int? = null,
  val baseDefense: Int? = null,
  val baseSpecialAttack: Int? = null,
  val baseSpecialDefense: Int? = null,
  val baseSpeed: Int? = null,
  val height: Int? = null,
  val weight: Int? = null,
  val spriteUrl: String? = null,
  val artworkUrl: String? = null,
  val baseExp: Int? = null,
  val catchRate: Int? = null,
  val evolvesToId: Int? = null,
  val evolvesToName: String? = null,
  val evolveLevel: Int? = null,
  val abilities: List<PokemonAbilityInfo> = emptyList(),
  val abilityDescription: String = "",
  val description: String? = null,
  val learnableMoves: List<PokemonMove> = emptyList(),
  val evolutions: List<EvolutionRequirement> = emptyList(),
  val isCatalogSynced: Boolean = false,
  val isDetailSynced: Boolean = false,
  val lastUpdated: Long = 0L,
) {
  val resolvedEvolutions: List<EvolutionRequirement>
    get() =
      evolutions.ifEmpty {
        val targetId = evolvesToId
        val targetName = evolvesToName
        if (targetId != null && !targetName.isNullOrBlank()) {
          listOf(
            EvolutionRequirement(
              trigger = EvolutionTrigger.LEVEL_UP,
              targetSpeciesId = targetId,
              targetSpeciesName = targetName,
              minLevel = evolveLevel ?: 16,
            )
          )
        } else {
          emptyList()
        }
      }
  val abilityName: String?
    get() = abilities.firstOrNull()?.name

  val displayName: String
    get() =
      name.split("-").joinToString(" ") { part ->
        part.replaceFirstChar { it.uppercase() }
      }

  val paddedId: String
    get() = if (id < 1000) "#${id.toString().padStart(3, '0')}" else "#$id"

  val resolvedPrimaryType: String
    get() = primaryType?.takeIf { it.isNotBlank() } ?: "normal"

  val resolvedArtworkUrl: String
    get() = artworkUrl?.takeIf { it.isNotBlank() } ?: spriteUrl.orEmpty()

  val hasDetailedStats: Boolean
    get() = baseHp != null && baseAttack != null && baseDefense != null && baseSpeed != null

  val baseStatTotal: Int?
    get() {
      val hp = baseHp ?: return null
      val atk = baseAttack ?: return null
      val def = baseDefense ?: return null
      val spd = baseSpeed ?: return null
      return hp + atk + def + (baseSpecialAttack ?: atk) + (baseSpecialDefense ?: def) + spd
    }
}

object StarterCatalogConfig {
  /** Eligible starter species IDs: Bulbasaur, Charmander, Squirtle, Pikachu, Eevee. */
  val defaultStarterIds: List<Int> = listOf(1, 4, 7, 25, 133)

  fun filterEligibleStarters(
    speciesById: Map<Int, PokemonSpecies>,
    configuredIds: List<Int> = defaultStarterIds,
  ): List<PokemonSpecies> = configuredIds.mapNotNull { speciesById[it] }
}

enum class PokedexDiscoveryFilter {
  ALL,
  DISCOVERED,
  CAPTURED,
  CATALOG_ONLY,
}

enum class PokedexSortOrder {
  ID_ASC,
  ID_DESC,
  NAME_ASC,
  NAME_DESC,
}

data class PokedexFilterState(
  val query: String = "",
  val typeFilter: String? = null,
  val discoveryFilter: PokedexDiscoveryFilter = PokedexDiscoveryFilter.ALL,
  val sortOrder: PokedexSortOrder = PokedexSortOrder.ID_ASC,
)

data class CatalogCachePolicy(
  val cacheValidityMs: Long = DEFAULT_CACHE_TTL_MS,
  val periodicSyncIntervalDays: Long = DEFAULT_PERIODIC_SYNC_DAYS,
  val initialDetailBatchSize: Int = DEFAULT_INITIAL_DETAIL_BATCH,
  val backgroundDetailBatchSize: Int = DEFAULT_BACKGROUND_DETAIL_BATCH,
) {
  companion object {
    const val DEFAULT_CACHE_TTL_MS = 30L * 24L * 60L * 60L * 1000L
    const val DEFAULT_PERIODIC_SYNC_DAYS = 7L
    const val DEFAULT_INITIAL_DETAIL_BATCH = 18
    const val DEFAULT_BACKGROUND_DETAIL_BATCH = 24
  }
}

data class CatalogSyncState(
  val isSyncing: Boolean = false,
  val phaseLabel: String = "",
  val syncedListCount: Int = 0,
  val totalApiCount: Int = 0,
  val typesSynced: Boolean = false,
  val detailedCount: Int = 0,
  val lastFullSyncAt: Long = 0L,
  val errorMessage: String? = null,
  val isCacheValid: Boolean = false,
) {
  val progressFraction: Float
    get() =
      if (totalApiCount <= 0) 0f
      else (syncedListCount.toFloat() / totalApiCount.toFloat()).coerceIn(0f, 1f)
}

data class PokedexCatalogRow(
  val species: PokemonSpecies,
  val seen: Boolean,
  val caught: Boolean,
  val firstSeenAt: Long? = null,
  val caughtAt: Long? = null,
)

data class OwnedPokemon(
  val uid: Long = 0L,
  val speciesId: Int,
  val speciesName: String,
  val nickname: String? = null,
  val level: Int,
  val exp: Int,
  val currentHp: Int,
  val maxHp: Int,
  val attack: Int,
  val defense: Int,
  val speed: Int,
  val primaryType: String,
  val secondaryType: String? = null,
  val spriteUrl: String,
  val artworkUrl: String,
  val abilityName: String,
  val moves: List<PokemonMove>,
  val isInParty: Boolean,
  val partySlot: Int,
  val caughtBiome: String,
  val caughtAt: Long = System.currentTimeMillis(),
  val specialAttack: Int = attack,
  val specialDefense: Int = defense,
  val statusCondition: StatusCondition = StatusCondition.NONE,
  val friendship: Int = 70,
  val pendingMoves: List<PokemonMove> = emptyList(),
) {
  val displayName: String
    get() =
      nickname?.takeIf { it.isNotBlank() }
        ?: speciesName.split("-").joinToString(" ") { part ->
          part.replaceFirstChar { it.uppercase() }
        }

  val expForNextLevel: Int
    get() = level * level * 14

  val hpFraction: Float
    get() = if (maxHp <= 0) 0f else (currentHp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f)

  val isFainted: Boolean
    get() = currentHp <= 0
}

data class InventoryItem(
  val itemId: String,
  val name: String,
  val category: ItemCategory,
  val quantity: Int,
  val description: String,
  val price: Int,
  val power: Int,
)

data class Achievement(
  val id: String,
  val title: String,
  val description: String,
  val unlocked: Boolean = false,
  val unlockedAt: Long? = null,
)

data class TrainerProfile(
  val name: String = "Ashwin",
  val coins: Int = 500,
  val badges: Int = 0,
  val stepsWalked: Int = 0,
  val battlesWon: Int = 0,
  val pokemonCaught: Int = 1,
  val currentZoneId: String = ClassicStoryCatalog.STARTER_REGION_ID,
  val playerX: Int = 4,
  val playerY: Int = 5,
  val achievements: List<Achievement> = emptyList(),
  val lastSavedAt: Long = System.currentTimeMillis(),
  val unlockedRegionIds: Set<String> = setOf(ClassicStoryCatalog.STARTER_REGION_ID),
  val completedRegionIds: Set<String> = emptySet(),
  val defeatedBossIds: Set<String> = emptySet(),
  val earnedBadgeIds: Set<String> = emptySet(),
  val starterChosen: Boolean = true,
)

enum class TileType {
  PATH,
  GRASS,
  TREE,
  WATER,
  SHRINE,
  MART,
  HOUSE,
  NPC_RIVAL,
  PORTAL_NEXT,
  PORTAL_PREV,
  SIGN,
}

data class WorldZone(
  val id: String,
  val name: String,
  val subtitle: String,
  val minLevel: Int,
  val maxLevel: Int,
  val wildPoolIds: List<Int>,
  val preferredTypes: List<String> = emptyList(),
  val maxBaseStatTotal: Int = 520,
  val bossSpeciesId: Int,
  val bossLevel: Int,
  val bossTrainerName: String,
  val nextZoneId: String?,
  val prevZoneId: String?,
  val grid: List<List<TileType>>,
)

enum class BattleSubMenu {
  MAIN,
  FIGHT,
  BAG,
  PARTY,
}

enum class BattleOutcome {
  ONGOING,
  VICTORY,
  CAPTURED,
  DEFEAT,
  ESCAPED,
}

data class BattleState(
  val isTrainerBattle: Boolean = false,
  val trainerName: String? = null,
  val zoneName: String,
  val enemySpecies: PokemonSpecies,
  val enemyLevel: Int,
  val enemyCurrentHp: Int,
  val enemyMaxHp: Int,
  val enemyAttack: Int,
  val enemyDefense: Int,
  val enemySpeed: Int,
  val enemyMoves: List<PokemonMove>,
  val activePartyIndex: Int = 0,
  val subMenu: BattleSubMenu = BattleSubMenu.MAIN,
  val battleLog: String = "A wild Pokémon appeared!",
  val isPlayerTurn: Boolean = true,
  val isAnimating: Boolean = false,
  val captureBallShakes: Int = 0,
  val isThrowingBall: Boolean = false,
  val enemyHitTrigger: Int = 0,
  val playerHitTrigger: Int = 0,
  val outcome: BattleOutcome = BattleOutcome.ONGOING,
  val earnedExp: Int = 0,
  val earnedCoins: Int = 0,
  val adventureLocationId: String? = null,
  val classicBossZoneId: String? = null,
  val isDungeonBoss: Boolean = false,
  val isLegendaryEncounter: Boolean = false,
  val enemySpecialAttack: Int = enemyAttack,
  val enemySpecialDefense: Int = enemyDefense,
  val enemyAbilityName: String = "",
  val enemyStatus: StatusCondition = StatusCondition.NONE,
  val enemySleepTurnsRemaining: Int = 0,
  val enemyAttackStage: Int = 0,
  val playerStatus: StatusCondition = StatusCondition.NONE,
  val playerSleepTurnsRemaining: Int = 0,
  val playerAttackStage: Int = 0,
  val enemyRoster: List<com.example.domain.battle.TrainerBattleMember> = emptyList(),
  val activeEnemyIndex: Int = 0,
  val weather: WeatherState = WeatherState.CLEAR,
  val playerFlashFireBoosted: Boolean = false,
  val enemyFlashFireBoosted: Boolean = false,
  val battleId: String = "",
  val rewardsClaimed: Boolean = false,
  val requiresForcedSwitch: Boolean = false,
  val playerAttackTrigger: Int = 0,
  val enemyAttackTrigger: Int = 0,
  val lastDamageToEnemy: Int = 0,
  val lastDamageToPlayer: Int = 0,
  val lastHitWasCritical: Boolean = false,
  val lastEffectivenessBanner: String? = null,
  val playerLeveledUp: Boolean = false,
  val aiDifficulty: com.example.domain.battle.BattleAiDifficulty =
    if (isTrainerBattle) {
      com.example.domain.battle.BattleAiDifficulty.TRAINER_STRATEGIC
    } else {
      com.example.domain.battle.BattleAiDifficulty.WILD_SIMPLE
    },
)

object TypeChart {
  fun multiplier(moveType: String, defPrimary: String, defSecondary: String?): Float =
    TypeEffectivenessCalculator.multiplier(moveType, defPrimary, defSecondary)
}

object MoveJsonCodec {
  fun encodeMoves(moves: List<PokemonMove>): String {
    val array = JSONArray()
    moves.forEach { move ->
      val safeMaxPp = move.maxPp.coerceAtLeast(1)
      val safeCurrentPp = move.currentPp.coerceIn(0, safeMaxPp)
      array.put(
        JSONObject().apply {
          put("name", move.name)
          put("type", move.type)
          put("power", move.power)
          put("accuracy", move.accuracy)
          put("maxPp", safeMaxPp)
          put("currentPp", safeCurrentPp)
          put("category", move.category)
          put("description", move.description)
          put("priority", move.priority)
          put("inflictedStatus", move.inflictedStatus?.name ?: "")
          put("statusChancePercent", move.statusChancePercent)
          put("neverMisses", move.neverMisses)
          put("learnLevel", move.learnLevel.coerceIn(1, 100))
          if (move.healPercent != 0) put("healPercent", move.healPercent)
          if (move.recoilPercent != 0) put("recoilPercent", move.recoilPercent)
          if (move.drainPercent != 0) put("drainPercent", move.drainPercent)
          if (move.selfAttackStageDelta != 0) put("selfAttackStageDelta", move.selfAttackStageDelta)
          if (move.targetAttackStageDelta != 0) put("targetAttackStageDelta", move.targetAttackStageDelta)
        }
      )
    }
    return array.toString()
  }

  fun decodeMoves(json: String): List<PokemonMove> {
    if (json.isBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(json)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          val safeMaxPp = obj.optInt("maxPp", 25).coerceAtLeast(1)
          val safeCurrentPp = obj.optInt("currentPp", safeMaxPp).coerceIn(0, safeMaxPp)
          val statusRaw = obj.optString("inflictedStatus", "")
          val status =
            StatusCondition.fromNameOrNone(statusRaw).takeIf { it != StatusCondition.NONE }
          add(
            PokemonMove(
              name = obj.optString("name", "Tackle"),
              type = obj.optString("type", "normal"),
              power = obj.optInt("power", 40).coerceAtLeast(0),
              accuracy = obj.optInt("accuracy", 100).coerceIn(0, 100),
              maxPp = safeMaxPp,
              currentPp = safeCurrentPp,
              category = obj.optString("category", "Physical"),
              description = obj.optString("description", ""),
              priority = obj.optInt("priority", 0),
              inflictedStatus = status,
              statusChancePercent = obj.optInt("statusChancePercent", 0).coerceIn(0, 100),
              neverMisses = obj.optBoolean("neverMisses", false),
              learnLevel = obj.optInt("learnLevel", 1).coerceIn(1, 100),
              healPercent = obj.optInt("healPercent", 0).coerceIn(0, 100),
              recoilPercent = obj.optInt("recoilPercent", 0).coerceIn(0, 100),
              drainPercent = obj.optInt("drainPercent", 0).coerceIn(0, 100),
              selfAttackStageDelta = obj.optInt("selfAttackStageDelta", 0).coerceIn(-6, 6),
              targetAttackStageDelta = obj.optInt("targetAttackStageDelta", 0).coerceIn(-6, 6),
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  fun encodeAchievements(list: List<Achievement>): String {
    val array = JSONArray()
    list.forEach { item ->
      array.put(
        JSONObject().apply {
          put("id", item.id)
          put("title", item.title)
          put("description", item.description)
          put("unlocked", item.unlocked)
          put("unlockedAt", item.unlockedAt ?: 0L)
        }
      )
    }
    return array.toString()
  }

  fun decodeAchievements(json: String): List<Achievement> {
    if (json.isBlank()) return emptyList()
    return decodeAchievementsStrict(json).getOrDefault(emptyList())
  }

  fun decodeAchievementsStrict(json: String): Result<List<Achievement>> {
    val trimmed = json.trim()
    if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
      return Result.failure(CloudDataCorruptedException("Achievements JSON payload is blank or truncated."))
    }
    return try {
      val array = JSONArray(trimmed)
      val list =
        buildList {
          for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val id = obj.optString("id", "").trim()
            val title = obj.optString("title", "").trim()
            if (id.isBlank() || title.isBlank()) {
              throw CloudDataCorruptedException("Achievement entry $i missing id or title.")
            }
            val unlockedAt = obj.optLong("unlockedAt", 0L).takeIf { it > 0L }
            add(
              Achievement(
                id = id,
                title = title,
                description = obj.optString("description", ""),
                unlocked = obj.optBoolean("unlocked", false),
                unlockedAt = unlockedAt,
              )
            )
          }
        }
      Result.success(list)
    } catch (e: CloudDataCorruptedException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(CloudDataCorruptedException("Malformed achievements JSON payload.", e))
    }
  }

  fun encodeAbilities(list: List<PokemonAbilityInfo>): String {
    val array = JSONArray()
    list.forEach { item ->
      array.put(
        JSONObject().apply {
          put("name", item.name)
          put("isHidden", item.isHidden)
          put("slot", item.slot)
          put("description", item.description)
        }
      )
    }
    return array.toString()
  }

  fun decodeAbilities(json: String): List<PokemonAbilityInfo> {
    if (json.isBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(json)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          val name = obj.optString("name", "").trim()
          if (name.isNotBlank()) {
            add(
              PokemonAbilityInfo(
                name = name,
                isHidden = obj.optBoolean("isHidden", false),
                slot = obj.optInt("slot", i + 1),
                description = obj.optString("description", ""),
              )
            )
          }
        }
      }
    }.getOrDefault(emptyList())
  }

  fun encodeEvolutions(list: List<EvolutionRequirement>): String {
    val array = JSONArray()
    list.forEach { evo ->
      array.put(
        JSONObject().apply {
          put("trigger", evo.trigger.name)
          put("targetSpeciesId", evo.targetSpeciesId)
          put("targetSpeciesName", evo.targetSpeciesName)
          evo.minLevel?.let { put("minLevel", it) }
          evo.itemId?.let { put("itemId", it) }
          evo.minFriendship?.let { put("minFriendship", it) }
          put("requiresTrade", evo.requiresTrade)
        }
      )
    }
    return array.toString()
  }

  fun decodeEvolutions(json: String): List<EvolutionRequirement> {
    if (json.isBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(json)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          val trigger =
            EvolutionTrigger.entries.firstOrNull {
              it.name == obj.optString("trigger", "LEVEL_UP")
            } ?: EvolutionTrigger.LEVEL_UP
          val targetId = obj.optInt("targetSpeciesId", -1)
          val targetName = obj.optString("targetSpeciesName", "").trim()
          if (targetId > 0 && targetName.isNotBlank()) {
            add(
              EvolutionRequirement(
                trigger = trigger,
                targetSpeciesId = targetId,
                targetSpeciesName = targetName,
                minLevel = obj.optInt("minLevel", -1).takeIf { it > 0 },
                itemId = obj.optString("itemId", "").takeIf { it.isNotBlank() },
                minFriendship = obj.optInt("minFriendship", -1).takeIf { it > 0 },
                requiresTrade = obj.optBoolean("requiresTrade", false),
              )
            )
          }
        }
      }
    }.getOrDefault(emptyList())
  }
}
