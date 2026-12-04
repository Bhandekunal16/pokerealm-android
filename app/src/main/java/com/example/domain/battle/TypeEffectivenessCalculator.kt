package com.example.domain.battle

/**
 * Complete 18 x 18 canonical Pokemon type effectiveness calculator (324 combinations).
 *
 * Unknown, null, or blank type strings safely default to neutral (1.0f).
 * Immunities strictly return 0.0f (no chip damage).
 */
enum class PokemonType(val id: String) {
  NORMAL("normal"),
  FIRE("fire"),
  WATER("water"),
  ELECTRIC("electric"),
  GRASS("grass"),
  ICE("ice"),
  FIGHTING("fighting"),
  POISON("poison"),
  GROUND("ground"),
  FLYING("flying"),
  PSYCHIC("psychic"),
  BUG("bug"),
  ROCK("rock"),
  GHOST("ghost"),
  DRAGON("dragon"),
  DARK("dark"),
  STEEL("steel"),
  FAIRY("fairy");

  companion object {
    private val byId: Map<String, PokemonType> = entries.associateBy { it.id }

    fun fromStringOrNull(raw: String?): PokemonType? {
      if (raw.isNullOrBlank()) return null
      return byId[raw.trim().lowercase()]
    }
  }
}

object TypeEffectivenessCalculator {

  private val immunities: Map<PokemonType, Set<PokemonType>> =
    mapOf(
      PokemonType.NORMAL to setOf(PokemonType.GHOST),
      PokemonType.ELECTRIC to setOf(PokemonType.GROUND),
      PokemonType.FIGHTING to setOf(PokemonType.GHOST),
      PokemonType.POISON to setOf(PokemonType.STEEL),
      PokemonType.GROUND to setOf(PokemonType.FLYING),
      PokemonType.PSYCHIC to setOf(PokemonType.DARK),
      PokemonType.GHOST to setOf(PokemonType.NORMAL),
      PokemonType.DRAGON to setOf(PokemonType.FAIRY),
    )

  private val superEffective: Map<PokemonType, Set<PokemonType>> =
    mapOf(
      PokemonType.FIRE to setOf(PokemonType.GRASS, PokemonType.ICE, PokemonType.BUG, PokemonType.STEEL),
      PokemonType.WATER to setOf(PokemonType.FIRE, PokemonType.GROUND, PokemonType.ROCK),
      PokemonType.ELECTRIC to setOf(PokemonType.WATER, PokemonType.FLYING),
      PokemonType.GRASS to setOf(PokemonType.WATER, PokemonType.GROUND, PokemonType.ROCK),
      PokemonType.ICE to setOf(PokemonType.GRASS, PokemonType.GROUND, PokemonType.FLYING, PokemonType.DRAGON),
      PokemonType.FIGHTING to setOf(PokemonType.NORMAL, PokemonType.ICE, PokemonType.ROCK, PokemonType.DARK, PokemonType.STEEL),
      PokemonType.POISON to setOf(PokemonType.GRASS, PokemonType.FAIRY),
      PokemonType.GROUND to setOf(PokemonType.FIRE, PokemonType.ELECTRIC, PokemonType.POISON, PokemonType.ROCK, PokemonType.STEEL),
      PokemonType.FLYING to setOf(PokemonType.GRASS, PokemonType.FIGHTING, PokemonType.BUG),
      PokemonType.PSYCHIC to setOf(PokemonType.FIGHTING, PokemonType.POISON),
      PokemonType.BUG to setOf(PokemonType.GRASS, PokemonType.PSYCHIC, PokemonType.DARK),
      PokemonType.ROCK to setOf(PokemonType.FIRE, PokemonType.ICE, PokemonType.FLYING, PokemonType.BUG),
      PokemonType.GHOST to setOf(PokemonType.PSYCHIC, PokemonType.GHOST),
      PokemonType.DRAGON to setOf(PokemonType.DRAGON),
      PokemonType.DARK to setOf(PokemonType.PSYCHIC, PokemonType.GHOST),
      PokemonType.STEEL to setOf(PokemonType.ICE, PokemonType.ROCK, PokemonType.FAIRY),
      PokemonType.FAIRY to setOf(PokemonType.FIGHTING, PokemonType.DRAGON, PokemonType.DARK),
    )

  private val notVeryEffective: Map<PokemonType, Set<PokemonType>> =
    mapOf(
      PokemonType.NORMAL to setOf(PokemonType.ROCK, PokemonType.STEEL),
      PokemonType.FIRE to setOf(PokemonType.FIRE, PokemonType.WATER, PokemonType.ROCK, PokemonType.DRAGON),
      PokemonType.WATER to setOf(PokemonType.WATER, PokemonType.GRASS, PokemonType.DRAGON),
      PokemonType.ELECTRIC to setOf(PokemonType.ELECTRIC, PokemonType.GRASS, PokemonType.DRAGON),
      PokemonType.GRASS to setOf(
        PokemonType.FIRE, PokemonType.GRASS, PokemonType.POISON,
        PokemonType.FLYING, PokemonType.BUG, PokemonType.DRAGON, PokemonType.STEEL,
      ),
      PokemonType.ICE to setOf(PokemonType.FIRE, PokemonType.WATER, PokemonType.ICE, PokemonType.STEEL),
      PokemonType.FIGHTING to setOf(
        PokemonType.POISON, PokemonType.FLYING, PokemonType.PSYCHIC,
        PokemonType.BUG, PokemonType.FAIRY,
      ),
      PokemonType.POISON to setOf(PokemonType.POISON, PokemonType.GROUND, PokemonType.ROCK, PokemonType.GHOST),
      PokemonType.GROUND to setOf(PokemonType.GRASS, PokemonType.BUG),
      PokemonType.FLYING to setOf(PokemonType.ELECTRIC, PokemonType.ROCK, PokemonType.STEEL),
      PokemonType.PSYCHIC to setOf(PokemonType.PSYCHIC, PokemonType.STEEL),
      PokemonType.BUG to setOf(
        PokemonType.FIRE, PokemonType.FIGHTING, PokemonType.POISON,
        PokemonType.FLYING, PokemonType.GHOST, PokemonType.STEEL, PokemonType.FAIRY,
      ),
      PokemonType.ROCK to setOf(PokemonType.FIGHTING, PokemonType.GROUND, PokemonType.STEEL),
      PokemonType.GHOST to setOf(PokemonType.DARK),
      PokemonType.DRAGON to setOf(PokemonType.STEEL),
      PokemonType.DARK to setOf(PokemonType.FIGHTING, PokemonType.DARK, PokemonType.FAIRY),
      PokemonType.STEEL to setOf(PokemonType.FIRE, PokemonType.WATER, PokemonType.ELECTRIC, PokemonType.STEEL),
      PokemonType.FAIRY to setOf(PokemonType.FIRE, PokemonType.POISON, PokemonType.STEEL),
    )

  /**
   * 18x18 effectiveness matrix indexed by [attacking.ordinal][defending.ordinal].
   */
  private val matrix: Array<FloatArray> =
    Array(PokemonType.entries.size) { atkOrd ->
      val atk = PokemonType.entries[atkOrd]
      FloatArray(PokemonType.entries.size) { defOrd ->
        val def = PokemonType.entries[defOrd]
        when {
          immunities[atk]?.contains(def) == true -> 0.0f
          superEffective[atk]?.contains(def) == true -> 2.0f
          notVeryEffective[atk]?.contains(def) == true -> 0.5f
          else -> 1.0f
        }
      }
    }

  fun singleMultiplier(attackType: PokemonType, defenseType: PokemonType): Float =
    matrix[attackType.ordinal][defenseType.ordinal]

  fun singleMultiplier(attackType: String?, defenseType: String?): Float {
    val atk = PokemonType.fromStringOrNull(attackType) ?: return 1.0f
    val def = PokemonType.fromStringOrNull(defenseType) ?: return 1.0f
    return singleMultiplier(atk, def)
  }

  fun multiplier(
    attackType: String?,
    defensePrimaryType: String?,
    defenseSecondaryType: String? = null,
  ): Float {
    val atk = PokemonType.fromStringOrNull(attackType) ?: return 1.0f
    val def1 = PokemonType.fromStringOrNull(defensePrimaryType) ?: return 1.0f
    val m1 = singleMultiplier(atk, def1)
    if (m1 == 0.0f) return 0.0f

    val def2 = PokemonType.fromStringOrNull(defenseSecondaryType)
    if (def2 == null || def2 == def1) return m1
    val m2 = singleMultiplier(atk, def2)
    return m1 * m2
  }

  fun allValidCombinations(): List<Triple<PokemonType, PokemonType, Float>> =
    buildList(324) {
      for (atk in PokemonType.entries) {
        for (def in PokemonType.entries) {
          add(Triple(atk, def, singleMultiplier(atk, def)))
        }
      }
    }

  fun describeEffectiveness(multiplier: Float): String? =
    when {
      multiplier == 0.0f -> "It doesn't affect the target..."
      multiplier >= 1.75f -> "It's super effective!"
      multiplier <= 0.6f -> "It's not very effective..."
      else -> null
    }
}
