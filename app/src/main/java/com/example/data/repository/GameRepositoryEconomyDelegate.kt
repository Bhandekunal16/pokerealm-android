package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.InventoryItemEntity
import com.example.data.local.OwnedPokemonEntity
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.SeedCatalog
import com.example.data.local.TrainerProfileEntity
import com.example.domain.model.Achievement
import com.example.domain.model.InventoryItem
import com.example.domain.model.ItemCategory
import com.example.domain.progression.EvolutionEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class GameRepositoryEconomyDelegate(
  private val db: PokeRealmDatabase,
  private val itemEconomyMutex: Mutex,
  private val onLocalProgressChanged: suspend () -> Unit,
) {
  private val inventoryDao = db.inventoryDao()
  private val ownedDao = db.ownedPokemonDao()
  private val trainerDao = db.trainerDao()

  suspend fun consumeItem(itemId: String, amount: Int = 1): Boolean =
    withContext(Dispatchers.IO) {
      if (amount <= 0) return@withContext false
      itemEconomyMutex.withLock {
        val consumed =
          db.withTransaction {
            val item = inventoryDao.getItem(itemId)?.toDomain() ?: return@withTransaction false
            if (item.quantity < amount) return@withTransaction false
            inventoryDao.upsert(InventoryItemEntity.fromDomain(item.copy(quantity = item.quantity - amount)))
            true
          }
        if (consumed) {
          onLocalProgressChanged()
        }
        consumed
      }
    }

  suspend fun healPokemonWithPotion(itemId: String, pokemonUid: Long): PotionHealResult =
    withContext(Dispatchers.IO) {
      itemEconomyMutex.withLock {
        val result =
          db.withTransaction {
            val item = inventoryDao.getItem(itemId)?.toDomain() ?: return@withTransaction PotionHealResult.Unavailable
            if (item.category != ItemCategory.POTION || item.quantity <= 0) {
              return@withTransaction PotionHealResult.Unavailable
            }
            val mon = ownedDao.getByUid(pokemonUid)?.toDomain() ?: return@withTransaction PotionHealResult.Unavailable
            if (mon.currentHp >= mon.maxHp) {
              return@withTransaction PotionHealResult.AlreadyFull(mon.displayName)
            }
            inventoryDao.upsert(InventoryItemEntity.fromDomain(item.copy(quantity = item.quantity - 1)))
            val healed =
              mon.copy(
                currentHp = (mon.currentHp.toLong() + item.power.toLong()).coerceAtMost(mon.maxHp.toLong()).toInt(),
                friendship = (mon.friendship + 4).coerceIn(0, EvolutionEngine.MAX_FRIENDSHIP),
              )
            ownedDao.insert(OwnedPokemonEntity.fromDomain(healed))
            PotionHealResult.Healed(healed.displayName, healed.currentHp, healed.maxHp)
          }
        if (result is PotionHealResult.Healed) {
          onLocalProgressChanged()
        }
        result
      }
    }

  suspend fun buyItem(itemId: String, quantity: Int = 1): Boolean =
    withContext(Dispatchers.IO) {
      itemEconomyMutex.withLock {
        val count = quantity.coerceIn(1, 999)
        val purchased =
          db.withTransaction {
            val item = inventoryDao.getItem(itemId)?.toDomain() ?: return@withTransaction false
            if (item.price < 0) return@withTransaction false
            val trainer = trainerDao.getTrainerOnce()?.toDomain() ?: return@withTransaction false
            val totalCostLong = item.price.toLong() * count.toLong()
            if (totalCostLong > trainer.coins.toLong()) return@withTransaction false
            val newQty = (item.quantity.toLong() + count.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            trainerDao.upsertTrainer(
              TrainerProfileEntity.fromDomain(
                trainer.copy(
                  coins = (trainer.coins.toLong() - totalCostLong).toInt(),
                  lastSavedAt = System.currentTimeMillis(),
                )
              )
            )
            inventoryDao.upsert(InventoryItemEntity.fromDomain(item.copy(quantity = newQty)))
            true
          }
        if (purchased) {
          onLocalProgressChanged()
        }
        purchased
      }
    }

  fun resolveItemDisplayMetadata(itemId: String): Pair<String, ItemCategory>? =
    SeedCatalog.initialInventory.firstOrNull { it.itemId == itemId }?.let { it.name to it.category }

  suspend fun grantAdventureReward(
    coins: Int,
    itemId: String?,
    itemQty: Int,
  ) =
    withContext(Dispatchers.IO) {
      val grantCoins = coins.coerceAtLeast(0)
      val grantItem = !itemId.isNullOrBlank() && itemQty > 0
      if (grantCoins == 0 && !grantItem) return@withContext
      itemEconomyMutex.withLock {
        db.withTransaction {
          if (grantCoins > 0) {
            val trainer = trainerDao.getTrainerOnce()?.toDomain()
            if (trainer != null) {
              val cappedCoins = (trainer.coins.toLong() + grantCoins.toLong()).coerceAtMost(100_000_000L).toInt()
              trainerDao.upsertTrainer(
                TrainerProfileEntity.fromDomain(
                  trainer.copy(
                    coins = cappedCoins,
                    lastSavedAt = System.currentTimeMillis(),
                  )
                )
              )
            }
          }
          if (grantItem && itemId != null) {
            val existing = inventoryDao.getItem(itemId)?.toDomain()
            if (existing != null) {
              val cappedQty = (existing.quantity.toLong() + itemQty.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
              inventoryDao.upsert(
                InventoryItemEntity.fromDomain(
                  existing.copy(quantity = cappedQty)
                )
              )
            } else {
              val template =
                SeedCatalog.initialInventory.firstOrNull { it.itemId == itemId }
                  ?: defaultAdventureItemTemplate(itemId)
              inventoryDao.upsert(
                InventoryItemEntity.fromDomain(template.copy(quantity = itemQty))
              )
            }
          }
        }
        onLocalProgressChanged()
      }
    }

  suspend fun unlockAdventureAchievement(
    id: String,
    title: String,
    description: String,
  ): Achievement? =
    withContext(Dispatchers.IO) {
      val trainer = trainerDao.getTrainerOnce()?.toDomain() ?: return@withContext null
      val existing = trainer.achievements.firstOrNull { it.id == id }
      if (existing != null) {
        if (existing.unlocked) return@withContext null
        val unlockedItem = existing.copy(unlocked = true, unlockedAt = System.currentTimeMillis())
        val updatedList = trainer.achievements.map { if (it.id == id) unlockedItem else it }
        trainerDao.upsertTrainer(
          TrainerProfileEntity.fromDomain(
            trainer.copy(
              achievements = updatedList,
              lastSavedAt = System.currentTimeMillis(),
            )
          )
        )
        onLocalProgressChanged()
        unlockedItem
      } else {
        val unlockedItem =
          Achievement(
            id = id,
            title = title,
            description = description,
            unlocked = true,
            unlockedAt = System.currentTimeMillis(),
          )
        trainerDao.upsertTrainer(
          TrainerProfileEntity.fromDomain(
            trainer.copy(
              achievements = trainer.achievements + unlockedItem,
              lastSavedAt = System.currentTimeMillis(),
            )
          )
        )
        onLocalProgressChanged()
        unlockedItem
      }
    }

  private fun defaultAdventureItemTemplate(itemId: String): InventoryItem =
    when (itemId) {
      "hyper_potion" ->
        InventoryItem(
          itemId = "hyper_potion",
          name = "Hyper Potion",
          category = ItemCategory.POTION,
          quantity = 0,
          description = "Restores 150 HP to one Pokémon in battle or party.",
          price = 550,
          power = 150,
        )
      "fire_stone",
      "water_stone",
      "thunder_stone",
      "linking_cord" ->
        InventoryItem(
          itemId = itemId,
          name = itemId.replace("_", " ").split(" ").joinToString(" ") { p -> p.replaceFirstChar { it.uppercase() } },
          category = ItemCategory.STONE,
          quantity = 0,
          description = "Evolution item found on expeditions.",
          price = 800,
          power = 1,
        )
      else ->
        InventoryItem(
          itemId = itemId,
          name = itemId.replace("_", " ").split(" ").joinToString(" ") { p -> p.replaceFirstChar { it.uppercase() } },
          category = ItemCategory.POTION,
          quantity = 0,
          description = "Adventure expedition supply item.",
          price = 250,
          power = 60,
        )
    }
}
