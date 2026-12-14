package com.example.domain.repository

import com.example.domain.model.Achievement
import com.example.domain.model.ItemCategory

interface AdventureRewardGateway {
  suspend fun grantAdventureReward(
    coins: Int = 0,
    itemId: String? = null,
    itemQty: Int = 1,
  )

  suspend fun unlockAdventureAchievement(
    id: String,
    title: String,
    description: String,
  ): Achievement?

  suspend fun healParty()

  fun resolveItemDisplayMetadata(itemId: String): Pair<String, ItemCategory>? = null
}
