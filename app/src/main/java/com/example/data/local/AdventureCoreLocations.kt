package com.example.data.local

import com.example.domain.model.AdventureEnvironmentType
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureNpc
import com.example.domain.model.AdventurePuzzle
import com.example.domain.model.AdventureTileType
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

internal fun parseAdventureGrid(rows: List<String>): List<List<AdventureTileType>> =
  rows.map { row ->
    row.map { ch ->
      when (ch) {
        'G' -> AdventureTileType.GRASS
        'T' -> AdventureTileType.TREE
        'W' -> AdventureTileType.WATER
        '#' -> AdventureTileType.ROCK_WALL
        ':' -> AdventureTileType.SAND
        '^' -> AdventureTileType.LAVA_ROCK
        'S' -> AdventureTileType.SHRINE
        'M' -> AdventureTileType.MART
        'H' -> AdventureTileType.HOUSE
        'N' -> AdventureTileType.NPC
        'B' -> AdventureTileType.BOSS
        '?' -> AdventureTileType.SIGN
        'C' -> AdventureTileType.CHEST
        '!' -> AdventureTileType.SWITCH
        'D' -> AdventureTileType.LOCKED_DOOR
        'X' -> AdventureTileType.SECRET_WALL
        'O' -> AdventureTileType.MOVABLE_BOULDER
        'E' -> AdventureTileType.DUNGEON_ENTRANCE
        'P' -> AdventureTileType.CHECKPOINT
        '<' -> AdventureTileType.EXIT_PORTAL
        'L' -> AdventureTileType.LEGENDARY_ALTAR
        else -> AdventureTileType.PATH
      }
    }
  }

internal val adventureCoreLocations: List<AdventureLocation> =
  listOf(
    // 1. FOREST
    AdventureLocation(
      id = "whispering_woods",
      name = "Whispering Woods",
      subtitle = "Mossy forest canopy with a hidden hollow • Lv 3–8",
      environment = AdventureEnvironmentType.FOREST,
      isDungeon = false,
      unlockRequirement = UnlockRequirement.AlwaysUnlocked,
      unlockDescription = "Starting frontier of Open Adventure",
      connectedLocationIds = listOf("crystal_cavern", "sunlit_cove", "mistveil_hamlet"),
      mapX = 0.18f,
      mapY = 0.36f,
      minLevel = 3,
      maxLevel = 8,
      preferredTypes = listOf("grass", "bug", "flying", "normal"),
      dayBonusTypes = listOf("grass", "bug"),
      nightBonusTypes = listOf("ghost", "dark", "poison"),
      fallbackPoolIds = listOf(1, 10, 11, 12, 16, 25),
      maxBaseStatTotal = 440,
      weatherPool = listOf(WeatherState.CLEAR, WeatherState.RAIN, WeatherState.MIST),
      spawnX = 4,
      spawnY = 5,
      grid =
        parseAdventureGrid(
          listOf(
            "TTTTTTTTTT",
            "T<XGGGG?MT",
            "TCTGGGG..T",
            "TTN..S...T",
            "T..GGGG.ET",
            "T...GGGG.T",
            "T..!...GGT",
            "T..GGGG.CT",
            "TWWW<.HTTT",
            "TTTTTTTTTT",
          )
        ),
      npcs =
        listOf(
          AdventureNpc(
            id = "npc_ranger_rowan",
            name = "Ranger Rowan",
            role = NpcRole.RANGER,
            x = 2,
            y = 3,
            dialogue =
              "Welcome to Whispering Woods! Rumor has it an ancient forest switch near the southern clearing reveals a secret passage to Mistveil Hamlet.",
            completedDialogue =
              "You found the hidden hollow! Mistveil Hamlet's Elder is searching for brave trainers.",
            questId = "quest_woods_secret",
          )
        ),
      treasures =
        listOf(
          Treasure(
            id = "treasure_woods_supply",
            locationId = "whispering_woods",
            x = 8,
            y = 7,
            name = "Ranger's Trail Chest",
            description = "A sturdy oak supply chest left along the forest clearing.",
            rewardType = TreasureRewardType.ITEM,
            rarity = ChestRarity.COMMON,
            itemId = "poke_ball",
            quantity = 3,
            coins = 100,
          ),
          Treasure(
            id = "treasure_woods_hollow",
            locationId = "whispering_woods",
            x = 1,
            y = 2,
            name = "Hollow Ranger Satchel",
            description = "A hidden stash left behind by ancient forest guardians.",
            rewardType = TreasureRewardType.ITEM,
            rarity = ChestRarity.RARE,
            itemId = "great_ball",
            quantity = 3,
            coins = 150,
            isHidden = true,
            requiresPuzzleId = "puzzle_woods_secret",
          ),
        ),
      puzzles =
        listOf(
          AdventurePuzzle(
            id = "puzzle_woods_secret",
            locationId = "whispering_woods",
            title = "Mossy Vine Switch",
            description = "A weathered stone switch hidden beneath twisted forest roots.",
            puzzleType = PuzzleType.SECRET_PASSAGE,
            triggerX = 3,
            triggerY = 6,
            targetX = 2,
            targetY = 1,
            hint = "Flip the switch in the southern glade (3,6) to shift the northern thicket.",
            rewardSummary = "The northwestern thicket parted, revealing a secret chest and path to Mistveil Hamlet!",
          )
        ),
      portals =
        listOf(
          LocationPortal(
            x = 8,
            y = 4,
            destinationLocationId = "crystal_cavern",
            destinationX = 1,
            destinationY = 5,
            label = "Enter Crystal Cavern",
            isDungeonEntrance = true,
          ),
          LocationPortal(
            x = 4,
            y = 8,
            destinationLocationId = "sunlit_cove",
            destinationX = 4,
            destinationY = 2,
            label = "Trail to Sunlit Cove",
          ),
          LocationPortal(
            x = 1,
            y = 1,
            destinationLocationId = "mistveil_hamlet",
            destinationX = 6,
            destinationY = 7,
            label = "Secret Path to Mistveil Hamlet",
            requiresPuzzleId = "puzzle_woods_secret",
          ),
        ),
      signs =
        listOf(
          LocationSign(
            x = 7,
            y = 1,
            title = "Whispering Woods Trailpost",
            message =
              "East: Crystal Cavern (2-Stage Dungeon)\nSouth: Sunlit Cove\nTip: Inspect glowing switches and cracked walls to uncover hidden routes.",
          )
        ),
    ),

    // 2. CAVE (Dungeon Stage 1/2)
    AdventureLocation(
      id = "crystal_cavern",
      name = "Crystal Cavern",
      subtitle = "Glowing quartz cave • Dungeon Stage 1/2 • Lv 6–12",
      environment = AdventureEnvironmentType.CAVE,
      isDungeon = true,
      stageNumber = 1,
      totalStages = 2,
      parentOverworldId = "whispering_woods",
      unlockRequirement = UnlockRequirement.AlwaysUnlocked,
      unlockDescription = "Accessible via Whispering Woods east entrance",
      connectedLocationIds = listOf("whispering_woods", "abyssal_tunnels"),
      mapX = 0.33f,
      mapY = 0.24f,
      minLevel = 6,
      maxLevel = 12,
      preferredTypes = listOf("rock", "ground", "poison", "dark"),
      dayBonusTypes = listOf("rock", "ground"),
      nightBonusTypes = listOf("ghost", "dark", "ice"),
      fallbackPoolIds = listOf(74, 75, 92, 63),
      maxBaseStatTotal = 490,
      weatherPool = listOf(WeatherState.MIST, WeatherState.CLEAR),
      spawnX = 1,
      spawnY = 5,
      grid =
        parseAdventureGrid(
          listOf(
            "##########",
            "#..GGGG#.#",
            "#..GGGGOE#",
            "#..#..##.#",
            "#.?.P....#",
            "#........#",
            "#<N..GGGG#",
            "#....GGG.#",
            "#..C.....#",
            "##########",
          )
        ),
      npcs =
        listOf(
          AdventureNpc(
            id = "npc_explorer_pip",
            name = "Explorer Pip",
            role = NpcRole.EXPLORER,
            x = 2,
            y = 6,
            dialogue =
              "Watch out! A heavy boulder blocks the descent to Abyssal Tunnels at the northeast ledge. Push it onto the cavern groove to clear the stairs!",
            completedDialogue =
              "Nice work clearing that boulder! Deeper in Abyssal Tunnels lies a locked iron gate and a tough Dungeon Warden.",
            questId = "quest_cavern_descent",
          )
        ),
      treasures =
        listOf(
          Treasure(
            id = "treasure_cavern_cache",
            locationId = "crystal_cavern",
            x = 3,
            y = 8,
            name = "Miner's Supply Chest",
            description = "Sturdy expedition supplies tucked behind crystal stalagmites.",
            rewardType = TreasureRewardType.ITEM,
            rarity = ChestRarity.COMMON,
            itemId = "super_potion",
            quantity = 2,
            coins = 180,
          )
        ),
      puzzles =
        listOf(
          AdventurePuzzle(
            id = "puzzle_cavern_boulder",
            locationId = "crystal_cavern",
            title = "Cavern Boulder Lock",
            description = "A massive granite boulder blocks the stairway descending into Abyssal Tunnels.",
            puzzleType = PuzzleType.BOULDER_PLATE,
            triggerX = 7,
            triggerY = 2,
            targetX = 7,
            targetY = 2,
            hint = "Push the boulder at (7,2) into the recessed floor socket.",
            rewardSummary = "The boulder clicked into the floor groove, opening the descent to Abyssal Tunnels!",
          )
        ),
      portals =
        listOf(
          LocationPortal(
            x = 1,
            y = 6,
            destinationLocationId = "whispering_woods",
            destinationX = 7,
            destinationY = 4,
            label = "Exit to Whispering Woods",
          ),
          LocationPortal(
            x = 8,
            y = 2,
            destinationLocationId = "abyssal_tunnels",
            destinationX = 1,
            destinationY = 5,
            label = "Descend to Abyssal Tunnels",
            requiresPuzzleId = "puzzle_cavern_boulder",
            isDungeonEntrance = true,
          ),
        ),
      signs =
        listOf(
          LocationSign(
            x = 2,
            y = 4,
            title = "Cavern Survey Note",
            message = "Activate the glowing Checkpoint Crystal nearby to restore your party inside the dungeon.",
          )
        ),
      checkpoints = listOf(DungeonCheckpoint(x = 4, y = 4, label = "Cavern Checkpoint Crystal")),
    ),

    // 3. UNDERGROUND TUNNEL (Dungeon Stage 2/2)
    AdventureLocation(
      id = "abyssal_tunnels",
      name = "Abyssal Tunnels",
      subtitle = "Subterranean vault • Dungeon Stage 2/2 • Lv 10–15",
      environment = AdventureEnvironmentType.UNDERGROUND_TUNNEL,
      isDungeon = true,
      stageNumber = 2,
      totalStages = 2,
      parentOverworldId = "whispering_woods",
      unlockRequirement = UnlockRequirement.RequiresLocationDiscovered("crystal_cavern"),
      unlockDescription = "Descend through Crystal Cavern",
      connectedLocationIds = listOf("crystal_cavern", "frostpeak_ridge"),
      mapX = 0.47f,
      mapY = 0.22f,
      minLevel = 10,
      maxLevel = 15,
      preferredTypes = listOf("ground", "rock", "steel", "dark", "ghost"),
      dayBonusTypes = listOf("rock", "steel"),
      nightBonusTypes = listOf("dark", "ghost"),
      fallbackPoolIds = listOf(75, 92, 93, 94),
      maxBaseStatTotal = 530,
      weatherPool = listOf(WeatherState.MIST, WeatherState.CLEAR),
      spawnX = 1,
      spawnY = 5,
      bossTrainerName = "Warden Flint",
      bossSpeciesId = 75,
      bossLevel = 16,
      bossTileX = 8,
      bossTileY = 4,
      grid =
        parseAdventureGrid(
          listOf(
            "##########",
            "#..GG#..C#",
            "#C.GG#GG.#",
            "#..###GG.#",
            "#....D..B#",
            "#.P..#...#",
            "#?.GG#GG.#",
            "#<...#GG<#",
            "##########",
            "##########",
          )
        ),
      treasures =
        listOf(
          Treasure(
            id = "treasure_abyss_key",
            locationId = "abyssal_tunnels",
            x = 1,
            y = 2,
            name = "Iron Vault Key",
            description = "A heavy iron key etched with subterranean runes.",
            rewardType = TreasureRewardType.KEY,
            rarity = ChestRarity.RARE,
            keyId = "abyssal_key",
            coins = 100,
          ),
          Treasure(
            id = "treasure_abyss_vault",
            locationId = "abyssal_tunnels",
            x = 8,
            y = 1,
            name = "Warden's Relic Coffer",
            description = "Rare Ultra Balls and coins guarded inside the sealed chamber.",
            rewardType = TreasureRewardType.ITEM,
            rarity = ChestRarity.EPIC,
            itemId = "ultra_ball",
            quantity = 2,
            coins = 300,
            requiresPuzzleId = "puzzle_abyss_door",
          ),
        ),
      puzzles =
        listOf(
          AdventurePuzzle(
            id = "puzzle_abyss_door",
            locationId = "abyssal_tunnels",
            title = "Sealed Iron Gate",
            description = "A reinforced tunnel door blocks access to Warden Flint and the mountain exit.",
            puzzleType = PuzzleType.KEY_DOOR,
            triggerX = 5,
            triggerY = 4,
            targetX = 5,
            targetY = 4,
            requiredKeyId = "abyssal_key",
            hint = "Iron Vault Key hidden in the northwest alcove (1,2)",
            rewardSummary = "Unlocked the Iron Vault Gate! You can now challenge Warden Flint and reach Frostpeak Ridge.",
          )
        ),
      portals =
        listOf(
          LocationPortal(
            x = 1,
            y = 7,
            destinationLocationId = "crystal_cavern",
            destinationX = 7,
            destinationY = 2,
            label = "Ascend to Crystal Cavern",
          ),
          LocationPortal(
            x = 8,
            y = 7,
            destinationLocationId = "frostpeak_ridge",
            destinationX = 2,
            destinationY = 5,
            label = "Emerge at Frostpeak Ridge",
            requiresPuzzleId = "puzzle_abyss_door",
          ),
        ),
      signs =
        listOf(
          LocationSign(
            x = 1,
            y = 6,
            title = "Tunnel Blueprint",
            message = "Grab the Iron Vault Key in the northwest chamber to unlock the Iron Gate (5,4).",
          )
        ),
      checkpoints = listOf(DungeonCheckpoint(x = 2, y = 5, label = "Abyssal Rest Crystal")),
    ),
  )
