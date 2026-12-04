package com.example.domain.battle

import kotlin.random.Random

/**
 * Deterministic-capable random source used by all battle domain engines.
 * Allows unit tests to inject [SeededBattleRandom] for 100% reproducible outcomes.
 */
interface BattleRandom {
  fun nextFloat(): Float

  fun nextInt(until: Int): Int

  fun nextInt(from: Int, until: Int): Int

  fun nextBoolean(): Boolean
}

object DefaultBattleRandom : BattleRandom {
  override fun nextFloat(): Float = Random.nextFloat()

  override fun nextInt(until: Int): Int = Random.nextInt(until)

  override fun nextInt(from: Int, until: Int): Int = Random.nextInt(from, until)

  override fun nextBoolean(): Boolean = Random.nextBoolean()
}

class SeededBattleRandom(seed: Long) : BattleRandom {
  private val rng = Random(seed)

  override fun nextFloat(): Float = rng.nextFloat()

  override fun nextInt(until: Int): Int = rng.nextInt(until)

  override fun nextInt(from: Int, until: Int): Int = rng.nextInt(from, until)

  override fun nextBoolean(): Boolean = rng.nextBoolean()
}
