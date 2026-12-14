package com.example

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.OwnedPokemonEntity
import com.example.data.local.PokeRealmDatabase
import com.example.data.local.SeedCatalog
import com.example.data.prefs.GamePreferencesRepository
import com.example.data.remote.PokemonApiService
import com.example.data.repository.GameRepository
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PlayablePokemonMapper
import com.example.domain.usecase.CalculateTransferRewardUseCase
import com.example.domain.usecase.FindDuplicateSpeciesUseCase
import com.example.domain.usecase.TransferPokemonResult
import com.example.domain.usecase.TransferPokemonUseCase
import com.example.domain.usecase.TransferRewardConfig
import com.example.domain.usecase.TransferValidationResult
import com.example.domain.usecase.validatePokemonTransfer
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PokemonTransferRobolectricTest {

  private lateinit var context: Context
  private lateinit var db: PokeRealmDatabase
  private lateinit var repo: GameRepository
  private lateinit var transferUseCase: TransferPokemonUseCase
  private var localChangesCount: Int = 0

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db =
      Room.inMemoryDatabaseBuilder(context, PokeRealmDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    localChangesCount = 0
    repo =
      GameRepository(
        db = db,
        api = PokemonApiService.create(),
        onLocalProgressChanged = { localChangesCount += 1 },
      )
    transferUseCase = TransferPokemonUseCase(repo)
  }

  @After
  fun tearDown() {
    db.close()
  }

  private suspend fun insertPokemon(
    speciesId: Int,
    level: Int,
    inParty: Boolean,
    slot: Int,
    nickname: String? = null,
    exp: Int = 0,
    currentHpOverride: Int? = null,
    targetDb: PokeRealmDatabase = db,
  ): OwnedPokemon {
    val species = SeedCatalog.initialSpecies.first { it.id == speciesId }
    val base =
      PlayablePokemonMapper.toOwnedPokemon(
        species = species,
        level = level,
        inParty = inParty,
        slot = slot,
        biome = "Emerald Forest",
      ).copy(
        nickname = nickname,
        exp = exp,
      )
    val adjusted =
      if (currentHpOverride != null) base.copy(currentHp = currentHpOverride) else base
    val uid = targetDb.ownedPokemonDao().insert(OwnedPokemonEntity.fromDomain(adjusted))
    return adjusted.copy(uid = uid)
  }

  // 1. Transferring a Pokémon when no duplicate exists
  @Test
  fun `transfer without duplicate deletes pokemon and awards no bonus xp`() = runTest {
    repo.startNewGame("Ash", starterSpeciesId = 4) // Charmander in party slot 0
    val squirtle = insertPokemon(speciesId = 7, level = 8, inParty = false, slot = -1)

    val result =
      transferUseCase(
        targetUid = squirtle.uid,
        transferredLevel = squirtle.level,
        recipientUid = null,
      )

    assertTrue(result is TransferPokemonResult.Success)
    val success = result as TransferPokemonResult.Success
    assertEquals(squirtle.uid, success.transferredUid)
    assertFalse(success.hasDuplicateReward)
    assertEquals(0, success.xpAwarded)
    assertNull(success.recipientBefore)
    assertNull(success.recipientAfter)
    assertEquals(0, success.levelsGained)

    val remaining = db.ownedPokemonDao().getAllOwnedOnce().map { it.toDomain() }
    assertFalse(remaining.any { it.uid == squirtle.uid })
    assertEquals(1, remaining.size)
  }

  // 2. Detecting a duplicate in Active Party (matches by speciesId, ignoring nickname)
  @Test
  fun `detects duplicate in active party by species id regardless of nickname`() = runTest {
    val findDuplicates = FindDuplicateSpeciesUseCase()
    val partyPika =
      insertPokemon(speciesId = 25, level = 12, inParty = true, slot = 0, nickname = "Sparky")
    val storagePika =
      insertPokemon(speciesId = 25, level = 6, inParty = false, slot = -1, nickname = "Volt")
    val bulba =
      insertPokemon(speciesId = 1, level = 10, inParty = true, slot = 1, nickname = "Sparky")

    val duplicates = findDuplicates(storagePika, listOf(partyPika, storagePika, bulba))
    assertEquals(1, duplicates.size)
    assertEquals(partyPika.uid, duplicates.first().uid)
    assertTrue(duplicates.first().isInParty)
  }

  // 3. Detecting a duplicate in PC Storage
  @Test
  fun `detects duplicate in pc storage and awards xp to storage recipient`() = runTest {
    repo.startNewGame("Ash", starterSpeciesId = 4) // Charmander Lv.5 slot 0
    val storagePika = insertPokemon(speciesId = 25, level = 10, inParty = false, slot = -1, exp = 0)
    val partyPika = insertPokemon(speciesId = 25, level = 6, inParty = true, slot = 1)

    val allOwned = db.ownedPokemonDao().getAllOwnedOnce().map { it.toDomain() }
    val duplicates = transferUseCase.previewDuplicates(partyPika, allOwned)
    assertEquals(listOf(storagePika.uid), duplicates.map { it.uid })

    val result =
      transferUseCase(
        targetUid = partyPika.uid,
        transferredLevel = partyPika.level,
        recipientUid = storagePika.uid,
      )
    assertTrue(result is TransferPokemonResult.Success)
    val success = result as TransferPokemonResult.Success
    assertTrue(success.hasDuplicateReward)
    assertEquals(150, success.xpAwarded) // Lv.6 * 25
    assertEquals(storagePika.uid, success.recipientAfter?.uid)
    assertEquals(150, success.recipientAfter?.exp)
    assertFalse(success.recipientAfter!!.isInParty)
  }

  // 4. Detecting duplicates in both Party and Storage (never includes self; Party sorted first)
  @Test
  fun `detects duplicates across both party and storage sorted party first excluding self`() =
    runTest {
      val findDuplicates = FindDuplicateSpeciesUseCase()
      val target = insertPokemon(speciesId = 25, level = 5, inParty = false, slot = -1)
      val partyLow = insertPokemon(speciesId = 25, level = 8, inParty = true, slot = 0)
      val partyHigh = insertPokemon(speciesId = 25, level = 14, inParty = true, slot = 1)
      val storageHigh = insertPokemon(speciesId = 25, level = 20, inParty = false, slot = -1)
      val otherSpecies = insertPokemon(speciesId = 1, level = 15, inParty = true, slot = 2)

      val duplicates =
        findDuplicates(target, listOf(target, storageHigh, partyLow, otherSpecies, partyHigh))

      assertEquals(listOf(partyHigh.uid, partyLow.uid, storageHigh.uid), duplicates.map { it.uid })
      assertFalse(duplicates.any { it.uid == target.uid })
    }

  // 5. Selecting a specific reward recipient among multiple duplicates
  @Test
  fun `only selected recipient receives duplicate transfer xp`() = runTest {
    repo.startNewGame("Ash", starterSpeciesId = 1) // Bulbasaur
    val eeveeA = insertPokemon(speciesId = 133, level = 12, inParty = true, slot = 1, exp = 0)
    val eeveeB = insertPokemon(speciesId = 133, level = 12, inParty = false, slot = -1, exp = 0)
    val transferred = insertPokemon(speciesId = 133, level = 10, inParty = false, slot = -1)

    val result =
      transferUseCase(
        targetUid = transferred.uid,
        transferredLevel = transferred.level,
        recipientUid = eeveeB.uid,
      )

    assertTrue(result is TransferPokemonResult.Success)
    val afterAll = db.ownedPokemonDao().getAllOwnedOnce().map { it.toDomain() }
    val afterA = afterAll.first { it.uid == eeveeA.uid }
    val afterB = afterAll.first { it.uid == eeveeB.uid }

    assertEquals(0, afterA.exp)
    assertEquals(12, afterA.level)
    assertEquals(250, afterB.exp) // Lv.10 * 25
    assertFalse(afterAll.any { it.uid == transferred.uid })
  }

  // 6. Correct XP calculation (default formula + custom config)
  @Test
  fun `calculates expected xp reward for default and custom configs`() {
    val defaultCalc = CalculateTransferRewardUseCase()
    assertEquals(125, defaultCalc(5))
    assertEquals(250, defaultCalc(10))
    assertEquals(500, defaultCalc(20))
    assertEquals(1000, defaultCalc(40))
    assertEquals(1250, defaultCalc(50))
    assertEquals(25, defaultCalc(0)) // Safe lower clamp

    val customCalc = CalculateTransferRewardUseCase(TransferRewardConfig(xpPerLevel = 40, minXpReward = 60))
    assertEquals(60, customCalc(1))
    assertEquals(400, customCalc(10))
  }

  // 7. Single level-up after receiving XP + stats recalculated
  @Test
  fun `single level up updates recipient level exp and recalculated stats`() = runTest {
    repo.startNewGame("Ash", starterSpeciesId = 1)
    // Lv.5 needs 5*5*14 = 350 XP. Start with 250 XP, transfer Lv.6 (+150 XP) -> 400 -> Lv.6 with 50 XP.
    val recipient = insertPokemon(speciesId = 25, level = 5, inParty = true, slot = 1, exp = 250)
    val duplicate = insertPokemon(speciesId = 25, level = 6, inParty = false, slot = -1)

    val result =
      transferUseCase(
        targetUid = duplicate.uid,
        transferredLevel = duplicate.level,
        recipientUid = recipient.uid,
      )

    assertTrue(result is TransferPokemonResult.Success)
    val success = result as TransferPokemonResult.Success
    assertEquals(150, success.xpAwarded)
    assertEquals(1, success.levelsGained)
    val after = success.recipientAfter!!
    assertEquals(6, after.level)
    assertEquals(50, after.exp)

    val pikaSpecies = SeedCatalog.initialSpecies.first { it.id == 25 }
    assertEquals(repo.calcStat(requireNotNull(pikaSpecies.baseHp), 6, isHp = true), after.maxHp)
    assertEquals(repo.calcStat(requireNotNull(pikaSpecies.baseAttack), 6, isHp = false), after.attack)
  }

  // 8. Multiple level-ups from a single large transfer reward
  @Test
  fun `multiple level ups occur atomically from large duplicate xp reward`() = runTest {
    repo.startNewGame("Ash", starterSpeciesId = 1)
    // Lv.1 -> 14, Lv.2 -> 56, Lv.3 -> 126, Lv.4 -> 224, Lv.5 -> 350
    // Cumulative to reach Lv.5 = 14 + 56 + 126 + 224 = 420 XP.
    // Transfer Lv.20 (+500 XP) -> reaches Lv.5 with 80 XP remaining.
    val recipient = insertPokemon(speciesId = 25, level = 1, inParty = false, slot = -1, exp = 0)
    val highLevelDup = insertPokemon(speciesId = 25, level = 20, inParty = false, slot = -1)

    val result =
      transferUseCase(
        targetUid = highLevelDup.uid,
        transferredLevel = highLevelDup.level,
        recipientUid = recipient.uid,
      )

    assertTrue(result is TransferPokemonResult.Success)
    val success = result as TransferPokemonResult.Success
    assertEquals(500, success.xpAwarded)
    assertEquals(4, success.levelsGained)
    assertEquals(5, success.recipientAfter?.level)
    assertEquals(80, success.recipientAfter?.exp)
  }

  // 9. Blocking transfer of last usable Pokémon, active battle, and invalid recipients
  @Test
  fun `blocks transfer of last pokemon, last usable party member, active battle, and self recipient`() =
    runTest {
      repo.startNewGame("Ash", starterSpeciesId = 4) // Only 1 Charmander in party
      val starter = db.ownedPokemonDao().getAllOwnedOnce().first().toDomain()

      // Last Pokémon overall
      val onlyOneResult =
        transferUseCase(starter.uid, starter.level, recipientUid = null)
      assertTrue(onlyOneResult is TransferPokemonResult.Rejected)

      // Add a fainted companion in party -> starter is still last usable in party
      val faintedMate =
        insertPokemon(
          speciesId = 4,
          level = 5,
          inParty = true,
          slot = 1,
          currentHpOverride = 0,
        )
      val lastUsableResult =
        transferUseCase(starter.uid, starter.level, recipientUid = faintedMate.uid)
      assertTrue(lastUsableResult is TransferPokemonResult.Rejected)

      // Add a healthy third party member -> active battle still blocks transfer
      val healthyMate = insertPokemon(speciesId = 4, level = 6, inParty = true, slot = 2)
      val inBattleResult =
        transferUseCase(
          targetUid = healthyMate.uid,
          transferredLevel = healthyMate.level,
          recipientUid = starter.uid,
          isInActiveBattle = true,
        )
      assertTrue(inBattleResult is TransferPokemonResult.Rejected)

      // Self-recipient blocked
      val selfResult =
        transferUseCase(
          targetUid = healthyMate.uid,
          transferredLevel = healthyMate.level,
          recipientUid = healthyMate.uid,
        )
      assertTrue(selfResult is TransferPokemonResult.Rejected)

      // Species mismatch blocked
      val bulba = insertPokemon(speciesId = 1, level = 5, inParty = false, slot = -1)
      val mismatchValidation =
        validatePokemonTransfer(
          target = healthyMate,
          allOwned = listOf(starter, faintedMate, healthyMate, bulba),
          recipientUid = bulba.uid,
        )
      assertTrue(mismatchValidation is TransferValidationResult.Blocked)
    }

  // 10. Preventing repeated reward claims (sequential + concurrent double-tap)
  @Test
  fun `prevents repeated reward claims on sequential and concurrent transfer attempts`() =
    runTest {
      repo.startNewGame("Ash", starterSpeciesId = 1)
      val recipient = insertPokemon(speciesId = 25, level = 15, inParty = true, slot = 1, exp = 0)
      val duplicate = insertPokemon(speciesId = 25, level = 10, inParty = false, slot = -1)

      val results =
        listOf(
          async {
            transferUseCase(duplicate.uid, duplicate.level, recipientUid = recipient.uid)
          },
          async {
            transferUseCase(duplicate.uid, duplicate.level, recipientUid = recipient.uid)
          },
        ).awaitAll()

      assertEquals(1, results.count { it is TransferPokemonResult.Success })
      assertEquals(1, results.count { it is TransferPokemonResult.Rejected })

      // Subsequent sequential retry also rejected
      val third = transferUseCase(duplicate.uid, duplicate.level, recipientUid = recipient.uid)
      assertTrue(third is TransferPokemonResult.Rejected)

      val persistedRecipient =
        db.ownedPokemonDao().getAllOwnedOnce().first { it.uid == recipient.uid }.toDomain()
      assertEquals(250, persistedRecipient.exp) // Awarded strictly once
    }

  // 11. Persistence across Room database close & reopen (simulating app restart)
  @Test
  fun `transfer deletion and xp progression persist across database reopen`() = runTest {
    val dbName = "transfer_persist_${UUID.randomUUID()}.db"
    var fileDb =
      Room.databaseBuilder(context, PokeRealmDatabase::class.java, dbName)
        .allowMainThreadQueries()
        .build()
    try {
      val fileRepo = GameRepository(fileDb, PokemonApiService.create())
      val fileTransfer = TransferPokemonUseCase(fileRepo)
      fileRepo.startNewGame("Misty", starterSpeciesId = 7) // Squirtle Lv.5
      val recipient =
        insertPokemon(speciesId = 7, level = 10, inParty = false, slot = -1, exp = 0, targetDb = fileDb)
      val duplicate =
        insertPokemon(speciesId = 7, level = 8, inParty = false, slot = -1, targetDb = fileDb)

      val outcome = fileTransfer(duplicate.uid, duplicate.level, recipientUid = recipient.uid)
      assertTrue(outcome is TransferPokemonResult.Success)

      // Close and reopen the Room database to simulate full process restart
      fileDb.close()
      fileDb =
        Room.databaseBuilder(context, PokeRealmDatabase::class.java, dbName)
          .allowMainThreadQueries()
          .build()

      val reloaded = fileDb.ownedPokemonDao().getAllOwnedOnce().map { it.toDomain() }
      assertFalse(reloaded.any { it.uid == duplicate.uid })
      val reloadedRecipient = reloaded.firstOrNull { it.uid == recipient.uid }
      assertNotNull(reloadedRecipient)
      assertEquals(200, reloadedRecipient!!.exp) // Lv.8 * 25
    } finally {
      fileDb.close()
      context.deleteDatabase(dbName)
    }
  }

  // 12. Offline transfer marks pending cloud sync and snapshot contains updated collection
  @Test
  fun `offline transfer marks pending cloud sync and cloud snapshot reflects updated collection`() =
    runTest {
      val prefsFile = File(context.cacheDir, "transfer_sync_${UUID.randomUUID()}.preferences_pb")
      try {
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { prefsFile })
        val prefs = GamePreferencesRepository(context, dataStoreOverride = dataStore)
        val syncAwareRepo =
          GameRepository(
            db = db,
            api = PokemonApiService.create(),
            onLocalProgressChanged = { prefs.recordLocalModification() },
          )
        val syncTransfer = TransferPokemonUseCase(syncAwareRepo)

        syncAwareRepo.startNewGame("Brock", starterSpeciesId = 1)
        val starter = db.ownedPokemonDao().getAllOwnedOnce().first().toDomain()
        val duplicate = insertPokemon(speciesId = 1, level = 10, inParty = false, slot = -1)

        val revisionBefore = prefs.getCurrentSettings().localRevision
        val result = syncTransfer(duplicate.uid, duplicate.level, recipientUid = starter.uid)
        assertTrue(result is TransferPokemonResult.Success)

        val settingsAfter = prefs.getCurrentSettings()
        assertTrue(settingsAfter.pendingCloudSync)
        assertTrue(settingsAfter.localRevision > revisionBefore)

        val snapshot = syncAwareRepo.getFullLocalSnapshot()
        assertNotNull(snapshot)
        assertFalse(snapshot!!.ownedPokemon.any { it.uid == duplicate.uid })
        val syncedStarter = snapshot.ownedPokemon.first { it.uid == starter.uid }
        assertEquals(250, syncedStarter.exp) // Lv.10 * 25
      } finally {
        prefsFile.delete()
      }
    }
}
