package com.example.data.local

import com.example.domain.model.Achievement
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
import com.example.domain.model.TileType
import com.example.domain.model.WorldZone

internal val seedInitialInventory: List<InventoryItem> =
  listOf(
    InventoryItem(
      itemId = "poke_ball",
      name = "Poké Ball",
      category = ItemCategory.BALL,
      quantity = 10,
      description = "Standard capsule for catching wild Pokémon.",
      price = 100,
      power = 1,
    ),
    InventoryItem(
      itemId = "great_ball",
      name = "Great Ball",
      category = ItemCategory.BALL,
      quantity = 3,
      description = "High-performance ball with 1.5x catch rate.",
      price = 250,
      power = 2,
    ),
    InventoryItem(
      itemId = "ultra_ball",
      name = "Ultra Ball",
      category = ItemCategory.BALL,
      quantity = 1,
      description = "Elite capture sphere with 2.2x catch rate.",
      price = 500,
      power = 3,
    ),
    InventoryItem(
      itemId = "potion",
      name = "Potion",
      category = ItemCategory.POTION,
      quantity = 5,
      description = "Restores 35 HP to one Pokémon in battle or party.",
      price = 120,
      power = 35,
    ),
    InventoryItem(
      itemId = "super_potion",
      name = "Super Potion",
      category = ItemCategory.POTION,
      quantity = 2,
      description = "Restores 85 HP to one Pokémon.",
      price = 320,
      power = 85,
    ),
    InventoryItem(
      itemId = "full_heal",
      name = "Full Heal",
      category = ItemCategory.POTION,
      quantity = 2,
      description = "Cures Burn, Poison, Paralysis, Sleep, or Freeze in battle.",
      price = 200,
      power = 0,
    ),
    InventoryItem(
      itemId = "revive",
      name = "Revive",
      category = ItemCategory.POTION,
      quantity = 1,
      description = "Revives a fainted party Pokémon and restores half of its max HP.",
      price = 450,
      power = 50,
    ),
    InventoryItem(
      itemId = "rare_candy",
      name = "Rare Candy",
      category = ItemCategory.STONE,
      quantity = 1,
      description = "Instantly levels up a Pokémon by +1 and triggers evolution if ready!",
      price = 650,
      power = 1,
    ),
    InventoryItem(
      itemId = "fire_stone",
      name = "Fire Stone",
      category = ItemCategory.STONE,
      quantity = 1,
      description = "A peculiar stone that triggers Fire-type evolution in Growlithe or Eevee.",
      price = 800,
      power = 1,
    ),
    InventoryItem(
      itemId = "water_stone",
      name = "Water Stone",
      category = ItemCategory.STONE,
      quantity = 1,
      description = "A clear blue stone that evolves Eevee into Vaporeon.",
      price = 800,
      power = 1,
    ),
    InventoryItem(
      itemId = "thunder_stone",
      name = "Thunder Stone",
      category = ItemCategory.STONE,
      quantity = 1,
      description = "A crackling stone that evolves Pikachu or Eevee.",
      price = 800,
      power = 1,
    ),
    InventoryItem(
      itemId = "linking_cord",
      name = "Linking Cord",
      category = ItemCategory.STONE,
      quantity = 1,
      description = "Mysterious cord that induces trade-only evolutions like Kadabra or Haunter.",
      price = 900,
      power = 1,
    ),
  )

internal val seedInitialAchievements: List<Achievement> =
  listOf(
    Achievement("first_partner", "First Companion", "Choose your starter Pokémon and begin your journey."),
    Achievement("first_win", "First Victory", "Win your very first Pokémon battle."),
    Achievement("first_catch", "Wild Catcher", "Capture a wild Pokémon using a Poké Ball."),
    Achievement("collector_5", "Growing Squad", "Catch 5 Pokémon across PokéRealm."),
    Achievement("first_evolve", "Metamorphosis", "Evolve a Pokémon into its next stage."),
    Achievement("badge_1", "Meadow Champion", "Defeat Ace Trainer Leo in Verdant Meadow."),
    Achievement("badge_4", "Realm Master", "Earn all 4 Regional Badges across PokéRealm."),
  )

private fun parseClassicMap(rows: List<String>): List<List<TileType>> =
  rows.map { row ->
    row.map { ch ->
      when (ch) {
        'T' -> TileType.TREE
        'G' -> TileType.GRASS
        'W' -> TileType.WATER
        'S' -> TileType.SHRINE
        'M' -> TileType.MART
        'H' -> TileType.HOUSE
        'R' -> TileType.NPC_RIVAL
        '>' -> TileType.PORTAL_NEXT
        '<' -> TileType.PORTAL_PREV
        '?' -> TileType.SIGN
        else -> TileType.PATH
      }
    }
  }

internal val seedClassicZones: List<WorldZone> =
  listOf(
    WorldZone(
      id = "verdant_meadow",
      name = "Verdant Meadow",
      subtitle = "Sunlit starter plains • Lv 2–6",
      minLevel = 2,
      maxLevel = 6,
      wildPoolIds = listOf(16, 19, 10, 25, 1),
      preferredTypes = listOf("normal", "bug", "grass", "flying"),
      maxBaseStatTotal = 420,
      bossSpeciesId = 17,
      bossLevel = 8,
      bossTrainerName = "Ace Trainer Leo",
      nextZoneId = "sapphire_coast",
      prevZoneId = null,
      grid =
        parseClassicMap(
          listOf(
            "TTTTTTTTTT",
            "TGGGG.S.MT",
            "TGGGG....T",
            "TGG..?...T",
            "T...GGGGGT",
            "T...GGGGGT",
            "T..R..GGGT",
            "T........>",
            "TWWW..H.TT",
            "TTTTTTTTTT",
          )
        ),
    ),
    WorldZone(
      id = "sapphire_coast",
      name = "Sapphire Coast",
      subtitle = "Breezy ocean boardwalk • Lv 6–11",
      minLevel = 6,
      maxLevel = 11,
      wildPoolIds = listOf(7, 54, 60, 129, 134),
      preferredTypes = listOf("water", "electric", "ice"),
      maxBaseStatTotal = 490,
      bossSpeciesId = 8,
      bossLevel = 13,
      bossTrainerName = "Mariner Maya",
      nextZoneId = "mystic_ruins",
      prevZoneId = "verdant_meadow",
      grid =
        parseClassicMap(
          listOf(
            "TTTTTTTTTT",
            "TWWW.S.M.T",
            "TWWGGGG..T",
            "T..GGGG?.T",
            "<........T",
            "T..GGGG..T",
            "TWWGGGG.RT",
            "TWWW.....>",
            "TWWWW.H.TT",
            "TTTTTTTTTT",
          )
        ),
    ),
    WorldZone(
      id = "mystic_ruins",
      name = "Mystic Ruins",
      subtitle = "Ancient stone sanctuary • Lv 10–16",
      minLevel = 10,
      maxLevel = 16,
      wildPoolIds = listOf(63, 92, 39, 133, 93),
      preferredTypes = listOf("psychic", "ghost", "fairy", "dark"),
      maxBaseStatTotal = 540,
      bossSpeciesId = 93,
      bossLevel = 18,
      bossTrainerName = "Oracle Selene",
      nextZoneId = "ember_ridge",
      prevZoneId = "sapphire_coast",
      grid =
        parseClassicMap(
          listOf(
            "TTTTTTTTTT",
            "TGGGGS..MT",
            "TGGGG....T",
            "T..?...GGT",
            "<....GGGGT",
            "T..GGGGGGT",
            "T...R..GGT",
            "T........>",
            "TTHTTTTTTT",
            "TTTTTTTTTT",
          )
        ),
    ),
    WorldZone(
      id = "ember_ridge",
      name = "Ember Ridge",
      subtitle = "Volcanic summit trail • Lv 15–22",
      minLevel = 15,
      maxLevel = 22,
      wildPoolIds = listOf(4, 58, 74, 5, 143),
      preferredTypes = listOf("fire", "rock", "ground", "dragon", "steel"),
      maxBaseStatTotal = 620,
      bossSpeciesId = 6,
      bossLevel = 24,
      bossTrainerName = "Champion Kai",
      nextZoneId = null,
      prevZoneId = "mystic_ruins",
      grid =
        parseClassicMap(
          listOf(
            "TTTTTTTTTT",
            "TGGGGS..MT",
            "TGGGG....T",
            "TGGGG.?..T",
            "<...GGGGGT",
            "T...GGGGGT",
            "T...R.GGGT",
            "T........T",
            "TTTTTTTTTT",
            "TTTTTTTTTT",
          )
        ),
    ),
  )
