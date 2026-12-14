package com.example.data.local

import com.example.domain.model.AdventureEnvironmentType
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureNpc
import com.example.domain.model.AdventurePuzzle
import com.example.domain.model.ChestRarity
import com.example.domain.model.DungeonCheckpoint
import com.example.domain.model.LocationPortal
import com.example.domain.model.LocationSign
import com.example.domain.model.NpcRole
import com.example.domain.model.PuzzleType
import com.example.domain.model.Treasure
import com.example.domain.model.TreasureRewardType
import com.example.domain.model.UnlockRequirement
import com.example.domain.model.WeatherState

internal val adventureEndgameLocations: List<AdventureLocation> =
  listOf(
    // 8. ABANDONED LABORATORY (Dungeon Stage 1/2 to Celestial Vault)
    AdventureLocation(
      id = "abandoned_lab",
      name = "Abandoned Lab X-7",
      subtitle = "Derelict research facility • Dungeon Stage 1/2 • Lv 16–24",
      environment = AdventureEnvironmentType.ABANDONED_LAB,
      isDungeon = true,
      stageNumber = 1,
      totalStages = 2,
      parentOverworldId = "frostpeak_ridge",
      unlockRequirement = UnlockRequirement.RequiresLocationDiscovered("frostpeak_ridge"),
      unlockDescription = "North entrance from Frostpeak Ridge",
      connectedLocationIds = listOf("frostpeak_ridge", "celestial_vault"),
      mapX = 0.58f,
      mapY = 0.14f,
      minLevel = 16,
      maxLevel = 24,
      preferredTypes = listOf("electric", "psychic", "steel", "poison"),
      dayBonusTypes = listOf("electric", "steel"),
      nightBonusTypes = listOf("psychic", "ghost", "poison"),
      fallbackPoolIds = listOf(26, 64, 93, 94),
      maxBaseStatTotal = 600,
      weatherPool = listOf(WeatherState.STORM, WeatherState.CLEAR),
      spawnX = 4,
      spawnY = 8,
      bossTrainerName = "Director Gideon",
      bossSpeciesId = 64,
      bossLevel = 24,
      bossTileX = 7,
      bossTileY = 3,
      grid =
        parseAdventureGrid(
          listOf(
            "##########",
            "#..GG#..E#",
            "#C.GG#GG.#",
            "#..###.B.#",
            "#....D...#",
            "#....#...#",
            "#.N..#GG.#",
            "#?.P.#.C.#",
            "#..<.#...#",
            "##########",
          )
        ),
      npcs =
        listOf(
          AdventureNpc(
            id = "npc_researcher_mira",
            name = "Dr. Mira",
            role = NpcRole.SCIENTIST,
            x = 2,
            y = 6,
            dialogue =
              "Project Celestial was sealed behind the east security bulkhead! Find the Lab Keycard in the northwest room to unlock it—and beware what sleeps inside the Celestial Vault.",
            completedDialogue =
              "You unlocked the bulkhead! The Celestial Vault holds the ultimate psychic anomaly.",
            questId = "quest_lab_keycard",
          )
        ),
      treasures =
        listOf(
          Treasure(
            id = "treasure_lab_keycard",
            locationId = "abandoned_lab",
            x = 1,
            y = 2,
            name = "X-7 Security Keycard",
            description = "Encrypted magnetic keycard granting access to Wing B.",
            rewardType = TreasureRewardType.KEY,
            rarity = ChestRarity.RARE,
            keyId = "lab_keycard",
            coins = 150,
          ),
          Treasure(
            id = "treasure_lab_cache",
            locationId = "abandoned_lab",
            x = 7,
            y = 7,
            name = "Prototype Case",
            description = "Experimental Hyper Potions & Rare Candy left by researchers.",
            rewardType = TreasureRewardType.ITEM,
            rarity = ChestRarity.EPIC,
            itemId = "hyper_potion",
            quantity = 2,
            coins = 320,
            requiresPuzzleId = "puzzle_lab_door",
          ),
        ),
      puzzles =
        listOf(
          AdventurePuzzle(
            id = "puzzle_lab_door",
            locationId = "abandoned_lab",
            title = "Lab Security Bulkhead",
            description = "A titanium bulkhead sealed by an encrypted keycard reader.",
            puzzleType = PuzzleType.KEY_DOOR,
            triggerX = 5,
            triggerY = 4,
            targetX = 5,
            targetY = 4,
            requiredKeyId = "lab_keycard",
            hint = "X-7 Security Keycard in the northwest lab bay (1,2)",
            rewardSummary = "Security Bulkhead disengaged! Access to Director Gideon and Celestial Vault unlocked.",
          )
        ),
      portals =
        listOf(
          LocationPortal(
            x = 3,
            y = 8,
            destinationLocationId = "frostpeak_ridge",
            destinationX = 5,
            destinationY = 2,
            label = "Exit to Frostpeak Ridge",
          ),
          LocationPortal(
            x = 8,
            y = 1,
            destinationLocationId = "celestial_vault",
            destinationX = 4,
            destinationY = 8,
            label = "Enter Celestial Vault",
            requiresPuzzleId = "puzzle_lab_door",
            isDungeonEntrance = true,
          ),
        ),
      signs =
        listOf(
          LocationSign(
            x = 1,
            y = 7,
            title = "Lab Terminal Log #07",
            message = "ALERT: Containment door (5,4) requires X-7 Keycard. Celestial Vault portal active at (8,1).",
          )
        ),
      checkpoints = listOf(DungeonCheckpoint(x = 3, y = 7, label = "Lab Med-Station")),
    ),

    // 9. HIDDEN VILLAGE
    AdventureLocation(
      id = "mistveil_hamlet",
      name = "Mistveil Hamlet",
      subtitle = "Hidden mountain-hollow sanctuary • Lv 12–16",
      environment = AdventureEnvironmentType.HIDDEN_VILLAGE,
      isDungeon = false,
      unlockRequirement =
        UnlockRequirement.RequiresAny(
          listOf(
            UnlockRequirement.RequiresPuzzleSolved("puzzle_woods_secret"),
            UnlockRequirement.RequiresPuzzleSolved("puzzle_ruins_runes"),
          )
        ),
      unlockDescription = "Find the secret passage in Whispering Woods or Aether Ruins",
      connectedLocationIds = listOf("whispering_woods", "aether_ruins"),
      mapX = 0.48f,
      mapY = 0.78f,
      minLevel = 12,
      maxLevel = 16,
      preferredTypes = listOf("fairy", "psychic", "grass", "normal"),
      dayBonusTypes = listOf("fairy", "grass"),
      nightBonusTypes = listOf("psychic", "ghost"),
      fallbackPoolIds = listOf(39, 133, 25, 3),
      maxBaseStatTotal = 540,
      weatherPool = listOf(WeatherState.MIST, WeatherState.CLEAR, WeatherState.SUNLIGHT),
      spawnX = 4,
      spawnY = 5,
      grid =
        parseAdventureGrid(
          listOf(
            "TTTTTTTTTT",
            "T...<....T",
            "T.M....S.T",
            "T...N....T",
            "T.GG..GG.T",
            "T.GG..?.GT",
            "T........T",
            "TC.....<.T",
            "TWWH.H.WWT",
            "TTTTTTTTTT",
          )
        ),
      npcs =
        listOf(
          AdventureNpc(
            id = "npc_elder_solon",
            name = "Elder Solon",
            role = NpcRole.ELDER,
            x = 4,
            y = 3,
            dialogue =
              "Few travelers ever discover Mistveil Hamlet! Legends tell of the Flame Phoenix Moltres resting inside Solaris Sanctum beyond Aether Ruins. Seek it out!",
            completedDialogue =
              "You tamed the Eternal Flame of Solaris Sanctum! Mistveil Hamlet will sing of your journey for generations.",
            questId = "quest_legend_moltres",
          )
        ),
      treasures =
        listOf(
          Treasure(
            id = "treasure_village_heirloom",
            locationId = "mistveil_hamlet",
            x = 1,
            y = 7,
            name = "Elder's Relic Chest",
            description = "A village heirloom holding Rare Candy and Ultra Balls.",
            rewardType = TreasureRewardType.ITEM,
            rarity = ChestRarity.EPIC,
            itemId = "ultra_ball",
            quantity = 3,
            coins = 300,
          )
        ),
      portals =
        listOf(
          LocationPortal(
            x = 4,
            y = 1,
            destinationLocationId = "aether_ruins",
            destinationX = 4,
            destinationY = 6,
            label = "North to Aether Ruins",
          ),
          LocationPortal(
            x = 7,
            y = 7,
            destinationLocationId = "whispering_woods",
            destinationX = 2,
            destinationY = 2,
            label = "Secret Trail to Whispering Woods",
          ),
        ),
      signs =
        listOf(
          LocationSign(
            x = 6,
            y = 5,
            title = "Mistveil Stone",
            message = "Rest at the Village Shrine, stock up at the Mart, and speak with Elder Solon about the Legendary Expedition.",
          )
        ),
    ),

    // 10. LEGENDARY SHRINE 1 (Moltres)
    AdventureLocation(
      id = "solaris_sanctum",
      name = "Solaris Sanctum",
      subtitle = "Legendary Shrine of Eternal Flame • Lv 22–28",
      environment = AdventureEnvironmentType.LEGENDARY_SHRINE,
      isDungeon = true,
      stageNumber = 1,
      totalStages = 1,
      parentOverworldId = "aether_ruins",
      unlockRequirement = UnlockRequirement.RequiresPuzzleSolved("puzzle_ruins_runes"),
      unlockDescription = "Align the Solar Rune Obelisk in Aether Ruins",
      connectedLocationIds = listOf("aether_ruins"),
      mapX = 0.88f,
      mapY = 0.35f,
      minLevel = 22,
      maxLevel = 28,
      preferredTypes = listOf("fire", "flying", "dragon"),
      dayBonusTypes = listOf("fire", "flying"),
      nightBonusTypes = listOf("fire", "dragon"),
      fallbackPoolIds = listOf(5, 6, 59),
      maxBaseStatTotal = 650,
      weatherPool = listOf(WeatherState.SUNLIGHT, WeatherState.ASHFALL),
      spawnX = 4,
      spawnY = 8,
      legendarySpeciesId = 146, // Moltres
      legendaryLevel = 28,
      legendaryTileX = 4,
      legendaryTileY = 2,
      legendaryQuestId = "quest_legend_moltres",
      grid =
        parseAdventureGrid(
          listOf(
            "##########",
            "#^^....^^#",
            "#^^.L..^^#",
            "#........#",
            "#..^..^..#",
            "#..GGGG.C#",
            "#.P...?.^#",
            "#..^..^..#",
            "#..<.....#",
            "##########",
          )
        ),
      treasures =
        listOf(
          Treasure(
            id = "treasure_solaris_crest",
            locationId = "solaris_sanctum",
            x = 8,
            y = 5,
            name = "Phoenix Feather Coffer",
            description = "Sacred shrine supplies forged for legendary battles.",
            rewardType = TreasureRewardType.ITEM,
            rarity = ChestRarity.LEGENDARY,
            itemId = "ultra_ball",
            quantity = 4,
            coins = 500,
          )
        ),
      portals =
        listOf(
          LocationPortal(
            x = 3,
            y = 8,
            destinationLocationId = "aether_ruins",
            destinationX = 7,
            destinationY = 4,
            label = "Exit to Aether Ruins",
          )
        ),
      signs =
        listOf(
          LocationSign(
            x = 6,
            y = 6,
            title = "Solaris Inscription",
            message = "Approach the Legendary Altar (4,2) to awaken the Flame Guardian Moltres!",
          )
        ),
      checkpoints = listOf(DungeonCheckpoint(x = 2, y = 6, label = "Ember Shrine Checkpoint")),
    ),

    // 11. LEGENDARY SHRINE 2 (Mewtwo — Stage 2 of Abandoned Lab)
    AdventureLocation(
      id = "celestial_vault",
      name = "Celestial Vault",
      subtitle = "Legendary Chamber • Dungeon Stage 2/2 • Lv 25–32",
      environment = AdventureEnvironmentType.LEGENDARY_SHRINE,
      isDungeon = true,
      stageNumber = 2,
      totalStages = 2,
      parentOverworldId = "frostpeak_ridge",
      unlockRequirement = UnlockRequirement.RequiresPuzzleSolved("puzzle_lab_door"),
      unlockDescription = "Unlock the Security Bulkhead in Abandoned Lab X-7",
      connectedLocationIds = listOf("abandoned_lab"),
      mapX = 0.82f,
      mapY = 0.14f,
      minLevel = 25,
      maxLevel = 32,
      preferredTypes = listOf("psychic", "electric", "steel", "dragon"),
      dayBonusTypes = listOf("psychic", "steel"),
      nightBonusTypes = listOf("psychic", "dark", "ghost"),
      fallbackPoolIds = listOf(64, 94, 130, 143),
      maxBaseStatTotal = 680,
      weatherPool = listOf(WeatherState.STORM, WeatherState.MIST),
      spawnX = 4,
      spawnY = 8,
      legendarySpeciesId = 150, // Mewtwo
      legendaryLevel = 32,
      legendaryTileX = 4,
      legendaryTileY = 2,
      legendaryQuestId = "quest_legend_mewtwo",
      grid =
        parseAdventureGrid(
          listOf(
            "##########",
            "#........#",
            "#...L....#",
            "#.#....#.#",
            "#C.GGGG..#",
            "#..GGGG..#",
            "#.P....?.#",
            "#.#....#.#",
            "#..<.....#",
            "##########",
          )
        ),
      treasures =
        listOf(
          Treasure(
            id = "treasure_vault_master",
            locationId = "celestial_vault",
            x = 1,
            y = 4,
            name = "Containment Supply Case",
            description = "Emergency Ultra Balls & Rare Candy inside the chamber.",
            rewardType = TreasureRewardType.ITEM,
            rarity = ChestRarity.LEGENDARY,
            itemId = "rare_candy",
            quantity = 2,
            coins = 600,
          )
        ),
      portals =
        listOf(
          LocationPortal(
            x = 3,
            y = 8,
            destinationLocationId = "abandoned_lab",
            destinationX = 7,
            destinationY = 1,
            label = "Exit to Abandoned Lab X-7",
          )
        ),
      signs =
        listOf(
          LocationSign(
            x = 7,
            y = 6,
            title = "Vault Warning",
            message = "Psychic waves peak at the Celestial Altar (4,2). Prepare Ultra Balls before challenging Mewtwo!",
          )
        ),
      checkpoints = listOf(DungeonCheckpoint(x = 2, y = 6, label = "Vault Stabilizer Checkpoint")),
    ),
  )
