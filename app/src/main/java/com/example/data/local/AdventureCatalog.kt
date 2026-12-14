package com.example.data.local

import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureMap
import com.example.domain.model.AdventureQuest

/**
 * Data-driven catalog of all interconnected open-world locations, multi-stage dungeons,
 * environmental puzzles, hidden treasures, NPCs, and adventure/legendary quests.
 */
object AdventureCatalog {
  val locations: List<AdventureLocation> =
    adventureCoreLocations + adventureFrontierLocations + adventureEndgameLocations

  val quests: List<AdventureQuest> = adventureQuestsCatalog

  val locationsWithEncounters: List<AdventureLocation> =
    locations.map { loc ->
      loc.copy(
        encounterTable =
          AdventureWorldSchedules.encounterTablesByLocation[loc.id].orEmpty()
      )
    }

  val map: AdventureMap = AdventureMap(locationsWithEncounters)

  fun npcScheduleFor(npcId: String) = AdventureWorldSchedules.scheduleFor(npcId)
}
