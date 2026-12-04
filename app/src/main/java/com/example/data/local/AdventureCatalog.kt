package com.example.data.local

import com.example.domain.model.AdventureEnvironmentType
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureMap
import com.example.domain.model.AdventureNpc
import com.example.domain.model.AdventurePuzzle
import com.example.domain.model.AdventureQuest
import com.example.domain.model.AdventureQuestType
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

/**
 * Data-driven catalog of all interconnected open-world locations, multi-stage dungeons,
 * environmental puzzles, hidden treasures, NPCs, and adventure/legendary quests.
 */
object AdventureCatalog {

  private fun parseGrid(rows: List<String>): List<List<AdventureTileType>> =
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

  val locations: List<AdventureLocation> =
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
          parseGrid(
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
          parseGrid(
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
          parseGrid(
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

      // 4. BEACH
      AdventureLocation(
        id = "sunlit_cove",
        name = "Sunlit Cove",
        subtitle = "Tidal shoreline & sea breeze • Lv 5–10",
        environment = AdventureEnvironmentType.BEACH,
        isDungeon = false,
        unlockRequirement = UnlockRequirement.AlwaysUnlocked,
        unlockDescription = "South of Whispering Woods",
        connectedLocationIds = listOf("whispering_woods", "coral_atoll"),
        mapX = 0.22f,
        mapY = 0.66f,
        minLevel = 5,
        maxLevel = 10,
        preferredTypes = listOf("water", "electric", "flying"),
        dayBonusTypes = listOf("water", "flying"),
        nightBonusTypes = listOf("water", "electric", "dark"),
        fallbackPoolIds = listOf(7, 54, 60, 129, 25),
        maxBaseStatTotal = 470,
        weatherPool = listOf(WeatherState.CLEAR, WeatherState.RAIN, WeatherState.STORM),
        spawnX = 4,
        spawnY = 2,
        grid =
          parseGrid(
            listOf(
              "TTTTTTTTTT",
              "TH.:<:..MT",
              "T..::::.ST",
              "T.GG::N:?T",
              "T.GG:::::T",
              "TWW::::GGT",
              "TWWC:::GGT",
              "TWWW::::ET",
              "TWWWWWWWWT",
              "TTTTTTTTTT",
            )
          ),
        npcs =
          listOf(
            AdventureNpc(
              id = "npc_mariner_cora",
              name = "Mariner Cora",
              role = NpcRole.EXPLORER,
              x = 6,
              y = 3,
              dialogue =
                "The tide shifts fast out here! During Rain or Storms, rare Water and Electric Pokémon surface. Take the southeast ferry to Coral Atoll!",
              completedDialogue =
                "You charted Coral Atoll! Rumor says a hidden sandbar there hides treasure.",
              questId = "quest_atoll_voyage",
            )
          ),
        treasures =
          listOf(
            Treasure(
              id = "treasure_cove_pearls",
              locationId = "sunlit_cove",
              x = 3,
              y = 6,
              name = "Tidepool Treasure",
              description = "Glittering sea pearls & Poké Balls washed ashore.",
              rewardType = TreasureRewardType.ITEM,
              rarity = ChestRarity.COMMON,
              itemId = "great_ball",
              quantity = 2,
              coins = 160,
            )
          ),
        portals =
          listOf(
            LocationPortal(
              x = 4,
              y = 1,
              destinationLocationId = "whispering_woods",
              destinationX = 4,
              destinationY = 7,
              label = "North to Whispering Woods",
            ),
            LocationPortal(
              x = 8,
              y = 7,
              destinationLocationId = "coral_atoll",
              destinationX = 1,
              destinationY = 5,
              label = "Sail to Coral Atoll",
            ),
          ),
        signs =
          listOf(
            LocationSign(
              x = 8,
              y = 3,
              title = "Harbor Notice",
              message = "Ferry Pier at (8,7) departs continuously for Coral Atoll.",
            )
          ),
      ),

      // 5. ISLAND
      AdventureLocation(
        id = "coral_atoll",
        name = "Coral Atoll",
        subtitle = "Secluded reef island & hidden sandbar • Lv 8–14",
        environment = AdventureEnvironmentType.ISLAND,
        isDungeon = false,
        unlockRequirement = UnlockRequirement.RequiresLocationDiscovered("sunlit_cove"),
        unlockDescription = "Sail from Sunlit Cove",
        connectedLocationIds = listOf("sunlit_cove"),
        mapX = 0.14f,
        mapY = 0.87f,
        minLevel = 8,
        maxLevel = 14,
        preferredTypes = listOf("water", "electric", "dragon", "grass"),
        dayBonusTypes = listOf("water", "grass"),
        nightBonusTypes = listOf("electric", "dragon"),
        fallbackPoolIds = listOf(8, 54, 60, 129, 130, 134),
        maxBaseStatTotal = 540,
        weatherPool = listOf(WeatherState.SUNLIGHT, WeatherState.RAIN, WeatherState.STORM),
        spawnX = 1,
        spawnY = 5,
        bossTrainerName = "Ace Captain Drake",
        bossSpeciesId = 130,
        bossLevel = 16,
        bossTileX = 7,
        bossTileY = 2,
        grid =
          parseGrid(
            listOf(
              "WWWWWWWWWW",
              "WW::::::WW",
              "W::GGG:B:W",
              "W::!GG::?W",
              "W::S::N::W",
              "W::::####W",
              "W<:::X:::W",
              "WW:::#.C:W",
              "WWWWWWWWWW",
              "WWWWWWWWWW",
            )
          ),
        npcs =
          listOf(
            AdventureNpc(
              id = "npc_diver_kai",
              name = "Reef Diver Kai",
              role = NpcRole.EXPLORER,
              x = 6,
              y = 4,
              dialogue =
                "See that tidal stone switch northwest of the shrine? Flipping it drains the secret sandbar to the southeast!",
              completedDialogue = "You drained the secret sandbar and claimed the sea cache!",
            )
          ),
        treasures =
          listOf(
            Treasure(
              id = "treasure_atoll_grotto",
              locationId = "coral_atoll",
              x = 7,
              y = 7,
              name = "Sunken Reef Chest",
              description = "A coral-encrusted chest containing an Evolution Candy!",
              rewardType = TreasureRewardType.ITEM,
              rarity = ChestRarity.EPIC,
              itemId = "rare_candy",
              quantity = 1,
              coins = 250,
              isHidden = true,
              requiresPuzzleId = "puzzle_atoll_sandbar",
            )
          ),
        puzzles =
          listOf(
            AdventurePuzzle(
              id = "puzzle_atoll_sandbar",
              locationId = "coral_atoll",
              title = "Tidal Sandbar Switch",
              description = "A barnacle-covered tidal mechanism controlling the southeast reef barrier.",
              puzzleType = PuzzleType.SECRET_PASSAGE,
              triggerX = 3,
              triggerY = 3,
              targetX = 5,
              targetY = 6,
              hint = "Activate the tidal switch at (3,3) to lower the reef barrier at (5,6).",
              rewardSummary = "The reef parted, opening the secret sandbar to the Sunken Reef Chest!",
            )
          ),
        portals =
          listOf(
            LocationPortal(
              x = 1,
              y = 6,
              destinationLocationId = "sunlit_cove",
              destinationX = 7,
              destinationY = 7,
              label = "Sail Back to Sunlit Cove",
            )
          ),
        signs =
          listOf(
            LocationSign(
              x = 8,
              y = 3,
              title = "Coral Atoll Marker",
              message = "Challenge Ace Captain Drake at the northern reef or uncover the secret sandbar.",
            )
          ),
      ),

      // 6. MOUNTAIN
      AdventureLocation(
        id = "frostpeak_ridge",
        name = "Frostpeak Ridge",
        subtitle = "High-altitude alpine ridge • Lv 12–18",
        environment = AdventureEnvironmentType.MOUNTAIN,
        isDungeon = false,
        unlockRequirement =
          UnlockRequirement.RequiresAny(
            listOf(
              UnlockRequirement.RequiresLocationDiscovered("abyssal_tunnels"),
              UnlockRequirement.RequiresDiscoveredCount(3),
              UnlockRequirement.RequiresBadges(1),
            )
          ),
        unlockDescription = "Discover 3 locations, earn 1 Badge, or clear Abyssal Tunnels",
        connectedLocationIds = listOf("abyssal_tunnels", "aether_ruins", "abandoned_lab"),
        mapX = 0.58f,
        mapY = 0.37f,
        minLevel = 12,
        maxLevel = 18,
        preferredTypes = listOf("ice", "rock", "steel", "electric", "flying"),
        dayBonusTypes = listOf("rock", "flying", "ice"),
        nightBonusTypes = listOf("ice", "steel", "dark"),
        fallbackPoolIds = listOf(18, 26, 75, 143),
        maxBaseStatTotal = 550,
        weatherPool = listOf(WeatherState.SNOW, WeatherState.CLEAR, WeatherState.MIST, WeatherState.STORM),
        spawnX = 2,
        spawnY = 5,
        bossTrainerName = "Mountaineer Vance",
        bossSpeciesId = 143,
        bossLevel = 19,
        bossTileX = 7,
        bossTileY = 5,
        grid =
          parseGrid(
            listOf(
              "##########",
              "#..#.E.#.#",
              "#.S!.....#",
              "#..GGGG..#",
              "#..GGGG.<#",
              "#<.....B.#",
              "#...N.GG.#",
              "#?.##XGGC#",
              "#........#",
              "##########",
            )
          ),
        npcs =
          listOf(
            AdventureNpc(
              id = "npc_climber_nora",
              name = "Climber Nora",
              role = NpcRole.EXPLORER,
              x = 4,
              y = 6,
              dialogue =
                "The alpine lever near the Shrine shifts the rockslide protecting the southeast supply chest! Also watch for Abandoned Lab X-7 up north.",
              completedDialogue = "You cleared the alpine rockslide! Aether Ruins lies to the east.",
            )
          ),
        treasures =
          listOf(
            Treasure(
              id = "treasure_frost_candy",
              locationId = "frostpeak_ridge",
              x = 8,
              y = 7,
              name = "Summit Supply Pack",
              description = "Rare Candy & Hyper Potion stored by alpine rangers.",
              rewardType = TreasureRewardType.ITEM,
              rarity = ChestRarity.RARE,
              itemId = "rare_candy",
              quantity = 1,
              coins = 220,
              isHidden = true,
              requiresPuzzleId = "puzzle_frostpeak_slide",
            )
          ),
        puzzles =
          listOf(
            AdventurePuzzle(
              id = "puzzle_frostpeak_slide",
              locationId = "frostpeak_ridge",
              title = "Alpine Winch Lever",
              description = "A frozen winch mechanism above the ridge.",
              puzzleType = PuzzleType.SECRET_PASSAGE,
              triggerX = 3,
              triggerY = 2,
              targetX = 5,
              targetY = 7,
              hint = "Pull the winch lever at (3,2) to clear the southeast rockslide at (5,7).",
              rewardSummary = "The rockslide cleared, revealing the Summit Supply Pack!",
            )
          ),
        portals =
          listOf(
            LocationPortal(
              x = 1,
              y = 5,
              destinationLocationId = "abyssal_tunnels",
              destinationX = 7,
              destinationY = 7,
              label = "Enter Abyssal Tunnels",
              isDungeonEntrance = true,
            ),
            LocationPortal(
              x = 8,
              y = 4,
              destinationLocationId = "aether_ruins",
              destinationX = 2,
              destinationY = 4,
              label = "East to Aether Ruins",
            ),
            LocationPortal(
              x = 5,
              y = 1,
              destinationLocationId = "abandoned_lab",
              destinationX = 4,
              destinationY = 8,
              label = "Enter Abandoned Lab X-7",
              isDungeonEntrance = true,
            ),
          ),
        signs =
          listOf(
            LocationSign(
              x = 1,
              y = 7,
              title = "Summit Trail Sign",
              message = "North: Abandoned Lab X-7\nEast: Aether Ruins\nWest: Abyssal Tunnels",
            )
          ),
      ),

      // 7. ANCIENT RUINS
      AdventureLocation(
        id = "aether_ruins",
        name = "Aether Ruins",
        subtitle = "Rune-carved skyward sanctuary • Lv 15–22",
        environment = AdventureEnvironmentType.ANCIENT_RUINS,
        isDungeon = false,
        unlockRequirement = UnlockRequirement.RequiresLocationDiscovered("frostpeak_ridge"),
        unlockDescription = "Discover Frostpeak Ridge",
        connectedLocationIds = listOf("frostpeak_ridge", "solaris_sanctum", "mistveil_hamlet"),
        mapX = 0.74f,
        mapY = 0.50f,
        minLevel = 15,
        maxLevel = 22,
        preferredTypes = listOf("psychic", "ghost", "fairy", "rock", "dragon"),
        dayBonusTypes = listOf("psychic", "fairy"),
        nightBonusTypes = listOf("ghost", "dark", "dragon"),
        fallbackPoolIds = listOf(64, 93, 94, 39, 133),
        maxBaseStatTotal = 580,
        weatherPool = listOf(WeatherState.MIST, WeatherState.CLEAR, WeatherState.STORM),
        spawnX = 2,
        spawnY = 4,
        bossTrainerName = "Oracle Selene",
        bossSpeciesId = 94,
        bossLevel = 22,
        bossTileX = 6,
        bossTileY = 5,
        grid =
          parseGrid(
            listOf(
              "##########",
              "#..GGGG..#",
              "#.S..!...#",
              "#..N.GG?.#",
              "#<......E#",
              "#..GG.B..#",
              "#..GG....#",
              "#.##X##C.#",
              "#.##<##..#",
              "##########",
            )
          ),
        npcs =
          listOf(
            AdventureNpc(
              id = "npc_scholar_lyra",
              name = "Scholar Lyra",
              role = NpcRole.SCHOLAR,
              x = 3,
              y = 3,
              dialogue =
                "These ruins resonate with solar runes! Align the Rune Obelisk at (5,2) to unseal Solaris Sanctum to the east—home of a Legendary Flame Bird!",
              completedDialogue =
                "The Solar Seal is broken! Solaris Sanctum awaits to the east, and Mistveil Hamlet lies beyond the southern stone.",
              questId = "quest_ruins_alignment",
            )
          ),
        treasures =
          listOf(
            Treasure(
              id = "treasure_ruins_relic",
              locationId = "aether_ruins",
              x = 7,
              y = 7,
              name = "Astral Relic Chest",
              description = "Ancient Ultra Balls and gold coins preserved in stone.",
              rewardType = TreasureRewardType.ITEM,
              rarity = ChestRarity.EPIC,
              itemId = "ultra_ball",
              quantity = 3,
              coins = 350,
            )
          ),
        puzzles =
          listOf(
            AdventurePuzzle(
              id = "puzzle_ruins_runes",
              locationId = "aether_ruins",
              title = "Solar Rune Obelisk",
              description = "A towering stone obelisk etched with Dawn, Sun, and Flame glyphs.",
              puzzleType = PuzzleType.SWITCH_SEQUENCE,
              triggerX = 5,
              triggerY = 2,
              targetX = 8,
              targetY = 4,
              hint = "Align the Solar Obelisk at (5,2) to unlock Solaris Sanctum and the southern ruin gate.",
              rewardSummary = "Ancient runes flared gold! Solaris Sanctum (east) and the hidden southern wall are now open!",
              extraTargetCoords = listOf(4 to 7),
            )
          ),
        portals =
          listOf(
            LocationPortal(
              x = 1,
              y = 4,
              destinationLocationId = "frostpeak_ridge",
              destinationX = 7,
              destinationY = 4,
              label = "West to Frostpeak Ridge",
            ),
            LocationPortal(
              x = 8,
              y = 4,
              destinationLocationId = "solaris_sanctum",
              destinationX = 4,
              destinationY = 8,
              label = "Enter Solaris Sanctum",
              requiresPuzzleId = "puzzle_ruins_runes",
              isDungeonEntrance = true,
            ),
            LocationPortal(
              x = 4,
              y = 8,
              destinationLocationId = "mistveil_hamlet",
              destinationX = 4,
              destinationY = 2,
              label = "Passage to Mistveil Hamlet",
              requiresPuzzleId = "puzzle_ruins_runes",
            ),
          ),
        signs =
          listOf(
            LocationSign(
              x = 7,
              y = 3,
              title = "Aether Tablet",
              message = "When the Solar Rune Obelisk shines, the east sanctum and south sanctuary open.",
            )
          ),
      ),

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
          parseGrid(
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
          parseGrid(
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
          parseGrid(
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
          parseGrid(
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

  val quests: List<AdventureQuest> =
    listOf(
      AdventureQuest(
        id = "quest_woods_secret",
        title = "Secret of the Whispering Hollow",
        description = "Locate and trigger the Mossy Vine Switch in Whispering Woods to reveal the hidden passage.",
        questType = AdventureQuestType.SOLVE_PUZZLE,
        targetLocationId = "whispering_woods",
        targetEntityId = "puzzle_woods_secret",
        rewardCoins = 250,
        rewardItemId = "great_ball",
        rewardItemQty = 2,
      ),
      AdventureQuest(
        id = "quest_cavern_descent",
        title = "Beneath the Quartz",
        description = "Push aside the Cavern Boulder in Crystal Cavern and defeat Warden Flint inside Abyssal Tunnels.",
        questType = AdventureQuestType.DEFEAT_BOSS,
        targetLocationId = "abyssal_tunnels",
        rewardCoins = 400,
        rewardItemId = "hyper_potion",
        rewardItemQty = 2,
      ),
      AdventureQuest(
        id = "quest_atoll_voyage",
        title = "Chart Coral Atoll",
        description = "Sail across from Sunlit Cove and discover the secluded island of Coral Atoll.",
        questType = AdventureQuestType.DISCOVER_LOCATION,
        targetLocationId = "coral_atoll",
        rewardCoins = 300,
        rewardItemId = "super_potion",
        rewardItemQty = 2,
      ),
      AdventureQuest(
        id = "quest_ruins_alignment",
        title = "Awaken the Solar Obelisk",
        description = "Solve the Solar Rune Obelisk puzzle in Aether Ruins to unseal Solaris Sanctum.",
        questType = AdventureQuestType.SOLVE_PUZZLE,
        targetLocationId = "aether_ruins",
        targetEntityId = "puzzle_ruins_runes",
        rewardCoins = 450,
        rewardItemId = "ultra_ball",
        rewardItemQty = 2,
      ),
      AdventureQuest(
        id = "quest_lab_keycard",
        title = "Breach Lab X-7",
        description = "Recover the X-7 Security Keycard, open the Lab Bulkhead, and defeat Director Gideon.",
        questType = AdventureQuestType.DEFEAT_BOSS,
        targetLocationId = "abandoned_lab",
        rewardCoins = 500,
        rewardItemId = "rare_candy",
        rewardItemQty = 1,
      ),
      AdventureQuest(
        id = "quest_legend_moltres",
        title = "Legendary Expedition: Eternal Flame",
        description = "Enter Solaris Sanctum and capture the Legendary Fire Bird Moltres (#146).",
        questType = AdventureQuestType.DISCOVER_LEGENDARY,
        targetLocationId = "solaris_sanctum",
        targetEntityId = "146",
        rewardCoins = 1000,
        rewardItemId = "rare_candy",
        rewardItemQty = 2,
        isLegendaryMission = true,
      ),
      AdventureQuest(
        id = "quest_legend_mewtwo",
        title = "Legendary Expedition: Project Celestial",
        description = "Descend into Celestial Vault beneath Lab X-7 and capture Mewtwo (#150).",
        questType = AdventureQuestType.DISCOVER_LEGENDARY,
        targetLocationId = "celestial_vault",
        targetEntityId = "150",
        rewardCoins = 1200,
        rewardItemId = "ultra_ball",
        rewardItemQty = 5,
        isLegendaryMission = true,
      ),
      AdventureQuest(
        id = "quest_world_atlas",
        title = "Grand Frontier Atlas",
        description = "Discover all 11 open-world regions, dungeons, villages, and shrines across PokéRealm.",
        questType = AdventureQuestType.EXPLORE_COUNT,
        targetCount = 11,
        rewardCoins = 1500,
        rewardItemId = "rare_candy",
        rewardItemQty = 3,
      ),
    )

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
