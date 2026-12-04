package com.example.domain.world

import com.example.domain.model.AdventureNpc
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.TimeOfDay
import com.example.domain.model.WeatherState

/**
 * Defines a single scheduled availability window for an NPC. An NPC may have multiple rules
 * (e.g., patrolling one location during Day and resting at Hidden Village at Night, or providing
 * alternate weather/progression-dependent dialogue).
 */
data class NpcScheduleSlot(
  val locationId: String,
  val allowedTimes: Set<TimeOfDay> = TimeOfDay.entries.toSet(),
  val allowedWeathers: Set<WeatherState> = emptySet(), // empty = any weather
  val minBadges: Int = 0,
  val requiredQuestCompletedId: String? = null,
  val requiredQuestActiveId: String? = null,
  val alternateDialogue: String? = null,
  val statusLabel: String = "Available",
)

data class NpcSchedule(
  val npcId: String,
  val slots: List<NpcScheduleSlot>,
  val unavailableMessage: String,
  /**
   * When true and the NPC's quest is currently active and ready to turn in (or unstarted quest
   * dependency), guarantees the NPC remains reachable on return rather than soft-locking quests.
   */
  val alwaysAvailableWhenQuestReady: Boolean = true,
)

sealed interface NpcAvailability {
  val isAvailable: Boolean

  data class Available(
    val locationId: String,
    val dialogueOverride: String? = null,
    val statusLabel: String = "Available",
  ) : NpcAvailability {
    override val isAvailable: Boolean = true
  }

  data class Relocated(
    val currentLocationId: String,
    val reason: String,
    val nextAvailableHint: String,
  ) : NpcAvailability {
    override val isAvailable: Boolean = false
  }

  data class Unavailable(
    val reason: String,
    val nextAvailableHint: String,
  ) : NpcAvailability {
    override val isAvailable: Boolean = false
  }
}

/**
 * Evaluates dynamic NPC schedules against live in-game time, location, weather, quest state, and
 * trainer badge progression. Used by both domain interaction validation and Adventure map UI.
 */
object NpcScheduleEngine {

  fun evaluateAvailability(
    npc: AdventureNpc,
    locationId: String,
    schedule: NpcSchedule?,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    progress: ExplorationProgress,
    trainerBadges: Int,
    locationNameLookup: (String) -> String = { it },
    isQuestObjectiveReady: Boolean = false,
  ): NpcAvailability {
    if (schedule == null || schedule.slots.isEmpty()) {
      return NpcAvailability.Available(locationId = locationId)
    }

    // Never soft-lock a player trying to hand in a ready quest objective
    if (schedule.alwaysAvailableWhenQuestReady && isQuestObjectiveReady) {
      return NpcAvailability.Available(
        locationId = locationId,
        statusLabel = "Quest Ready",
      )
    }

    // 1. Check if any slot makes this NPC available right here right now
    val matchingHere =
      schedule.slots.firstOrNull { slot ->
        slot.locationId == locationId &&
          matchesConditions(slot, timeOfDay, weather, progress, trainerBadges)
      }
    if (matchingHere != null) {
      return NpcAvailability.Available(
        locationId = locationId,
        dialogueOverride = matchingHere.alternateDialogue,
        statusLabel = matchingHere.statusLabel,
      )
    }

    // 2. Check if the NPC is currently active at a different location
    val matchingElsewhere =
      schedule.slots.firstOrNull { slot ->
        slot.locationId != locationId &&
          matchesConditions(slot, timeOfDay, weather, progress, trainerBadges)
      }
    if (matchingElsewhere != null) {
      val destName = locationNameLookup(matchingElsewhere.locationId)
      val localSlot = schedule.slots.firstOrNull { it.locationId == locationId }
      val hint = buildHint(localSlot, locationNameLookup)
      return NpcAvailability.Relocated(
        currentLocationId = matchingElsewhere.locationId,
        reason = "${npc.name} is currently at $destName (${timeOfDay.periodDisplayName()}).",
        nextAvailableHint = hint,
      )
    }

    // 3. Otherwise temporarily unavailable at this location — provide a clear reason + next window
    val localSlot = schedule.slots.firstOrNull { it.locationId == locationId } ?: schedule.slots.first()
    val reason =
      when {
        trainerBadges < localSlot.minBadges ->
          "${npc.name} meets trainers with at least ${localSlot.minBadges} badge(s)."
        localSlot.requiredQuestCompletedId != null &&
          localSlot.requiredQuestCompletedId !in progress.completedQuestIds ->
          schedule.unavailableMessage
        localSlot.allowedWeathers.isNotEmpty() && weather !in localSlot.allowedWeathers ->
          "${npc.name} stepped indoors during ${weather.label.lowercase()}."
        timeOfDay !in localSlot.allowedTimes ->
          schedule.unavailableMessage
        else -> schedule.unavailableMessage
      }
    return NpcAvailability.Unavailable(
      reason = reason,
      nextAvailableHint = buildHint(localSlot, locationNameLookup),
    )
  }

  /**
   * Resolves context-aware dialogue taking into account quest completion, active schedule override,
   * badge progression, weather, and time of day.
   */
  fun resolveDialogue(
    npc: AdventureNpc,
    availability: NpcAvailability.Available,
    progress: ExplorationProgress,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    trainerBadges: Int,
  ): String {
    val questCompleted = npc.questId != null && npc.questId in progress.completedQuestIds
    if (questCompleted) {
      val badgeNote =
        if (trainerBadges >= 4) " With $trainerBadges badges, even Legendary shrines acknowledge you."
        else ""
      return "${npc.completedDialogue}$badgeNote"
    }
    availability.dialogueOverride?.let { return it }

    val atmosphereNote =
      when {
        weather == WeatherState.STORM -> " Watch your footing—this thunderstorm draws fierce Pokémon."
        weather == WeatherState.MIST -> " The mystic mist reveals rare sightings nearby."
        weather == WeatherState.SNOW -> " Stay warm; Alpine Snow brings Ice Pokémon down the ridge."
        weather == WeatherState.ASHFALL -> " Volcanic ash is drifting across the path."
        timeOfDay == TimeOfDay.NIGHT -> " Nocturnal species are especially active tonight."
        timeOfDay == TimeOfDay.DAWN -> " Early morning is the best time to spot shy Pokémon."
        else -> ""
      }
    return "${npc.dialogue}$atmosphereNote"
  }

  private fun matchesConditions(
    slot: NpcScheduleSlot,
    timeOfDay: TimeOfDay,
    weather: WeatherState,
    progress: ExplorationProgress,
    trainerBadges: Int,
  ): Boolean {
    if (timeOfDay !in slot.allowedTimes) return false
    if (slot.allowedWeathers.isNotEmpty() && weather !in slot.allowedWeathers) return false
    if (trainerBadges < slot.minBadges) return false
    if (slot.requiredQuestCompletedId != null &&
      slot.requiredQuestCompletedId !in progress.completedQuestIds
    ) {
      return false
    }
    if (slot.requiredQuestActiveId != null &&
      slot.requiredQuestActiveId !in progress.activeQuestIds
    ) {
      return false
    }
    return true
  }

  private fun buildHint(
    slot: NpcScheduleSlot?,
    locationNameLookup: (String) -> String,
  ): String {
    if (slot == null) return "Check back later."
    val parts = mutableListOf<String>()
    if (slot.allowedTimes.size < TimeOfDay.entries.size) {
      val times = slot.allowedTimes.joinToString("/") { it.periodDisplayName() }
      parts.add("during $times")
    }
    if (slot.allowedWeathers.isNotEmpty()) {
      val weathers = slot.allowedWeathers.joinToString("/") { it.label }
      parts.add("in $weathers")
    }
    if (slot.minBadges > 0) {
      parts.add("with ${slot.minBadges}+ badge(s)")
    }
    val where = locationNameLookup(slot.locationId)
    return if (parts.isEmpty()) "Returns to $where soon."
    else "Returns to $where ${parts.joinToString(" ")}."
  }
}
