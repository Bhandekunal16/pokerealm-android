package com.example.data.local

import com.example.domain.model.AdventureEncounterEntry
import com.example.domain.model.TimeOfDay
import com.example.domain.model.WeatherState
import com.example.domain.world.NpcSchedule
import com.example.domain.world.NpcScheduleSlot

/**
 * Explicit, catalog-driven Adventure Mode encounter tables (per location, time of day, and
 * weather) and dynamic NPC schedules. Uses real seeded Pokédex species IDs so offline and online
 * sessions produce authentic, deterministic spawns without arbitrary fallbacks.
 */
object AdventureWorldSchedules {

  private val ALL_TIMES = TimeOfDay.entries.toSet()
  private val DAYLIGHT = setOf(TimeOfDay.DAWN, TimeOfDay.DAY)
  private val TWILIGHT_NIGHT = setOf(TimeOfDay.DUSK, TimeOfDay.NIGHT)
  private val MORNING_EVENING = setOf(TimeOfDay.DAWN, TimeOfDay.DUSK)

  val encounterTablesByLocation: Map<String, List<AdventureEncounterEntry>> =
    mapOf(
      "whispering_woods" to
        listOf(
          AdventureEncounterEntry(10, 3, 5, weight = 22, allowedTimes = DAYLIGHT), // Caterpie
          AdventureEncounterEntry(16, 3, 6, weight = 24, allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY, TimeOfDay.DUSK)), // Pidgey
          AdventureEncounterEntry(1, 4, 6, weight = 12, allowedTimes = DAYLIGHT), // Bulbasaur
          AdventureEncounterEntry(11, 4, 6, weight = 14, allowedTimes = ALL_TIMES), // Metapod
          AdventureEncounterEntry(12, 5, 7, weight = 12, allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY), allowedWeathers = setOf(WeatherState.CLEAR)), // Butterfree
          AdventureEncounterEntry(19, 3, 6, weight = 20, allowedTimes = TWILIGHT_NIGHT), // Rattata
          AdventureEncounterEntry(92, 5, 7, weight = 14, allowedTimes = setOf(TimeOfDay.NIGHT)), // Gastly (nocturnal)
          AdventureEncounterEntry(39, 4, 6, weight = 12, allowedTimes = TWILIGHT_NIGHT, allowedWeathers = setOf(WeatherState.MIST, WeatherState.CLEAR)), // Jigglypuff
          AdventureEncounterEntry(25, 4, 7, weight = 16, allowedTimes = ALL_TIMES, allowedWeathers = setOf(WeatherState.RAIN)), // Pikachu in rain
          AdventureEncounterEntry(60, 4, 6, weight = 14, allowedTimes = ALL_TIMES, allowedWeathers = setOf(WeatherState.RAIN)), // Poliwag in rain
        ),
      "crystal_cavern" to
        listOf(
          AdventureEncounterEntry(74, 7, 10, weight = 28, allowedTimes = ALL_TIMES), // Geodude
          AdventureEncounterEntry(63, 7, 10, weight = 18, allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY, TimeOfDay.DUSK)), // Abra
          AdventureEncounterEntry(92, 8, 11, weight = 24, allowedTimes = TWILIGHT_NIGHT), // Gastly
          AdventureEncounterEntry(92, 8, 10, weight = 14, allowedTimes = DAYLIGHT, allowedWeathers = setOf(WeatherState.MIST)), // Gastly in cave mist
          AdventureEncounterEntry(75, 10, 12, weight = 10, allowedTimes = ALL_TIMES), // Graveler
        ),
      "abyssal_tunnels" to
        listOf(
          AdventureEncounterEntry(75, 12, 15, weight = 24, allowedTimes = ALL_TIMES), // Graveler
          AdventureEncounterEntry(92, 11, 14, weight = 20, allowedTimes = ALL_TIMES), // Gastly
          AdventureEncounterEntry(93, 13, 16, weight = 22, allowedTimes = TWILIGHT_NIGHT), // Haunter
          AdventureEncounterEntry(93, 13, 15, weight = 14, allowedTimes = DAYLIGHT, allowedWeathers = setOf(WeatherState.MIST)), // Haunter in mist
          AdventureEncounterEntry(64, 13, 16, weight = 12, allowedTimes = MORNING_EVENING), // Kadabra
        ),
      "sunlit_cove" to
        listOf(
          AdventureEncounterEntry(129, 5, 8, weight = 24, allowedTimes = ALL_TIMES), // Magikarp
          AdventureEncounterEntry(54, 6, 9, weight = 20, allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY, TimeOfDay.DUSK)), // Psyduck
          AdventureEncounterEntry(60, 6, 9, weight = 22, allowedTimes = ALL_TIMES), // Poliwag
          AdventureEncounterEntry(7, 6, 9, weight = 10, allowedTimes = DAYLIGHT, allowedWeathers = setOf(WeatherState.CLEAR, WeatherState.RAIN)), // Squirtle
          AdventureEncounterEntry(25, 7, 10, weight = 18, allowedTimes = ALL_TIMES, allowedWeathers = setOf(WeatherState.STORM, WeatherState.RAIN)), // Pikachu in storm/rain
          AdventureEncounterEntry(39, 6, 9, weight = 14, allowedTimes = setOf(TimeOfDay.NIGHT)), // Jigglypuff at night
        ),
      "coral_atoll" to
        listOf(
          AdventureEncounterEntry(54, 10, 13, weight = 20, allowedTimes = ALL_TIMES), // Psyduck
          AdventureEncounterEntry(60, 10, 13, weight = 18, allowedTimes = ALL_TIMES), // Poliwag
          AdventureEncounterEntry(8, 11, 14, weight = 14, allowedTimes = DAYLIGHT), // Wartortle
          AdventureEncounterEntry(129, 9, 12, weight = 16, allowedTimes = ALL_TIMES), // Magikarp
          AdventureEncounterEntry(134, 13, 15, weight = 12, allowedTimes = ALL_TIMES, allowedWeathers = setOf(WeatherState.RAIN, WeatherState.STORM)), // Vaporeon
          AdventureEncounterEntry(25, 11, 14, weight = 14, allowedTimes = TWILIGHT_NIGHT, allowedWeathers = setOf(WeatherState.STORM)), // Pikachu in storm night
          AdventureEncounterEntry(17, 11, 13, weight = 14, allowedTimes = DAYLIGHT, allowedWeathers = setOf(WeatherState.SUNLIGHT)), // Pidgeotto in sun
        ),
      "frostpeak_ridge" to
        listOf(
          AdventureEncounterEntry(75, 14, 17, weight = 22, allowedTimes = ALL_TIMES), // Graveler
          AdventureEncounterEntry(18, 15, 18, weight = 18, allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY, TimeOfDay.DUSK)), // Pidgeot
          AdventureEncounterEntry(26, 15, 18, weight = 16, allowedTimes = ALL_TIMES, allowedWeathers = setOf(WeatherState.STORM, WeatherState.SNOW)), // Raichu
          AdventureEncounterEntry(93, 15, 18, weight = 18, allowedTimes = TWILIGHT_NIGHT), // Haunter
          AdventureEncounterEntry(134, 15, 18, weight = 14, allowedTimes = ALL_TIMES, allowedWeathers = setOf(WeatherState.SNOW, WeatherState.MIST)), // Vaporeon in snow/mist
          AdventureEncounterEntry(133, 14, 16, weight = 12, allowedTimes = ALL_TIMES, allowedWeathers = setOf(WeatherState.CLEAR, WeatherState.SNOW)), // Eevee
        ),
      "aether_ruins" to
        listOf(
          AdventureEncounterEntry(64, 16, 20, weight = 22, allowedTimes = ALL_TIMES), // Kadabra
          AdventureEncounterEntry(93, 17, 20, weight = 24, allowedTimes = TWILIGHT_NIGHT), // Haunter
          AdventureEncounterEntry(39, 16, 19, weight = 14, allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY)), // Jigglypuff
          AdventureEncounterEntry(133, 16, 19, weight = 16, allowedTimes = MORNING_EVENING), // Eevee
          AdventureEncounterEntry(93, 17, 20, weight = 16, allowedTimes = DAYLIGHT, allowedWeathers = setOf(WeatherState.MIST)), // Haunter in mist
          AdventureEncounterEntry(26, 17, 20, weight = 14, allowedTimes = ALL_TIMES, allowedWeathers = setOf(WeatherState.STORM)), // Raichu in storm
        ),
      "abandoned_lab" to
        listOf(
          AdventureEncounterEntry(26, 18, 22, weight = 24, allowedTimes = ALL_TIMES), // Raichu
          AdventureEncounterEntry(64, 18, 22, weight = 22, allowedTimes = ALL_TIMES), // Kadabra
          AdventureEncounterEntry(93, 19, 22, weight = 20, allowedTimes = TWILIGHT_NIGHT), // Haunter
          AdventureEncounterEntry(94, 21, 23, weight = 10, allowedTimes = setOf(TimeOfDay.NIGHT)), // Gengar rare nocturnal
          AdventureEncounterEntry(25, 17, 20, weight = 14, allowedTimes = DAYLIGHT, allowedWeathers = setOf(WeatherState.STORM)), // Pikachu
        ),
      "mistveil_hamlet" to
        listOf(
          AdventureEncounterEntry(133, 12, 16, weight = 22, allowedTimes = ALL_TIMES), // Eevee
          AdventureEncounterEntry(39, 12, 15, weight = 22, allowedTimes = setOf(TimeOfDay.DUSK, TimeOfDay.NIGHT, TimeOfDay.DAWN)), // Jigglypuff
          AdventureEncounterEntry(25, 13, 16, weight = 18, allowedTimes = DAYLIGHT), // Pikachu
          AdventureEncounterEntry(2, 14, 17, weight = 14, allowedTimes = DAYLIGHT, allowedWeathers = setOf(WeatherState.SUNLIGHT, WeatherState.CLEAR)), // Ivysaur
          AdventureEncounterEntry(63, 13, 16, weight = 14, allowedTimes = ALL_TIMES, allowedWeathers = setOf(WeatherState.MIST)), // Abra in mist
        ),
      "solaris_sanctum" to
        listOf(
          AdventureEncounterEntry(5, 22, 25, weight = 24, allowedTimes = ALL_TIMES), // Charmeleon
          AdventureEncounterEntry(58, 21, 24, weight = 20, allowedTimes = DAYLIGHT), // Growlithe
          AdventureEncounterEntry(59, 23, 26, weight = 18, allowedTimes = ALL_TIMES, allowedWeathers = setOf(WeatherState.SUNLIGHT, WeatherState.ASHFALL)), // Arcanine
          AdventureEncounterEntry(6, 24, 27, weight = 12, allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY, TimeOfDay.DUSK)), // Charizard
          AdventureEncounterEntry(93, 22, 25, weight = 14, allowedTimes = setOf(TimeOfDay.NIGHT)), // Haunter at night
        ),
      "celestial_vault" to
        listOf(
          AdventureEncounterEntry(64, 24, 27, weight = 24, allowedTimes = ALL_TIMES), // Kadabra
          AdventureEncounterEntry(94, 25, 28, weight = 20, allowedTimes = TWILIGHT_NIGHT), // Gengar
          AdventureEncounterEntry(130, 25, 28, weight = 16, allowedTimes = ALL_TIMES, allowedWeathers = setOf(WeatherState.STORM)), // Gyarados
          AdventureEncounterEntry(143, 25, 28, weight = 16, allowedTimes = ALL_TIMES), // Snorlax
          AdventureEncounterEntry(65, 26, 29, weight = 10, allowedTimes = setOf(TimeOfDay.NIGHT, TimeOfDay.DUSK), allowedWeathers = setOf(WeatherState.MIST)), // Alakazam
        ),
    )

  /**
   * Centralized dynamic NPC schedules. Every quest-giving NPC sets `alwaysAvailableWhenQuestReady = true`
   * so completed objectives can always be turned in without soft-locking.
   */
  val npcSchedulesById: Map<String, NpcSchedule> =
    mapOf(
      "npc_ranger_rowan" to
        NpcSchedule(
          npcId = "npc_ranger_rowan",
          slots =
            listOf(
              NpcScheduleSlot(
                locationId = "whispering_woods",
                allowedTimes = setOf(TimeOfDay.DAWN),
                alternateDialogue =
                  "Good morning! Dawn dew wakes the Caterpie and Butterfree in Whispering Woods. Search for the Ancient Tree Hollow east of the trail!",
                statusLabel = "Morning Patrol",
              ),
              NpcScheduleSlot(
                locationId = "whispering_woods",
                allowedTimes = setOf(TimeOfDay.DAY, TimeOfDay.DUSK),
                statusLabel = "On Patrol",
              ),
              NpcScheduleSlot(
                locationId = "mistveil_hamlet",
                allowedTimes = setOf(TimeOfDay.NIGHT),
                statusLabel = "Resting at Hamlet",
              ),
            ),
          unavailableMessage = "Ranger Rowan leaves Whispering Woods at night to rest in Mistveil Hamlet.",
          alwaysAvailableWhenQuestReady = true,
        ),
      "npc_explorer_pip" to
        NpcSchedule(
          npcId = "npc_explorer_pip",
          slots =
            listOf(
              NpcScheduleSlot(
                locationId = "crystal_cavern",
                allowedTimes = ALL_TIMES,
                allowedWeathers = setOf(WeatherState.MIST),
                alternateDialogue =
                  "Whoa—cavern mist is rolling in! Ghost-type Gastly love this fog. Push the heavy boulder to descend into Abyssal Tunnels!",
                statusLabel = "Mapping Mist",
              ),
              NpcScheduleSlot(
                locationId = "crystal_cavern",
                allowedTimes = ALL_TIMES,
                statusLabel = "Exploring",
              ),
            ),
          unavailableMessage = "Explorer Pip is charting a nearby tunnel.",
          alwaysAvailableWhenQuestReady = true,
        ),
      "npc_mariner_cora" to
        NpcSchedule(
          npcId = "npc_mariner_cora",
          slots =
            listOf(
              NpcScheduleSlot(
                locationId = "sunlit_cove",
                allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY, TimeOfDay.DUSK),
                allowedWeathers = setOf(WeatherState.CLEAR, WeatherState.RAIN),
                statusLabel = "Watching Tide",
              ),
            ),
          unavailableMessage = "Mariner Cora steps indoors during severe storms or late at night.",
          alwaysAvailableWhenQuestReady = true,
        ),
      "npc_diver_kai" to
        NpcSchedule(
          npcId = "npc_diver_kai",
          slots =
            listOf(
              NpcScheduleSlot(
                locationId = "coral_atoll",
                allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY),
                alternateDialogue =
                  "Sunlight cuts right through the lagoon right now! Flip the sandbar switch to open the eastern grotto—or catch Vaporeon when rain arrives.",
                statusLabel = "Lagoon Dive",
              ),
              NpcScheduleSlot(
                locationId = "coral_atoll",
                allowedTimes = setOf(TimeOfDay.DUSK, TimeOfDay.NIGHT),
                statusLabel = "Night Watch",
              ),
            ),
          unavailableMessage = "Diver Kai is inspecting the outer reef.",
          alwaysAvailableWhenQuestReady = true,
        ),
      "npc_climber_nora" to
        NpcSchedule(
          npcId = "npc_climber_nora",
          slots =
            listOf(
              NpcScheduleSlot(
                locationId = "frostpeak_ridge",
                allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY, TimeOfDay.DUSK),
                allowedWeathers = setOf(WeatherState.SNOW),
                alternateDialogue =
                  "Fresh Alpine Snow! Ice and Steel vibes draw Raichu and Vaporeon along the ridge. Shift the boulder to reach the pass to Aether Ruins.",
                statusLabel = "Snow Watch",
              ),
              NpcScheduleSlot(
                locationId = "frostpeak_ridge",
                allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY, TimeOfDay.DUSK),
                statusLabel = "Base Camp",
              ),
            ),
          unavailableMessage = "Climber Nora hunkers inside her alpine tent at night.",
          alwaysAvailableWhenQuestReady = true,
        ),
      "npc_scholar_lyra" to
        NpcSchedule(
          npcId = "npc_scholar_lyra",
          slots =
            listOf(
              NpcScheduleSlot(
                locationId = "aether_ruins",
                allowedTimes = setOf(TimeOfDay.NIGHT, TimeOfDay.DUSK),
                alternateDialogue =
                  "The Solar Rune Obelisk hums loudest under twilight skies! Align it at (5,2) to unseal both Solaris Sanctum and the southern passage to Mistveil Hamlet.",
                statusLabel = "Stargazing",
              ),
              NpcScheduleSlot(
                locationId = "aether_ruins",
                allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY),
                statusLabel = "Studying Runes",
              ),
            ),
          unavailableMessage = "Scholar Lyra is recording glyphs inside the inner archive.",
          alwaysAvailableWhenQuestReady = true,
        ),
      "npc_researcher_mira" to
        NpcSchedule(
          npcId = "npc_researcher_mira",
          slots =
            listOf(
              NpcScheduleSlot(
                locationId = "abandoned_lab",
                allowedTimes = ALL_TIMES,
                allowedWeathers = setOf(WeatherState.STORM),
                alternateDialogue =
                  "Lightning surges just powered Lab X-7's auxiliary coils! Locate the security keycard to unlock the bulkhead to Celestial Vault.",
                statusLabel = "Power Surge Check",
              ),
              NpcScheduleSlot(
                locationId = "abandoned_lab",
                allowedTimes = ALL_TIMES,
                statusLabel = "Analyzing Logs",
              ),
            ),
          unavailableMessage = "Researcher Mira is calibrating sensors in another wing.",
          alwaysAvailableWhenQuestReady = true,
        ),
      "npc_elder_solon" to
        NpcSchedule(
          npcId = "npc_elder_solon",
          slots =
            listOf(
              NpcScheduleSlot(
                locationId = "mistveil_hamlet",
                allowedTimes = setOf(TimeOfDay.NIGHT),
                alternateDialogue =
                  "Under starlight, Mistveil Hamlet remembers ancient guardians—Moltres atop Solaris Sanctum and Mewtwo beneath Lab X-7. Rest well, traveler.",
                statusLabel = "Evening Vigil",
              ),
              NpcScheduleSlot(
                locationId = "mistveil_hamlet",
                allowedTimes = setOf(TimeOfDay.DAWN, TimeOfDay.DAY, TimeOfDay.DUSK),
                statusLabel = "Greeting Travelers",
              ),
            ),
          unavailableMessage = "Elder Solon is meditating in the sanctuary.",
          alwaysAvailableWhenQuestReady = true,
        ),
    )

  fun scheduleFor(npcId: String): NpcSchedule? = npcSchedulesById[npcId]
}
