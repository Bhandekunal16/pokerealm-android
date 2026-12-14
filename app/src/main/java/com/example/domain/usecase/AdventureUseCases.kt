package com.example.domain.usecase

import com.example.domain.model.Achievement
import com.example.domain.model.AdventureEvent
import com.example.domain.model.AdventureEventKind
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventurePuzzle
import com.example.domain.model.AdventureQuest
import com.example.domain.model.AdventureQuestType
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.ItemCategory
import com.example.domain.model.LocationPortal
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.PuzzleType
import com.example.domain.model.TimeOfDay
import com.example.domain.model.Treasure
import com.example.domain.model.TreasureRewardType
import com.example.domain.model.WeatherState
import com.example.domain.repository.AdventureProgressRepository
import com.example.domain.repository.AdventureRepository
import com.example.domain.repository.AdventureRewardGateway
import com.example.domain.world.AdventureInteractionValidator
import com.example.domain.world.EnvironmentalEffectsEngine
import com.example.domain.world.InteractionValidationResult
import com.example.domain.world.WeatherEngine
import com.example.domain.world.periodDisplayName
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

data class ExploreTransitionResult(
  val enteredLocation: AdventureLocation,
  val newlyDiscovered: Boolean,
  val newlyUnlockedLocationNames: List<String>,
  val weather: WeatherState,
  val unlockedAchievements: List<Achievement>,
)

class DiscoverLocationUseCase(
  private val adventureRepository: AdventureRepository,
  private val progressRepository: AdventureProgressRepository,
  private val gameRepository: AdventureRewardGateway,
) {
  suspend operator fun invoke(
    locationId: String,
    trainerBadges: Int,
  ): Pair<Boolean, List<Achievement>> {
    val current = progressRepository.getProgressOnce()
    val updatedSet = current.discoveredLocationIds + locationId
    val tentative = current.copy(discoveredLocationIds = updatedSet)
    val unlockedIds = adventureRepository.evaluateUnlockedLocations(tentative, trainerBadges)
    val isFirstDiscovery = progressRepository.recordDiscoveryAndUnlocks(locationId, unlockedIds)

    val achievements = mutableListOf<Achievement>()
    if (isFirstDiscovery) {
      if (updatedSet.size >= 3) {
        gameRepository.unlockAdventureAchievement(
          id = "adv_explorer_3",
          title = "Trailblazer",
          description = "Discover 3 distinct locations in Adventure Mode.",
        )?.let { achievements.add(it) }
      }
      if (updatedSet.size >= adventureRepository.getAdventureMap().locations.size) {
        gameRepository.unlockAdventureAchievement(
          id = "adv_world_atlas",
          title = "Master Cartographer",
          description = "Discover every region, dungeon, and shrine in PokéRealm.",
        )?.let { achievements.add(it) }
      }
    }
    return isFirstDiscovery to achievements
  }
}

class ExploreLocationUseCase(
  private val adventureRepository: AdventureRepository,
  private val progressRepository: AdventureProgressRepository,
  private val discoverLocationUseCase: DiscoverLocationUseCase,
) {
  suspend fun travelToLocation(
    destinationLocationId: String,
    targetX: Int? = null,
    targetY: Int? = null,
    trainerBadges: Int,
    timeOfDay: TimeOfDay = TimeOfDay.fromHour(),
  ): Result<ExploreTransitionResult> {
    val location =
      adventureRepository.getLocation(destinationLocationId)
        ?: return Result.failure(IllegalArgumentException("Unknown location: $destinationLocationId"))
    val current = progressRepository.getProgressOnce()
    val isUnlocked = adventureRepository.isLocationUnlocked(location, current, trainerBadges)
    if (!isUnlocked) {
      return Result.failure(IllegalStateException("Locked: ${location.unlockDescription}"))
    }

    val prevUnlocked = current.unlockedLocationIds
    val (newlyDiscovered, achievements) =
      discoverLocationUseCase(location.id, trainerBadges)
    val weatherDecision =
      WeatherEngine.chooseWeatherForLocation(
        location = location,
        previousWeather = current.currentWeather,
        timeOfDay = timeOfDay,
      )
    val weather = weatherDecision.weather
    val spawnX = targetX ?: location.spawnX
    val spawnY = targetY ?: location.spawnY
    progressRepository.updatePosition(
      locationId = location.id,
      x = spawnX,
      y = spawnY,
      addSteps = 1,
      weather = weather,
      weatherRemainingMinutes = weatherDecision.durationGameMinutes,
    )

    val refreshed = progressRepository.getProgressOnce()
    val newUnlockNames =
      (refreshed.unlockedLocationIds - prevUnlocked).mapNotNull { id ->
        adventureRepository.getLocation(id)?.name
      }

    return Result.success(
      ExploreTransitionResult(
        enteredLocation = location,
        newlyDiscovered = newlyDiscovered,
        newlyUnlockedLocationNames = newUnlockNames,
        weather = weather,
        unlockedAchievements = achievements,
      )
    )
  }

  suspend fun enterPortal(
    portal: LocationPortal,
    trainerBadges: Int,
    timeOfDay: TimeOfDay = TimeOfDay.fromHour(),
  ): Result<ExploreTransitionResult> {
    val current = progressRepository.getProgressOnce()
    if (portal.requiresPuzzleId != null && portal.requiresPuzzleId !in current.solvedPuzzleIds) {
      return Result.failure(IllegalStateException("This passage is still sealed. Solve the nearby puzzle first!"))
    }
    return travelToLocation(
      destinationLocationId = portal.destinationLocationId,
      targetX = portal.destinationX,
      targetY = portal.destinationY,
      trainerBadges = trainerBadges,
      timeOfDay = timeOfDay,
    )
  }
}

data class TreasureCollectionResult(
  val treasure: Treasure,
  val message: String,
  val itemName: String? = null,
  val itemCategory: ItemCategory? = null,
  val itemQuantity: Int = 0,
  val coinsGranted: Int = 0,
  val keyName: String? = null,
  val unlockedAchievement: Achievement? = null,
)

class CollectTreasureUseCase(
  private val progressRepository: AdventureProgressRepository,
  private val gameRepository: AdventureRewardGateway,
) {
  private val collectionMutex = Mutex()

  suspend operator fun invoke(
    treasure: Treasure,
    timeOfDay: TimeOfDay? = null,
    weather: WeatherState? = null,
  ): Result<TreasureCollectionResult> =
    collectionMutex.withLock {
      val current = progressRepository.getProgressOnce()
      val resolvedTime = timeOfDay ?: TimeOfDay.fromHour()
      val resolvedWeather = weather ?: current.currentWeather
      val validation =
        AdventureInteractionValidator.validateTreasureInteraction(
          treasure = treasure,
          progress = current,
          timeOfDay = resolvedTime,
          weather = resolvedWeather,
        )
      if (validation is InteractionValidationResult.Blocked) {
        return@withLock Result.failure(IllegalStateException(validation.message))
      }

      // Persist collected state before granting coins/items so an interrupted run can never duplicate rewards.
      progressRepository.markTreasureCollected(
        treasureId = treasure.id,
        locationId = treasure.locationId,
        grantedKeyId = treasure.keyId,
      )

      when (treasure.rewardType) {
        TreasureRewardType.COINS -> {
          gameRepository.grantAdventureReward(coins = treasure.coins)
        }
        TreasureRewardType.ITEM -> {
          val itemId = treasure.itemId
          gameRepository.grantAdventureReward(
            coins = treasure.coins,
            itemId = itemId,
            itemQty = treasure.quantity,
          )
        }
        TreasureRewardType.KEY -> {
          if (treasure.coins > 0) {
            gameRepository.grantAdventureReward(coins = treasure.coins)
          }
        }
      }

      val updated = progressRepository.getProgressOnce()
      val ach =
        if (updated.collectedTreasureIds.size >= 4) {
          gameRepository.unlockAdventureAchievement(
            id = "adv_treasure_hunter",
            title = "Relic Seeker",
            description = "Find 4 hidden treasures across Adventure Mode.",
          )
        } else null

      val (resolvedItemName, resolvedCategory) = resolveItemMeta(treasure.itemId)
      val resolvedKeyName =
        treasure.keyId?.let { kid ->
          kid.replace("_", " ").split(" ").joinToString(" ") { p -> p.replaceFirstChar { it.uppercase() } }
        }

      val msg =
        when (treasure.rewardType) {
          TreasureRewardType.COINS -> "Found ${treasure.coins} PokéCoins inside ${treasure.name}!"
          TreasureRewardType.ITEM -> {
            val baseItem =
              if (resolvedItemName != null) "${treasure.quantity}x $resolvedItemName"
              else "${treasure.quantity}x ${treasure.name}"
            if (treasure.coins > 0) "Obtained $baseItem and ${treasure.coins} PokéCoins!"
            else "Obtained $baseItem!"
          }
          TreasureRewardType.KEY -> {
            val keyLabel = resolvedKeyName ?: treasure.name
            if (treasure.coins > 0) "Obtained $keyLabel and ${treasure.coins} PokéCoins!"
            else "Obtained $keyLabel! It can unlock sealed doors."
          }
        }

      Result.success(
        TreasureCollectionResult(
          treasure = treasure,
          message = msg,
          itemName = resolvedItemName,
          itemCategory = resolvedCategory,
          itemQuantity = if (treasure.rewardType == TreasureRewardType.ITEM) treasure.quantity else 0,
          coinsGranted = treasure.coins,
          keyName = if (treasure.rewardType == TreasureRewardType.KEY) (resolvedKeyName ?: treasure.name) else null,
          unlockedAchievement = ach,
        )
      )
    }

  private fun resolveItemMeta(itemId: String?): Pair<String?, ItemCategory?> {
    if (itemId.isNullOrBlank()) return null to null
    gameRepository.resolveItemDisplayMetadata(itemId)?.let { return it }
    return when (itemId) {
      "poke_ball" -> "Poké Ball" to ItemCategory.BALL
      "great_ball" -> "Great Ball" to ItemCategory.BALL
      "ultra_ball" -> "Ultra Ball" to ItemCategory.BALL
      "master_ball" -> "Master Ball" to ItemCategory.BALL
      "potion" -> "Potion" to ItemCategory.POTION
      "super_potion" -> "Super Potion" to ItemCategory.POTION
      "hyper_potion" -> "Hyper Potion" to ItemCategory.POTION
      "max_potion" -> "Max Potion" to ItemCategory.POTION
      "full_heal" -> "Full Heal" to ItemCategory.POTION
      "revive" -> "Revive" to ItemCategory.POTION
      else ->
        itemId.replace("_", " ").split(" ").joinToString(" ") { p -> p.replaceFirstChar { it.uppercase() } } to
          ItemCategory.STONE
    }
  }
}

data class PuzzleResolutionResult(
  val puzzle: AdventurePuzzle,
  val message: String,
  val unlockedLocationNames: List<String>,
  val unlockedAchievement: Achievement? = null,
)

class ResolvePuzzleUseCase(
  private val adventureRepository: AdventureRepository,
  private val progressRepository: AdventureProgressRepository,
  private val gameRepository: AdventureRewardGateway,
) {
  suspend operator fun invoke(
    puzzle: AdventurePuzzle,
    trainerBadges: Int,
  ): Result<PuzzleResolutionResult> {
    val current = progressRepository.getProgressOnce()
    if (puzzle.id in current.solvedPuzzleIds) {
      return Result.success(
        PuzzleResolutionResult(
          puzzle = puzzle,
          message = "${puzzle.title} is already solved.",
          unlockedLocationNames = emptyList(),
        )
      )
    }

    if (puzzle.puzzleType == PuzzleType.KEY_DOOR) {
      val keyId = puzzle.requiredKeyId
      if (keyId != null && keyId !in current.collectedKeys) {
        return Result.failure(
          IllegalStateException("Locked! You need the matching key (${puzzle.hint}).")
        )
      }
    }

    val prevUnlocked = current.unlockedLocationIds
    val nextProgress = current.copy(solvedPuzzleIds = current.solvedPuzzleIds + puzzle.id)
    val evaluatedUnlocked =
      adventureRepository.evaluateUnlockedLocations(nextProgress, trainerBadges)

    progressRepository.markPuzzleSolved(
      puzzleId = puzzle.id,
      locationId = puzzle.locationId,
      unlockedLocationIds = evaluatedUnlocked,
    )

    val newlyUnlockedNames =
      (evaluatedUnlocked - prevUnlocked).mapNotNull { adventureRepository.getLocation(it)?.name }

    val ach =
      if (nextProgress.solvedPuzzleIds.size >= 3) {
        gameRepository.unlockAdventureAchievement(
          id = "adv_puzzle_master",
          title = "Ancient Architect",
          description = "Solve 3 environmental puzzles in dungeons or ruins.",
        )
      } else null

    return Result.success(
      PuzzleResolutionResult(
        puzzle = puzzle,
        message = "${puzzle.title} solved! ${puzzle.rewardSummary}",
        unlockedLocationNames = newlyUnlockedNames,
        unlockedAchievement = ach,
      )
    )
  }
}

data class QuestCompletionResult(
  val quest: AdventureQuest,
  val rewardMessage: String,
  val unlockedLocationNames: List<String>,
  val unlockedAchievement: Achievement? = null,
)

class CompleteAdventureQuestUseCase(
  private val adventureRepository: AdventureRepository,
  private val progressRepository: AdventureProgressRepository,
  private val gameRepository: AdventureRewardGateway,
) {
  private val completionMutex = Mutex()
  fun isQuestObjectiveMet(quest: AdventureQuest, progress: ExplorationProgress): Boolean {
    return when (quest.questType) {
      AdventureQuestType.DISCOVER_LOCATION ->
        quest.targetLocationId != null && quest.targetLocationId in progress.discoveredLocationIds
      AdventureQuestType.SOLVE_PUZZLE ->
        quest.targetEntityId != null && quest.targetEntityId in progress.solvedPuzzleIds
      AdventureQuestType.COLLECT_TREASURE ->
        quest.targetEntityId != null && quest.targetEntityId in progress.collectedTreasureIds
      AdventureQuestType.DEFEAT_BOSS ->
        quest.targetLocationId != null && quest.targetLocationId in progress.defeatedBossLocationIds
      AdventureQuestType.DISCOVER_LEGENDARY -> {
        val spId = quest.targetEntityId?.toIntOrNull()
        spId != null && spId in progress.caughtLegendaryIds
      }
      AdventureQuestType.EXPLORE_COUNT ->
        progress.discoveredLocationIds.size >= quest.targetCount
    }
  }

  suspend operator fun invoke(
    quest: AdventureQuest,
    trainerBadges: Int,
  ): Result<QuestCompletionResult> =
    completionMutex.withLock {
      val current = progressRepository.getProgressOnce()
      if (quest.id in current.completedQuestIds) {
        return@withLock Result.failure(IllegalStateException("Quest already completed."))
      }
      if (!isQuestObjectiveMet(quest, current)) {
        return@withLock Result.failure(IllegalStateException("Quest objectives are not yet complete."))
      }

      val prevUnlocked = current.unlockedLocationIds
      val nextProgress = current.copy(completedQuestIds = current.completedQuestIds + quest.id)
      val evaluatedUnlocked =
        adventureRepository.evaluateUnlockedLocations(nextProgress, trainerBadges)

      // Persist completion first so concurrent or interrupted executions cannot grant duplicate rewards.
      progressRepository.completeQuest(quest.id, evaluatedUnlocked)

      gameRepository.grantAdventureReward(
        coins = quest.rewardCoins,
        itemId = quest.rewardItemId,
        itemQty = quest.rewardItemQty,
      )

      val newlyUnlockedNames =
        (evaluatedUnlocked - prevUnlocked).mapNotNull { adventureRepository.getLocation(it)?.name }

    val ach =
      if (quest.isLegendaryMission) {
        gameRepository.unlockAdventureAchievement(
          id = "adv_legend_seeker",
          title = "Mythic Witness",
          description = "Complete a Legendary Discovery expedition.",
        )
      } else null

    val rewardMsg =
      buildString {
        append("Completed \"${quest.title}\"! +${quest.rewardCoins} PokéCoins")
        if (quest.rewardItemId != null) {
          append(" & ${quest.rewardItemQty}x ${quest.rewardItemId.replace("_", " ").replaceFirstChar { it.uppercase() }}")
        }
      }

      Result.success(
        QuestCompletionResult(
          quest = quest,
          rewardMessage = rewardMsg,
          unlockedLocationNames = newlyUnlockedNames,
          unlockedAchievement = ach,
        )
      )
    }
}

data class TriggeredEventOutcome(
  val event: AdventureEvent,
  val encounterSpecies: PokemonSpecies? = null,
  val encounterLevel: Int? = null,
)

class TriggerAdventureEventUseCase(
  private val adventureRepository: AdventureRepository,
  private val progressRepository: AdventureProgressRepository,
  private val gameRepository: AdventureRewardGateway,
) {
  suspend fun rollRandomStepEvent(
    location: AdventureLocation,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    enrichOnline: Boolean,
    random: Random = Random.Default,
  ): TriggeredEventOutcome? {
    val modifiers = EnvironmentalEffectsEngine.evaluate(timeOfDay, weather, location.environment)
    val eventThreshold = modifiers.effectiveStepEventRate()
    val roll = random.nextFloat()
    if (roll > eventThreshold) return null

    progressRepository.incrementEventsTriggered()
    val progress = progressRepository.getProgressOnce()
    val normalized = roll / eventThreshold

    return when {
      normalized < 0.34f -> {
        // Rare weather/time-of-day wild encounter honoring strict encounter availability
        val picked =
          adventureRepository.pickScheduledAdventureEncounter(
            location = location,
            timeOfDay = timeOfDay,
            weather = weather,
            progress = progress,
            enrichOnline = enrichOnline,
            random = random,
          )
        if (picked == null) {
          val coins = random.nextInt(45, 110)
          gameRepository.grantAdventureReward(coins = coins)
          return TriggeredEventOutcome(
            event =
              AdventureEvent(
                id = "evt_cache_${location.id}",
                title = "Hidden Explorer Cache",
                description = "The area is quiet right now, but you found a supply pouch with $coins PokéCoins!",
                kind = AdventureEventKind.HIDDEN_CACHE,
                rewardCoins = coins,
              )
          )
        }
        val (species, baseLevel) = picked
        val level = (baseLevel + 1).coerceAtMost(40)
        TriggeredEventOutcome(
          event =
            AdventureEvent(
              id = "evt_rare_${location.id}",
              title = "${timeOfDay.periodDisplayName()} Sighting!",
              description =
                "Under ${weather.label.lowercase()}, a strong wild ${species.displayName} emerged from the shadows!",
              kind = AdventureEventKind.RARE_ENCOUNTER,
              speciesId = species.id,
              bonusLevel = 1,
            ),
          encounterSpecies = species,
          encounterLevel = level,
        )
      }
      normalized < 0.64f -> {
        val coins = random.nextInt(45, 110)
        gameRepository.grantAdventureReward(coins = coins)
        TriggeredEventOutcome(
          event =
            AdventureEvent(
              id = "evt_cache_${location.id}",
              title = "Hidden Explorer Cache",
              description = "You spotted a forgotten supply pouch tucked along the trail and gained $coins PokéCoins!",
              kind = AdventureEventKind.HIDDEN_CACHE,
              rewardCoins = coins,
            )
        )
      }
      normalized < 0.84f -> {
        val decision =
          WeatherEngine.nextWeather(
            currentWeather = weather,
            location = location,
            timeOfDay = timeOfDay,
            preferChange = true,
            random = random,
          )
        progressRepository.updateWeatherState(
          weather = decision.weather,
          weatherRemainingMinutes = decision.durationGameMinutes,
          markDirty = true,
        )
        TriggeredEventOutcome(
          event =
            AdventureEvent(
              id = "evt_weather_${location.id}",
              title = "Shifting Skies",
              description = "The atmosphere in ${location.name} shifted to ${decision.weather.label}!",
              kind = AdventureEventKind.WEATHER_SHIFT,
              newWeather = decision.weather,
            )
        )
      }
      else -> {
        gameRepository.healParty()
        TriggeredEventOutcome(
          event =
            AdventureEvent(
              id = "evt_spring_${location.id}",
              title = "Mysterious Spring Breeze",
              description = "A soothing aura swept across ${location.name}, restoring your party's vitality!",
              kind = AdventureEventKind.MYSTERIOUS_SHRINE,
            )
        )
      }
    }
  }
}
