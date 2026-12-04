package com.example.domain.world

import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureNpc
import com.example.domain.model.AdventurePuzzle
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.LocationPortal
import com.example.domain.model.PuzzleType
import com.example.domain.model.TimeOfDay
import com.example.domain.model.Treasure
import com.example.domain.model.WeatherState

sealed interface InteractionValidationResult {
  data object Allowed : InteractionValidationResult

  data class Blocked(val message: String, val hint: String? = null) : InteractionValidationResult
}

/**
 * Domain-layer validation for Adventure Mode interactions so availability and environmental rules
 * are strictly enforced independently of UI presentation.
 */
object AdventureInteractionValidator {

  fun validateNpcInteraction(
    npc: AdventureNpc,
    locationId: String,
    schedule: NpcSchedule?,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    progress: ExplorationProgress,
    trainerBadges: Int,
    locationNameLookup: (String) -> String,
    isQuestObjectiveReady: Boolean = false,
  ): InteractionValidationResult {
    return when (
      val availability =
        NpcScheduleEngine.evaluateAvailability(
          npc = npc,
          locationId = locationId,
          schedule = schedule,
          timeOfDay = timeOfDay,
          weather = weather,
          progress = progress,
          trainerBadges = trainerBadges,
          locationNameLookup = locationNameLookup,
          isQuestObjectiveReady = isQuestObjectiveReady,
        )
    ) {
      is NpcAvailability.Available -> InteractionValidationResult.Allowed
      is NpcAvailability.Relocated ->
        InteractionValidationResult.Blocked(
          message = "${availability.reason} ${availability.nextAvailableHint}",
          hint = availability.nextAvailableHint,
        )
      is NpcAvailability.Unavailable ->
        InteractionValidationResult.Blocked(
          message = "${availability.reason} ${availability.nextAvailableHint}",
          hint = availability.nextAvailableHint,
        )
    }
  }

  fun validateTreasureInteraction(
    treasure: Treasure,
    progress: ExplorationProgress,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
  ): InteractionValidationResult {
    if (treasure.id in progress.collectedTreasureIds) {
      return InteractionValidationResult.Blocked("This treasure chest has already been opened.")
    }
    if (treasure.requiresPuzzleId != null && treasure.requiresPuzzleId !in progress.solvedPuzzleIds) {
      return InteractionValidationResult.Blocked(
        message = "A seal guards ${treasure.name}. Solve the area's puzzle first!",
      )
    }
    if (treasure.requiredTimes.isNotEmpty() && timeOfDay !in treasure.requiredTimes) {
      val times = treasure.requiredTimes.joinToString("/") { it.periodDisplayName() }
      return InteractionValidationResult.Blocked(
        message = "${treasure.name} only shimmers into view during $times.",
        hint = "Return during $times.",
      )
    }
    if (treasure.requiredWeathers.isNotEmpty() && weather !in treasure.requiredWeathers) {
      val weathers = treasure.requiredWeathers.joinToString("/") { it.label }
      return InteractionValidationResult.Blocked(
        message = "${treasure.name} is sealed until the weather shifts to $weathers.",
        hint = "Requires $weathers.",
      )
    }
    return InteractionValidationResult.Allowed
  }

  fun validatePuzzleInteraction(
    puzzle: AdventurePuzzle,
    progress: ExplorationProgress,
  ): InteractionValidationResult {
    if (puzzle.id in progress.solvedPuzzleIds) {
      return InteractionValidationResult.Blocked("${puzzle.title} is already solved.")
    }
    if (puzzle.puzzleType == PuzzleType.KEY_DOOR &&
      puzzle.requiredKeyId != null &&
      puzzle.requiredKeyId !in progress.collectedKeys
    ) {
      return InteractionValidationResult.Blocked(
        message = "Locked! You need the matching key. Hint: ${puzzle.hint}",
        hint = puzzle.hint,
      )
    }
    return InteractionValidationResult.Allowed
  }

  fun validatePortalInteraction(
    portal: LocationPortal,
    destination: AdventureLocation?,
    isDestinationUnlocked: Boolean,
    progress: ExplorationProgress,
  ): InteractionValidationResult {
    if (portal.requiresPuzzleId != null && portal.requiresPuzzleId !in progress.solvedPuzzleIds) {
      return InteractionValidationResult.Blocked(
        message = "This passage is still sealed. Solve the nearby puzzle first!",
      )
    }
    if (destination == null) {
      return InteractionValidationResult.Blocked("This path leads nowhere.")
    }
    if (!isDestinationUnlocked) {
      return InteractionValidationResult.Blocked("Locked: ${destination.unlockDescription}")
    }
    return InteractionValidationResult.Allowed
  }

  fun validateLegendaryAltar(
    location: AdventureLocation,
    progress: ExplorationProgress,
  ): InteractionValidationResult {
    val legendaryId = location.legendarySpeciesId
      ?: return InteractionValidationResult.Blocked("The altar is quiet.")
    if (legendaryId in progress.caughtLegendaryIds) {
      return InteractionValidationResult.Blocked("You have already awakened and caught this shrine's guardian.")
    }
    return InteractionValidationResult.Allowed
  }
}
