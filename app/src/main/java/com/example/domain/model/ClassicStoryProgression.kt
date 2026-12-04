package com.example.domain.model

/**
 * Metadata describing a sequential Classic Story region, its Gym/Rival Boss,
 * badge reward, and prerequisite progression rule.
 */
data class ClassicRegionMetadata(
  val regionId: String,
  val orderIndex: Int,
  val badgeId: String,
  val badgeName: String,
  val requiredPreviousRegionId: String?,
  val completionBonusCoins: Int,
)

/**
 * Centralized UI- and ViewModel-ready progression state for a single Classic Story region.
 */
data class RegionProgressState(
  val zone: WorldZone,
  val isUnlocked: Boolean,
  val isCompleted: Boolean,
  val bossDefeated: Boolean,
  val badgeEarned: Boolean,
  val badgeId: String,
  val badgeName: String,
  val requiredPreviousRegionId: String?,
  val requiredPreviousRegionName: String?,
  val unlockRequirementLabel: String?,
)

sealed interface RegionEntryDecision {
  data class Allowed(val zone: WorldZone) : RegionEntryDecision

  data class Locked(
    val zone: WorldZone,
    val requiredPreviousRegionId: String,
    val requiredPreviousRegionName: String,
    val message: String,
  ) : RegionEntryDecision
}

sealed interface BossChallengeDecision {
  data class Allowed(val zone: WorldZone, val badgeName: String) : BossChallengeDecision

  data class LockedRegion(val zone: WorldZone, val message: String) : BossChallengeDecision

  data class AlreadyDefeated(
    val zone: WorldZone,
    val badgeName: String,
    val message: String,
  ) : BossChallengeDecision
}

data class BossVictoryOutcome(
  val updatedProfile: TrainerProfile,
  val newlyCompletedRegionId: String?,
  val newlyAwardedBadgeId: String?,
  val newlyAwardedBadgeName: String?,
  val newlyUnlockedRegionId: String?,
  val bonusCoinsAwarded: Int,
  val unlockedAchievements: List<Achievement>,
  val wasFirstTimeClear: Boolean,
)

object ClassicStoryCatalog {
  const val STARTER_REGION_ID = "verdant_meadow"

  val orderedRegions: List<ClassicRegionMetadata> =
    listOf(
      ClassicRegionMetadata(
        regionId = "verdant_meadow",
        orderIndex = 0,
        badgeId = "badge_verdant_meadow",
        badgeName = "Meadow Badge",
        requiredPreviousRegionId = null,
        completionBonusCoins = 150,
      ),
      ClassicRegionMetadata(
        regionId = "sapphire_coast",
        orderIndex = 1,
        badgeId = "badge_sapphire_coast",
        badgeName = "Cascade Badge",
        requiredPreviousRegionId = "verdant_meadow",
        completionBonusCoins = 220,
      ),
      ClassicRegionMetadata(
        regionId = "mystic_ruins",
        orderIndex = 2,
        badgeId = "badge_mystic_ruins",
        badgeName = "Oracle Badge",
        requiredPreviousRegionId = "sapphire_coast",
        completionBonusCoins = 300,
      ),
      ClassicRegionMetadata(
        regionId = "ember_ridge",
        orderIndex = 3,
        badgeId = "badge_ember_ridge",
        badgeName = "Ember Badge",
        requiredPreviousRegionId = "mystic_ruins",
        completionBonusCoins = 450,
      ),
    )

  private val byRegionId: Map<String, ClassicRegionMetadata> =
    orderedRegions.associateBy { it.regionId }

  fun metadataFor(regionId: String): ClassicRegionMetadata? = byRegionId[regionId]

  fun nextRegionAfter(regionId: String): ClassicRegionMetadata? {
    val idx = orderedRegions.indexOfFirst { it.regionId == regionId }
    if (idx < 0 || idx + 1 >= orderedRegions.size) return null
    return orderedRegions[idx + 1]
  }
}

/**
 * Pure domain engine governing Classic Story Mode sequential region unlocking,
 * boss battle gating, idempotent badge awarding, and legacy save reconciliation.
 */
object StoryProgressionEngine {

  fun initialUnlockedRegionIds(): Set<String> = setOf(ClassicStoryCatalog.STARTER_REGION_ID)

  /**
   * Normalizes progression sets against sequential story rules and reconciles
   * legacy/cloud saves where only [TrainerProfile.badges] count was recorded.
   */
  fun reconcile(profile: TrainerProfile): TrainerProfile {
    val ordered = ClassicStoryCatalog.orderedRegions
    val clearedIndices = mutableSetOf<Int>()

    ordered.forEachIndexed { idx, meta ->
      if (meta.regionId in profile.completedRegionIds ||
        meta.regionId in profile.defeatedBossIds ||
        meta.badgeId in profile.earnedBadgeIds
      ) {
        clearedIndices.add(idx)
      }
    }

    // Reconcile legacy/cloud saves that carry integer badge count without explicit IDs
    val legacyBadgeCount = profile.badges.coerceIn(0, ordered.size)
    if (clearedIndices.size < legacyBadgeCount) {
      for (idx in ordered.indices) {
        if (clearedIndices.size >= legacyBadgeCount) break
        clearedIndices.add(idx)
      }
    }

    // Enforce sequential integrity: a later region cannot remain unlocked without its prerequisite
    val finalCompleted = mutableSetOf<String>()
    val finalDefeatedBosses = mutableSetOf<String>()
    val finalEarnedBadges = mutableSetOf<String>()
    val finalUnlocked = mutableSetOf(ClassicStoryCatalog.STARTER_REGION_ID)

    ordered.forEachIndexed { idx, meta ->
      val prevCleared =
        meta.requiredPreviousRegionId == null || meta.requiredPreviousRegionId in finalCompleted
      if (prevCleared) {
        finalUnlocked.add(meta.regionId)
        if (idx in clearedIndices) {
          finalCompleted.add(meta.regionId)
          finalDefeatedBosses.add(meta.regionId)
          finalEarnedBadges.add(meta.badgeId)
          ClassicStoryCatalog.nextRegionAfter(meta.regionId)?.let { nextMeta ->
            finalUnlocked.add(nextMeta.regionId)
          }
        }
      }
    }

    return profile.copy(
      badges = finalEarnedBadges.size,
      unlockedRegionIds = finalUnlocked,
      completedRegionIds = finalCompleted,
      defeatedBossIds = finalDefeatedBosses,
      earnedBadgeIds = finalEarnedBadges,
    )
  }

  fun buildRegionProgressStates(
    profile: TrainerProfile,
    zones: List<WorldZone>,
  ): List<RegionProgressState> {
    val reconciled = reconcile(profile)
    val zonesById = zones.associateBy { it.id }

    return ClassicStoryCatalog.orderedRegions.mapNotNull { meta ->
      val zone = zonesById[meta.regionId] ?: return@mapNotNull null
      val prevZone = meta.requiredPreviousRegionId?.let { zonesById[it] }
      val isUnlocked = meta.regionId in reconciled.unlockedRegionIds
      val isCompleted = meta.regionId in reconciled.completedRegionIds
      val bossDefeated = meta.regionId in reconciled.defeatedBossIds
      val badgeEarned = meta.badgeId in reconciled.earnedBadgeIds

      val unlockRequirement =
        if (!isUnlocked && prevZone != null) {
          "Defeat ${prevZone.bossTrainerName} in ${prevZone.name}"
        } else {
          null
        }

      RegionProgressState(
        zone = zone,
        isUnlocked = isUnlocked,
        isCompleted = isCompleted,
        bossDefeated = bossDefeated,
        badgeEarned = badgeEarned,
        badgeId = meta.badgeId,
        badgeName = meta.badgeName,
        requiredPreviousRegionId = meta.requiredPreviousRegionId,
        requiredPreviousRegionName = prevZone?.name,
        unlockRequirementLabel = unlockRequirement,
      )
    }
  }

  fun evaluateZoneEntry(
    profile: TrainerProfile,
    targetZoneId: String,
    zones: List<WorldZone>,
  ): RegionEntryDecision {
    val reconciled = reconcile(profile)
    val zonesById = zones.associateBy { it.id }
    val targetZone =
      zonesById[targetZoneId] ?: zones.firstOrNull { it.id == ClassicStoryCatalog.STARTER_REGION_ID }
        ?: error("No Classic Story zones configured")

    val meta = ClassicStoryCatalog.metadataFor(targetZone.id)
    if (meta == null || targetZone.id in reconciled.unlockedRegionIds) {
      return RegionEntryDecision.Allowed(targetZone)
    }

    val prevId = meta.requiredPreviousRegionId ?: ClassicStoryCatalog.STARTER_REGION_ID
    val prevZone = zonesById[prevId]
    val prevName = prevZone?.name ?: "the previous region"
    val bossHint = prevZone?.bossTrainerName?.let { " by defeating $it" }.orEmpty()
    return RegionEntryDecision.Locked(
      zone = targetZone,
      requiredPreviousRegionId = prevId,
      requiredPreviousRegionName = prevName,
      message = "${targetZone.name} is locked! Complete $prevName$bossHint to unlock it.",
    )
  }

  fun evaluateBossChallenge(
    profile: TrainerProfile,
    zone: WorldZone,
    zones: List<WorldZone>,
  ): BossChallengeDecision {
    val reconciled = reconcile(profile)
    val entryDecision = evaluateZoneEntry(reconciled, zone.id, zones)
    if (entryDecision is RegionEntryDecision.Locked) {
      return BossChallengeDecision.LockedRegion(zone, entryDecision.message)
    }

    val meta = ClassicStoryCatalog.metadataFor(zone.id)
    val badgeName = meta?.badgeName ?: "${zone.name} Badge"
    val alreadyDefeated =
      zone.id in reconciled.defeatedBossIds ||
        zone.id in reconciled.completedRegionIds ||
        (meta != null && meta.badgeId in reconciled.earnedBadgeIds)

    return if (alreadyDefeated) {
      BossChallengeDecision.AlreadyDefeated(
        zone = zone,
        badgeName = badgeName,
        message = "You already defeated ${zone.bossTrainerName} and earned the $badgeName!",
      )
    } else {
      BossChallengeDecision.Allowed(zone = zone, badgeName = badgeName)
    }
  }

  fun isRegionBossDefeated(profile: TrainerProfile, regionId: String): Boolean {
    val reconciled = reconcile(profile)
    return regionId in reconciled.defeatedBossIds
  }

  fun isZoneUnlocked(profile: TrainerProfile, regionId: String): Boolean {
    val reconciled = reconcile(profile)
    return regionId in reconciled.unlockedRegionIds
  }

  fun resolveSafeCurrentZoneId(profile: TrainerProfile, zones: List<WorldZone>): String {
    val reconciled = reconcile(profile)
    if (reconciled.currentZoneId in reconciled.unlockedRegionIds &&
      zones.any { it.id == reconciled.currentZoneId }
    ) {
      return reconciled.currentZoneId
    }
    return ClassicStoryCatalog.STARTER_REGION_ID
  }

  /**
   * Applies boss victory rewards atomically and idempotently.
   *
   * If the region's boss was already defeated or the region is still locked,
   * no duplicate badges, bonus coins, or progression unlocks are awarded.
   */
  fun applyBossVictory(
    profile: TrainerProfile,
    zoneId: String,
    baseCoinsEarned: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): BossVictoryOutcome {
    val reconciled = reconcile(profile)
    val meta = ClassicStoryCatalog.metadataFor(zoneId)
    val canClear =
      meta != null &&
        zoneId in reconciled.unlockedRegionIds &&
        zoneId !in reconciled.defeatedBossIds &&
        meta.badgeId !in reconciled.earnedBadgeIds

    if (!canClear || meta == null) {
      return BossVictoryOutcome(
        updatedProfile = reconciled,
        newlyCompletedRegionId = null,
        newlyAwardedBadgeId = null,
        newlyAwardedBadgeName = null,
        newlyUnlockedRegionId = null,
        bonusCoinsAwarded = 0,
        unlockedAchievements = emptyList(),
        wasFirstTimeClear = false,
      )
    }

    val nextMeta = ClassicStoryCatalog.nextRegionAfter(zoneId)
    val nextUnlocked =
      if (nextMeta != null) reconciled.unlockedRegionIds + nextMeta.regionId
      else reconciled.unlockedRegionIds
    val nextCompleted = reconciled.completedRegionIds + zoneId
    val nextDefeated = reconciled.defeatedBossIds + zoneId
    val nextEarnedBadges = reconciled.earnedBadgeIds + meta.badgeId
    val totalBadges = nextEarnedBadges.size.coerceIn(0, ClassicStoryCatalog.orderedRegions.size)

    val unlockedAchievements = mutableListOf<Achievement>()
    var achievements = reconciled.achievements
    unlockAchievementInList(achievements, "first_win", nowMillis)?.let {
      unlockedAchievements.add(it.first)
      achievements = it.second
    }
    if (totalBadges >= 1) {
      unlockAchievementInList(achievements, "badge_1", nowMillis)?.let {
        unlockedAchievements.add(it.first)
        achievements = it.second
      }
    }
    if (totalBadges >= ClassicStoryCatalog.orderedRegions.size) {
      unlockAchievementInList(achievements, "badge_4", nowMillis)?.let {
        unlockedAchievements.add(it.first)
        achievements = it.second
      }
    }

    val totalCoinsAwarded = baseCoinsEarned.coerceAtLeast(0) + meta.completionBonusCoins
    val updatedProfile =
      reconciled.copy(
        coins = reconciled.coins + totalCoinsAwarded,
        badges = totalBadges,
        battlesWon = reconciled.battlesWon + 1,
        unlockedRegionIds = nextUnlocked,
        completedRegionIds = nextCompleted,
        defeatedBossIds = nextDefeated,
        earnedBadgeIds = nextEarnedBadges,
        achievements = achievements,
        lastSavedAt = nowMillis,
      )

    return BossVictoryOutcome(
      updatedProfile = updatedProfile,
      newlyCompletedRegionId = zoneId,
      newlyAwardedBadgeId = meta.badgeId,
      newlyAwardedBadgeName = meta.badgeName,
      newlyUnlockedRegionId =
        nextMeta?.regionId?.takeIf { it !in reconciled.unlockedRegionIds },
      bonusCoinsAwarded = meta.completionBonusCoins,
      unlockedAchievements = unlockedAchievements,
      wasFirstTimeClear = true,
    )
  }

  private fun unlockAchievementInList(
    list: List<Achievement>,
    id: String,
    nowMillis: Long,
  ): Pair<Achievement, List<Achievement>>? {
    val target = list.firstOrNull { it.id == id } ?: return null
    if (target.unlocked) return null
    val unlockedItem = target.copy(unlocked = true, unlockedAt = nowMillis)
    val updated = list.map { if (it.id == id) unlockedItem else it }
    return unlockedItem to updated
  }
}
