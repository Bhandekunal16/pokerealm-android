package com.example.data.local

import com.example.domain.model.Achievement
import com.example.domain.model.InventoryItem
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.WorldZone

object SeedCatalog {
  fun artworkUrlFor(id: Int): String = seedArtworkUrlFor(id)

  fun spriteUrlFor(id: Int): String = seedSpriteUrlFor(id)

  val initialSpecies: List<PokemonSpecies> =
    seedSpeciesBatchOne + seedSpeciesBatchTwo + seedSpeciesBatchThree

  val initialInventory: List<InventoryItem> = seedInitialInventory

  val initialAchievements: List<Achievement> = seedInitialAchievements

  val zones: List<WorldZone> = seedClassicZones

  fun zoneById(id: String): WorldZone = zones.firstOrNull { it.id == id } ?: zones.first()
}
