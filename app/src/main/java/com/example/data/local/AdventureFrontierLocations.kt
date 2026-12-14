package com.example.data.local

import com.example.domain.model.AdventureEnvironmentType
import com.example.domain.model.AdventureLocation
import com.example.domain.model.AdventureNpc
import com.example.domain.model.AdventurePuzzle
import com.example.domain.model.ChestRarity
import com.example.domain.model.LocationPortal
import com.example.domain.model.LocationSign
import com.example.domain.model.NpcRole
import com.example.domain.model.PuzzleType
import com.example.domain.model.Treasure
import com.example.domain.model.TreasureRewardType
import com.example.domain.model.UnlockRequirement
import com.example.domain.model.WeatherState

internal val adventureFrontierLocations: List<AdventureLocation> =
  listOf(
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
        parseAdventureGrid(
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
        parseAdventureGrid(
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
        parseAdventureGrid(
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
        parseAdventureGrid(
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
  )
