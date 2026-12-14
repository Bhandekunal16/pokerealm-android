package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.battle.StatusCondition
import com.example.domain.model.ClassicStoryCatalog
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
import com.example.domain.model.MoveJsonCodec
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokedexCatalogRow
import com.example.domain.model.PokemonAbilityInfo
import com.example.domain.model.PokemonMove
import com.example.domain.model.PokemonSpecies
import com.example.domain.model.StoryProgressionEngine
import com.example.domain.model.TrainerProfile

@Entity(
  tableName = "pokemon_species",
  indices = [
    Index(value = ["name"]),
    Index(value = ["primaryType"]),
    Index(value = ["secondaryType"]),
  ],
)
data class PokemonSpeciesEntity(
  @PrimaryKey val id: Int,
  val name: String,
  val primaryType: String?,
  val secondaryType: String?,
  val baseHp: Int?,
  val baseAttack: Int?,
  val baseDefense: Int?,
  val baseSpecialAttack: Int?,
  val baseSpecialDefense: Int?,
  val baseSpeed: Int?,
  val height: Int?,
  val weight: Int?,
  val spriteUrl: String?,
  val artworkUrl: String?,
  val baseExp: Int?,
  val catchRate: Int?,
  val evolvesToId: Int?,
  val evolvesToName: String?,
  val evolveLevel: Int?,
  val abilityName: String?,
  val abilityDescription: String,
  val abilitiesJson: String,
  val description: String?,
  val movesJson: String,
  val isCatalogSynced: Boolean,
  val isDetailSynced: Boolean,
  val catalogOrder: Int,
  val lastUpdated: Long = System.currentTimeMillis(),
  val evolutionsJson: String = "[]",
) {
  fun toDomain(): PokemonSpecies {
    val decodedAbilities =
      MoveJsonCodec.decodeAbilities(abilitiesJson).ifEmpty {
        abilityName?.takeIf { it.isNotBlank() }?.let {
          listOf(PokemonAbilityInfo(name = it, description = abilityDescription))
        }.orEmpty()
      }
    return PokemonSpecies(
      id = id,
      name = name,
      primaryType = primaryType,
      secondaryType = secondaryType,
      baseHp = baseHp,
      baseAttack = baseAttack,
      baseDefense = baseDefense,
      baseSpecialAttack = baseSpecialAttack,
      baseSpecialDefense = baseSpecialDefense,
      baseSpeed = baseSpeed,
      height = height,
      weight = weight,
      spriteUrl = spriteUrl,
      artworkUrl = artworkUrl,
      baseExp = baseExp,
      catchRate = catchRate,
      evolvesToId = evolvesToId,
      evolvesToName = evolvesToName,
      evolveLevel = evolveLevel,
      abilities = decodedAbilities,
      abilityDescription = abilityDescription,
      description = description,
      learnableMoves = MoveJsonCodec.decodeMoves(movesJson),
      evolutions = MoveJsonCodec.decodeEvolutions(evolutionsJson),
      isCatalogSynced = isCatalogSynced,
      isDetailSynced = isDetailSynced,
      lastUpdated = lastUpdated,
    )
  }

  companion object {
    fun fromDomain(species: PokemonSpecies, catalogOrder: Int = species.id): PokemonSpeciesEntity =
      PokemonSpeciesEntity(
        id = species.id,
        name = species.name,
        primaryType = species.primaryType,
        secondaryType = species.secondaryType,
        baseHp = species.baseHp,
        baseAttack = species.baseAttack,
        baseDefense = species.baseDefense,
        baseSpecialAttack = species.baseSpecialAttack,
        baseSpecialDefense = species.baseSpecialDefense,
        baseSpeed = species.baseSpeed,
        height = species.height,
        weight = species.weight,
        spriteUrl = species.spriteUrl,
        artworkUrl = species.artworkUrl,
        baseExp = species.baseExp,
        catchRate = species.catchRate,
        evolvesToId = species.evolvesToId,
        evolvesToName = species.evolvesToName,
        evolveLevel = species.evolveLevel,
        abilityName = species.abilityName,
        abilityDescription = species.abilityDescription,
        abilitiesJson = MoveJsonCodec.encodeAbilities(species.abilities),
        description = species.description,
        movesJson = MoveJsonCodec.encodeMoves(species.learnableMoves),
        isCatalogSynced = species.isCatalogSynced,
        isDetailSynced = species.isDetailSynced,
        catalogOrder = catalogOrder,
        lastUpdated = if (species.lastUpdated > 0L) species.lastUpdated else System.currentTimeMillis(),
        evolutionsJson = MoveJsonCodec.encodeEvolutions(species.evolutions),
      )
  }
}

@Entity(tableName = "catalog_sync_meta")
data class CatalogSyncMetaEntity(
  @PrimaryKey val id: Int = 1,
  val totalApiCount: Int = 0,
  val syncedListCount: Int = 0,
  val typesSynced: Boolean = false,
  val typesSyncedCount: Int = 0,
  val detailedCount: Int = 0,
  val lastFullSyncAt: Long = 0L,
  val lastError: String? = null,
)

data class PokedexCatalogEntity(
  @Embedded val species: PokemonSpeciesEntity,
  val seen: Boolean?,
  val caught: Boolean?,
  val firstSeenAt: Long?,
  val caughtAt: Long?,
) {
  fun toDomain(): PokedexCatalogRow =
    PokedexCatalogRow(
      species = species.toDomain(),
      seen = seen == true,
      caught = caught == true,
      firstSeenAt = firstSeenAt,
      caughtAt = caughtAt,
    )
}

@Entity(tableName = "moves_cache")
data class MoveEntity(
  @PrimaryKey val name: String,
  val type: String,
  val power: Int,
  val accuracy: Int,
  val pp: Int,
  val category: String,
  val description: String,
  val lastUpdated: Long = System.currentTimeMillis(),
) {
  fun toDomain(): PokemonMove =
    PokemonMove(
      name = name,
      type = type,
      power = power,
      accuracy = accuracy,
      maxPp = pp,
      currentPp = pp,
      category = category,
      description = description,
    )
}

@Entity(tableName = "abilities_cache")
data class AbilityEntity(
  @PrimaryKey val name: String,
  val description: String,
  val lastUpdated: Long = System.currentTimeMillis(),
)

@Entity(tableName = "owned_pokemon")
data class OwnedPokemonEntity(
  @PrimaryKey(autoGenerate = true) val uid: Long = 0L,
  val speciesId: Int,
  val speciesName: String,
  val nickname: String?,
  val level: Int,
  val exp: Int,
  val currentHp: Int,
  val maxHp: Int,
  val attack: Int,
  val defense: Int,
  val speed: Int,
  val primaryType: String,
  val secondaryType: String?,
  val spriteUrl: String,
  val artworkUrl: String,
  val abilityName: String,
  val movesJson: String,
  val isInParty: Boolean,
  val partySlot: Int,
  val caughtBiome: String,
  val caughtAt: Long = System.currentTimeMillis(),
  val specialAttack: Int = attack,
  val specialDefense: Int = defense,
  val statusCondition: String = StatusCondition.NONE.name,
  val friendship: Int = 70,
  val pendingMovesJson: String = "[]",
) {
  fun toDomain(): OwnedPokemon =
    OwnedPokemon(
      uid = uid,
      speciesId = speciesId,
      speciesName = speciesName,
      nickname = nickname,
      level = level,
      exp = exp,
      currentHp = currentHp,
      maxHp = maxHp,
      attack = attack,
      defense = defense,
      speed = speed,
      primaryType = primaryType,
      secondaryType = secondaryType,
      spriteUrl = spriteUrl,
      artworkUrl = artworkUrl,
      abilityName = abilityName,
      moves = MoveJsonCodec.decodeMoves(movesJson),
      isInParty = isInParty,
      partySlot = partySlot,
      caughtBiome = caughtBiome,
      caughtAt = caughtAt,
      specialAttack = specialAttack,
      specialDefense = specialDefense,
      statusCondition = StatusCondition.fromNameOrNone(statusCondition),
      friendship = friendship.coerceIn(0, 255),
      pendingMoves = MoveJsonCodec.decodeMoves(pendingMovesJson),
    )

  companion object {
    fun fromDomain(pokemon: OwnedPokemon): OwnedPokemonEntity =
      OwnedPokemonEntity(
        uid = pokemon.uid,
        speciesId = pokemon.speciesId,
        speciesName = pokemon.speciesName,
        nickname = pokemon.nickname,
        level = pokemon.level,
        exp = pokemon.exp,
        currentHp = pokemon.currentHp,
        maxHp = pokemon.maxHp,
        attack = pokemon.attack,
        defense = pokemon.defense,
        speed = pokemon.speed,
        primaryType = pokemon.primaryType,
        secondaryType = pokemon.secondaryType,
        spriteUrl = pokemon.spriteUrl,
        artworkUrl = pokemon.artworkUrl,
        abilityName = pokemon.abilityName,
        movesJson = MoveJsonCodec.encodeMoves(pokemon.moves),
        isInParty = pokemon.isInParty,
        partySlot = pokemon.partySlot,
        caughtBiome = pokemon.caughtBiome,
        caughtAt = pokemon.caughtAt,
        specialAttack = pokemon.specialAttack,
        specialDefense = pokemon.specialDefense,
        statusCondition = pokemon.statusCondition.name,
        friendship = pokemon.friendship.coerceIn(0, 255),
        pendingMovesJson = MoveJsonCodec.encodeMoves(pokemon.pendingMoves),
      )
  }
}

@Entity(tableName = "inventory_items")
data class InventoryItemEntity(
  @PrimaryKey val itemId: String,
  val name: String,
  val category: String,
  val quantity: Int,
  val description: String,
  val price: Int,
  val power: Int,
) {
  fun toDomain(): InventoryItem =
    InventoryItem(
      itemId = itemId,
      name = name,
      category = runCatching { ItemCategory.valueOf(category) }.getOrDefault(ItemCategory.BALL),
      quantity = quantity,
      description = description,
      price = price,
      power = power,
    )

  companion object {
    fun fromDomain(item: InventoryItem): InventoryItemEntity =
      InventoryItemEntity(
        itemId = item.itemId,
        name = item.name,
        category = item.category.name,
        quantity = item.quantity,
        description = item.description,
        price = item.price,
        power = item.power,
      )
  }
}

@Entity(tableName = "trainer_profile")
data class TrainerProfileEntity(
  @PrimaryKey val id: Int = 1,
  val name: String,
  val coins: Int,
  val badges: Int,
  val stepsWalked: Int,
  val battlesWon: Int,
  val pokemonCaught: Int,
  val currentZoneId: String,
  val playerX: Int,
  val playerY: Int,
  val achievementsJson: String,
  val lastSavedAt: Long,
  val unlockedRegionIdsCsv: String = ClassicStoryCatalog.STARTER_REGION_ID,
  val completedRegionIdsCsv: String = "",
  val defeatedBossIdsCsv: String = "",
  val earnedBadgeIdsCsv: String = "",
  val starterChosen: Boolean = true,
) {
  fun toDomain(): TrainerProfile =
    StoryProgressionEngine.reconcile(
      TrainerProfile(
        name = name,
        coins = coins,
        badges = badges,
        stepsWalked = stepsWalked,
        battlesWon = battlesWon,
        pokemonCaught = pokemonCaught,
        currentZoneId = currentZoneId,
        playerX = playerX,
        playerY = playerY,
        achievements = MoveJsonCodec.decodeAchievements(achievementsJson),
        lastSavedAt = lastSavedAt,
        unlockedRegionIds = decodeCsvSet(unlockedRegionIdsCsv).ifEmpty {
          StoryProgressionEngine.initialUnlockedRegionIds()
        },
        completedRegionIds = decodeCsvSet(completedRegionIdsCsv),
        defeatedBossIds = decodeCsvSet(defeatedBossIdsCsv),
        earnedBadgeIds = decodeCsvSet(earnedBadgeIdsCsv),
        starterChosen = starterChosen,
      )
    )

  companion object {
    private fun encodeCsvSet(values: Set<String>): String =
      values.map { it.trim() }.filter { it.isNotEmpty() }.sorted().joinToString(",")

    private fun decodeCsvSet(csv: String): Set<String> =
      csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    fun fromDomain(profile: TrainerProfile): TrainerProfileEntity {
      val reconciled = StoryProgressionEngine.reconcile(profile)
      return TrainerProfileEntity(
        id = 1,
        name = reconciled.name,
        coins = reconciled.coins,
        badges = reconciled.badges,
        stepsWalked = reconciled.stepsWalked,
        battlesWon = reconciled.battlesWon,
        pokemonCaught = reconciled.pokemonCaught,
        currentZoneId = reconciled.currentZoneId,
        playerX = reconciled.playerX,
        playerY = reconciled.playerY,
        achievementsJson = MoveJsonCodec.encodeAchievements(reconciled.achievements),
        lastSavedAt = reconciled.lastSavedAt,
        unlockedRegionIdsCsv = encodeCsvSet(reconciled.unlockedRegionIds),
        completedRegionIdsCsv = encodeCsvSet(reconciled.completedRegionIds),
        defeatedBossIdsCsv = encodeCsvSet(reconciled.defeatedBossIds),
        earnedBadgeIdsCsv = encodeCsvSet(reconciled.earnedBadgeIds),
        starterChosen = reconciled.starterChosen,
      )
    }
  }
}

@Entity(tableName = "pokedex_entries")
data class PokedexEntryEntity(
  @PrimaryKey val speciesId: Int,
  val seen: Boolean,
  val caught: Boolean,
  val firstSeenAt: Long = System.currentTimeMillis(),
  val caughtAt: Long? = null,
) {
  fun toDomain(): com.example.domain.model.PokedexEntry =
    com.example.domain.model.PokedexEntry(
      speciesId = speciesId,
      seen = seen,
      caught = caught,
      firstSeenAt = firstSeenAt,
      caughtAt = caughtAt,
    )

  companion object {
    fun fromDomain(entry: com.example.domain.model.PokedexEntry): PokedexEntryEntity =
      PokedexEntryEntity(
        speciesId = entry.speciesId,
        seen = entry.seen,
        caught = entry.caught,
        firstSeenAt = entry.firstSeenAt,
        caughtAt = entry.caughtAt,
      )
  }
}
