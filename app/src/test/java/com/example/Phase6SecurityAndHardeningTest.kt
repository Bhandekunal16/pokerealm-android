package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PokeRealmDatabase
import com.example.data.remote.PokemonApiService
import com.example.data.repository.GameRepository
import com.example.data.repository.PokemonCatalogRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = PokeRealmApp::class)
class Phase6SecurityAndHardeningTest {

  private lateinit var context: Context
  private lateinit var db: PokeRealmDatabase
  private lateinit var repo: GameRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, PokeRealmDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    val api = PokemonApiService.create()
    val catalogRepo = PokemonCatalogRepository(db, api)
    repo = GameRepository(db, api, catalogRepo)
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `PokemonApiService normalizeBaseUrl rejects cleartext and unsafe schemes and preserves valid HTTPS URLs`() {
    val defaultUrl = "https://free-api-server.vercel.app/"
    assertEquals(defaultUrl, PokemonApiService.normalizeBaseUrl(""))
    assertEquals(defaultUrl, PokemonApiService.normalizeBaseUrl("   "))
    assertEquals(defaultUrl, PokemonApiService.normalizeBaseUrl("http://insecure.example.com/pokemon"))
    assertEquals(defaultUrl, PokemonApiService.normalizeBaseUrl("javascript:alert(1)"))
    assertEquals(defaultUrl, PokemonApiService.normalizeBaseUrl("file:///etc/passwd"))

    assertEquals(
      "https://api.pokerealm.example/",
      PokemonApiService.normalizeBaseUrl("https://api.pokerealm.example/pokemon/"),
    )
    assertEquals(
      "https://api.pokerealm.example/v2/",
      PokemonApiService.normalizeBaseUrl("https://api.pokerealm.example/v2"),
    )
  }

  @Test
  fun `GameRepository buyItem prevents integer overflow and protects coins under concurrent purchases`() =
    runBlocking {
      repo.startNewGame("GuardTester", starterSpeciesId = 4)
      val startTrainer = db.trainerDao().getTrainerOnce()!!.toDomain()
      val potion = db.inventoryDao().getItem("potion")!!.toDomain()
      val startQty = potion.quantity
      val potionPrice = potion.price
      assertTrue("Potion price should be positive", potionPrice > 0)

      // Huge quantity must never overflow Int multiplication to a negative cost
      val overflowAttempt = repo.buyItem("potion", Int.MAX_VALUE)
      assertFalse("Overflow purchase attempt must be rejected", overflowAttempt)

      // Set trainer coins to afford exactly 2 potions
      val exactCoins = potionPrice * 2
      db.trainerDao().upsertTrainer(
        com.example.data.local.TrainerProfileEntity.fromDomain(startTrainer.copy(coins = exactCoins))
      )

      // Launch 8 concurrent buyItem requests — only 2 may succeed and coins must never go negative
      val results =
        (1..8).map {
          async { repo.buyItem("potion", 1) }
        }.awaitAll()

      val successCount = results.count { it }
      assertEquals(2, successCount)

      val endTrainer = db.trainerDao().getTrainerOnce()!!.toDomain()
      val endPotion = db.inventoryDao().getItem("potion")!!.toDomain()
      assertEquals(0, endTrainer.coins)
      assertEquals(startQty + 2, endPotion.quantity)
    }

  @Test
  fun `GameRepository buyItem returns false for unknown item without mutating trainer coins`() =
    runBlocking {
      repo.startNewGame("UnknownItemTester", starterSpeciesId = 1)
      val before = db.trainerDao().getTrainerOnce()!!.toDomain().coins
      assertFalse(repo.buyItem("nonexistent_item_xyz", 1))
      val after = db.trainerDao().getTrainerOnce()!!.toDomain().coins
      assertEquals(before, after)
    }

  @Test
  fun `consumeItem rejects zero or negative amounts and stays atomic under concurrent consumption`() =
    runBlocking {
      repo.startNewGame("ConsumeTester", starterSpeciesId = 7)
      val potion = db.inventoryDao().getItem("potion")!!.toDomain()
      db.inventoryDao().upsert(
        com.example.data.local.InventoryItemEntity.fromDomain(potion.copy(quantity = 3))
      )

      // Zero or negative amounts must NEVER increase item quantity
      assertFalse(repo.consumeItem("potion", 0))
      assertFalse(repo.consumeItem("potion", -5))
      assertEquals(3, db.inventoryDao().getItem("potion")!!.quantity)

      // 8 concurrent attempts to consume 1 potion when only 3 exist -> exactly 3 succeed
      val results = (1..8).map { async { repo.consumeItem("potion", 1) } }.awaitAll()
      assertEquals(3, results.count { it })
      assertEquals(0, db.inventoryDao().getItem("potion")!!.quantity)
    }

  @Test
  fun `healPokemonWithPotion avoids stale overwrites and extra potion consumption under concurrent taps`() =
    runBlocking {
      repo.startNewGame("HealTester", starterSpeciesId = 4)
      val starter = db.ownedPokemonDao().getAllOwnedOnce().first().toDomain()
      // Damage starter by 10 HP (less than 1 Potion's power of 20)
      val damagedHp = (starter.maxHp - 10).coerceAtLeast(1)
      db.ownedPokemonDao().insert(
        com.example.data.local.OwnedPokemonEntity.fromDomain(starter.copy(currentHp = damagedHp))
      )
      val potion = db.inventoryDao().getItem("potion")!!.toDomain()
      db.inventoryDao().upsert(
        com.example.data.local.InventoryItemEntity.fromDomain(potion.copy(quantity = 5))
      )

      // 6 concurrent potion heals: exactly 1 should consume a potion and heal to maxHp
      val outcomes =
        (1..6).map { async { repo.healPokemonWithPotion("potion", starter.uid) } }.awaitAll()

      val healedCount = outcomes.count { it is com.example.data.repository.PotionHealResult.Healed }
      val fullCount = outcomes.count { it is com.example.data.repository.PotionHealResult.AlreadyFull }
      assertEquals(1, healedCount)
      assertEquals(5, fullCount)
      assertEquals(4, db.inventoryDao().getItem("potion")!!.quantity)
      assertEquals(starter.maxHp, db.ownedPokemonDao().getByUid(starter.uid)!!.currentHp)
    }

  @Test
  fun `grantAdventureReward caps coins at Firestore maximum and ignores negative inputs`() =
    runBlocking {
      repo.startNewGame("CapTester", starterSpeciesId = 1)
      val trainer = db.trainerDao().getTrainerOnce()!!.toDomain()
      db.trainerDao().upsertTrainer(
        com.example.data.local.TrainerProfileEntity.fromDomain(trainer.copy(coins = 99_999_950))
      )

      repo.grantAdventureReward(coins = -500)
      assertEquals(99_999_950, db.trainerDao().getTrainerOnce()!!.coins)

      repo.grantAdventureReward(coins = 10_000)
      assertEquals(100_000_000, db.trainerDao().getTrainerOnce()!!.coins)
    }

  @Test
  fun `CompleteAdventureQuestUseCase prevents duplicate rewards under concurrent completion calls`() =
    runBlocking {
      repo.startNewGame("QuestGuardTester", starterSpeciesId = 4)
      val api = PokemonApiService.create()
      val catalogRepo = PokemonCatalogRepository(db, api)
      val advRepo = com.example.data.repository.AdventureRepositoryImpl(db, catalogRepo)
      val progRepo = com.example.data.repository.AdventureProgressRepositoryImpl(db)
      val useCase = com.example.domain.usecase.CompleteAdventureQuestUseCase(advRepo, progRepo, repo)

      val quest =
        com.example.domain.model.AdventureQuest(
          id = "quest_rc2_concurrent",
          title = "Concurrent Guard Test",
          description = "Discover Whispering Woods",
          questType = com.example.domain.model.AdventureQuestType.DISCOVER_LOCATION,
          targetLocationId = "whispering_woods",
          rewardCoins = 250,
          rewardItemId = "potion",
          rewardItemQty = 2,
        )
      progRepo.restoreProgress(
        com.example.domain.model.ExplorationProgress(
          currentLocationId = "whispering_woods",
          discoveredLocationIds = setOf("whispering_woods"),
          activeQuestIds = setOf(quest.id),
        )
      )
      val startCoins = db.trainerDao().getTrainerOnce()!!.coins
      val startPotions = db.inventoryDao().getItem("potion")!!.quantity

      val outcomes = (1..6).map { async { useCase(quest, trainerBadges = 0) } }.awaitAll()
      assertEquals(1, outcomes.count { it.isSuccess })
      assertEquals(5, outcomes.count { it.isFailure })
      assertEquals(startCoins + 250, db.trainerDao().getTrainerOnce()!!.coins)
      assertEquals(startPotions + 2, db.inventoryDao().getItem("potion")!!.quantity)
    }
}
