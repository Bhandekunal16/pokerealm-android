package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.domain.model.AdventureProgressJsonCodec
import com.example.domain.model.CloudDataCorruptedException
import com.example.domain.model.CloudJsonCodec
import com.example.domain.model.CloudPayloadTooLargeException
import com.example.domain.model.CloudSaveBundle
import com.example.domain.model.CloudSyncVersionConflictException
import com.example.domain.model.ExplorationProgress
import com.example.domain.model.InventoryItem
import com.example.domain.model.MoveJsonCodec
import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokedexEntry
import com.example.domain.model.TrainerProfile
import com.example.domain.model.UserAccount
import com.example.domain.repository.CloudSaveRemoteDataSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class FirestoreDataSource(appContext: Context) : CloudSaveRemoteDataSource {
  private val databaseId: String = appContext.getString(R.string.firestore_database_id)
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)

  private fun userDocRef(uid: String) = firestore.collection("users").document(uid)

  private fun progressDocRef(uid: String) =
    userDocRef(uid).collection("gameData").document("progress")

  private fun inventoryDocRef(uid: String) =
    userDocRef(uid).collection("gameData").document("inventory")

  private fun teamDocRef(uid: String) =
    userDocRef(uid).collection("gameData").document("team")

  private fun adventureDocRef(uid: String) =
    userDocRef(uid).collection("gameData").document("adventure")

  private fun pokedexChunksCol(uid: String) =
    progressDocRef(uid).collection("pokedexChunks")

  private fun pokemonChunksCol(uid: String) =
    teamDocRef(uid).collection("pokemonChunks")

  private fun pokedexChunkDocRef(uid: String, index: Int) =
    pokedexChunksCol(uid).document(index.toString())

  private fun pokemonChunkDocRef(uid: String, index: Int) =
    pokemonChunksCol(uid).document(index.toString())

  override suspend fun ensureUserProfile(account: UserAccount): Result<UserAccount> {
    val path = "users/${account.uid}"
    return try {
      val docRef = userDocRef(account.uid)
      val existing = docRef.get().await()
      if (existing.exists()) {
        val parsed = existing.toObject(UserAccount::class.java) ?: account
        Result.success(parsed.copy(uid = account.uid))
      } else {
        val initialSyncVersion = account.syncVersion.coerceAtLeast(1L)
        val payload =
          mapOf(
            "uid" to account.uid,
            "displayName" to account.displayName.trim().ifBlank { "Trainer" }.take(80),
            "email" to account.email.trim().take(160),
            "photoUrl" to account.photoUrl.trim().take(500),
            "trainerName" to account.trainerName.trim().ifBlank { "Ashwin" }.take(24),
            "badges" to account.badges.coerceIn(0, 4),
            "totalCaught" to account.totalCaught.coerceIn(0, 10000),
            "syncVersion" to initialSyncVersion,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
        Result.success(account.copy(id = account.uid, syncVersion = initialSyncVersion))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, FirestoreOperationType.WRITE, path)
      Result.failure(e)
    }
  }

  override suspend fun fetchCloudSave(uid: String): Result<CloudSaveBundle?> {
    val path = "users/$uid/gameData"
    return try {
      val userSnap = userDocRef(uid).get().await()
      val progressSnap = progressDocRef(uid).get().await()
      val inventorySnap = inventoryDocRef(uid).get().await()
      val teamSnap = teamDocRef(uid).get().await()
      val adventureSnap = adventureDocRef(uid).get().await()

      val anyGameDocExists =
        progressSnap.exists() || inventorySnap.exists() || teamSnap.exists() || adventureSnap.exists()
      if (!anyGameDocExists) {
        return Result.success(null)
      }

      if (!progressSnap.exists() || !inventorySnap.exists() || !teamSnap.exists()) {
        return Result.failure(
          CloudDataCorruptedException("Cloud save is incomplete (missing core gameData document).")
        )
      }

      val progressData =
        progressSnap.data
          ?: return Result.failure(CloudDataCorruptedException("Cloud progress document is empty."))
      val inventoryData =
        inventorySnap.data
          ?: return Result.failure(CloudDataCorruptedException("Cloud inventory document is empty."))
      val teamData =
        teamSnap.data
          ?: return Result.failure(CloudDataCorruptedException("Cloud team document is empty."))

      val account =
        userSnap.toObject(UserAccount::class.java)?.copy(uid = uid)
          ?: UserAccount(id = uid, uid = uid, displayName = "Trainer", trainerName = "Ashwin")

      val achievementsJson =
        (progressData["achievementsJson"] as? String)
          ?: throw CloudDataCorruptedException("Cloud progress missing achievementsJson.")
      val achievements =
        MoveJsonCodec.decodeAchievementsStrict(achievementsJson).getOrThrow()

      val pokedexChunkCount = (progressData["pokedexChunkCount"] as? Number)?.toInt() ?: 0
      if (pokedexChunkCount !in 0..MAX_CHUNK_COUNT) {
        throw CloudDataCorruptedException("Invalid Pokédex chunk count: $pokedexChunkCount.")
      }
      val pokedexEntries: List<PokedexEntry> =
        if (pokedexChunkCount > 0) {
          buildList {
            for (index in 0 until pokedexChunkCount) {
              val chunkSnap = pokedexChunkDocRef(uid, index).get().await()
              if (!chunkSnap.exists()) {
                throw CloudDataCorruptedException("Missing Pokédex cloud chunk #$index.")
              }
              val chunkJson =
                (chunkSnap.data?.get("dataJson") as? String)
                  ?: throw CloudDataCorruptedException("Pokédex chunk #$index missing payload.")
              addAll(CloudJsonCodec.decodePokedexStrict(chunkJson).getOrThrow())
            }
          }
        } else {
          val pokedexJson =
            (progressData["pokedexJson"] as? String)
              ?: throw CloudDataCorruptedException("Cloud progress missing pokedexJson.")
          CloudJsonCodec.decodePokedexStrict(pokedexJson).getOrThrow()
        }

      val itemsJson =
        (inventoryData["itemsJson"] as? String)
          ?: throw CloudDataCorruptedException("Cloud inventory missing itemsJson.")
      val inventoryItems: List<InventoryItem> =
        CloudJsonCodec.decodeInventoryStrict(itemsJson).getOrThrow()

      val pokemonChunkCount = (teamData["pokemonChunkCount"] as? Number)?.toInt() ?: 0
      if (pokemonChunkCount !in 0..MAX_CHUNK_COUNT) {
        throw CloudDataCorruptedException("Invalid team Pokémon chunk count: $pokemonChunkCount.")
      }
      val ownedPokemon: List<OwnedPokemon> =
        if (pokemonChunkCount > 0) {
          buildList {
            for (index in 0 until pokemonChunkCount) {
              val chunkSnap = pokemonChunkDocRef(uid, index).get().await()
              if (!chunkSnap.exists()) {
                throw CloudDataCorruptedException("Missing team Pokémon cloud chunk #$index.")
              }
              val chunkJson =
                (chunkSnap.data?.get("dataJson") as? String)
                  ?: throw CloudDataCorruptedException("Team Pokémon chunk #$index missing payload.")
              addAll(CloudJsonCodec.decodeOwnedPokemonStrict(chunkJson).getOrThrow())
            }
          }
        } else {
          val pokemonJson =
            (teamData["pokemonJson"] as? String)
              ?: throw CloudDataCorruptedException("Cloud team missing pokemonJson.")
          CloudJsonCodec.decodeOwnedPokemonStrict(pokemonJson).getOrThrow()
        }

      if (ownedPokemon.isEmpty()) {
        throw CloudDataCorruptedException("Cloud team save contains no Pokémon.")
      }

      val adventureProgress: ExplorationProgress? =
        if (adventureSnap.exists()) {
          val advJson =
            (adventureSnap.data?.get("adventureJson") as? String)
              ?: throw CloudDataCorruptedException("Cloud adventure missing adventureJson.")
          AdventureProgressJsonCodec.decodeStrict(advJson).getOrThrow()
        } else {
          null
        }

      val syncVersion = (progressData["syncVersion"] as? Number)?.toLong() ?: 1L
      val estUpdated =
        progressSnap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      val localSaved =
        (progressData["localLastSavedAt"] as? Number)?.toLong()
          ?: estUpdated?.toDate()?.time
          ?: System.currentTimeMillis()

      val trainer =
        TrainerProfile(
          name = (progressData["trainerName"] as? String)?.ifBlank { "Ashwin" } ?: "Ashwin",
          coins = (progressData["coins"] as? Number)?.toInt() ?: 500,
          badges = (progressData["badges"] as? Number)?.toInt() ?: 0,
          stepsWalked = (progressData["stepsWalked"] as? Number)?.toInt() ?: 0,
          battlesWon = (progressData["battlesWon"] as? Number)?.toInt() ?: 0,
          pokemonCaught = (progressData["pokemonCaught"] as? Number)?.toInt() ?: 1,
          currentZoneId = (progressData["currentZoneId"] as? String) ?: "verdant_meadow",
          playerX = (progressData["playerX"] as? Number)?.toInt() ?: 4,
          playerY = (progressData["playerY"] as? Number)?.toInt() ?: 5,
          achievements = achievements,
          lastSavedAt = localSaved,
        )

      Result.success(
        CloudSaveBundle(
          account = account,
          trainer = trainer,
          ownedPokemon = ownedPokemon,
          inventory = inventoryItems,
          pokedexEntries = pokedexEntries,
          syncVersion = syncVersion,
          adventureProgress = adventureProgress,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: CloudDataCorruptedException) {
      handleFirestoreError(e, FirestoreOperationType.GET, path)
      Result.failure(e)
    } catch (e: Exception) {
      handleFirestoreError(e, FirestoreOperationType.GET, path)
      Result.failure(e)
    }
  }

  override suspend fun saveCloudSnapshot(
    account: UserAccount,
    trainer: TrainerProfile,
    ownedPokemon: List<OwnedPokemon>,
    inventory: List<InventoryItem>,
    pokedexEntries: List<PokedexEntry>,
    expectedBaseVersion: Long?,
    adventureProgress: ExplorationProgress?,
  ): Result<Long> {
    val uid = account.uid
    val path = "users/$uid/gameData"
    return try {
      val safeTrainerName = trainer.name.trim().ifBlank { "Ashwin" }.take(24)
      val safeDisplayName = account.displayName.trim().ifBlank { safeTrainerName }.take(80)

      val achievementsJson = MoveJsonCodec.encodeAchievements(trainer.achievements)
      if (CloudJsonCodec.utf8ByteLength(achievementsJson) > MAX_ACHIEVEMENTS_BYTES) {
        throw CloudPayloadTooLargeException("Achievements save payload exceeds cloud document limit.")
      }

      val itemsJson = CloudJsonCodec.encodeInventory(inventory)
      if (CloudJsonCodec.utf8ByteLength(itemsJson) > MAX_INVENTORY_BYTES) {
        throw CloudPayloadTooLargeException("Inventory save payload exceeds cloud document limit.")
      }

      val adventureJson = adventureProgress?.let { AdventureProgressJsonCodec.encode(it) }
      if (adventureJson != null && CloudJsonCodec.utf8ByteLength(adventureJson) > MAX_ADVENTURE_BYTES) {
        throw CloudPayloadTooLargeException("Adventure progress payload exceeds cloud document limit.")
      }

      val fullPokedexJson = CloudJsonCodec.encodePokedex(pokedexEntries)
      val pokedexInlineJson: String
      val pokedexChunks: List<String>
      if (CloudJsonCodec.utf8ByteLength(fullPokedexJson) <= MAX_INLINE_POKEDEX_BYTES) {
        pokedexInlineJson = fullPokedexJson
        pokedexChunks = emptyList()
      } else {
        pokedexInlineJson = ""
        pokedexChunks = CloudJsonCodec.chunkPokedexEntries(pokedexEntries, CHUNK_TARGET_BYTES)
        if (pokedexChunks.size > MAX_CHUNK_COUNT) {
          throw CloudPayloadTooLargeException("Pokédex save exceeds maximum cloud chunk limit.")
        }
      }

      val fullPokemonJson = CloudJsonCodec.encodeOwnedPokemon(ownedPokemon)
      val pokemonInlineJson: String
      val pokemonChunks: List<String>
      if (CloudJsonCodec.utf8ByteLength(fullPokemonJson) <= MAX_INLINE_POKEMON_BYTES) {
        pokemonInlineJson = fullPokemonJson
        pokemonChunks = emptyList()
      } else {
        pokemonInlineJson = ""
        pokemonChunks = CloudJsonCodec.chunkOwnedPokemon(ownedPokemon, CHUNK_TARGET_BYTES)
        if (pokemonChunks.size > MAX_CHUNK_COUNT) {
          throw CloudPayloadTooLargeException("Team Pokémon save exceeds maximum cloud chunk limit.")
        }
      }

      val committedVersion =
        firestore.runTransaction { tx ->
          // Perform all reads before any writes inside the transaction.
          val userSnap = tx.get(userDocRef(uid))
          val progressSnap = tx.get(progressDocRef(uid))
          val inventorySnap = tx.get(inventoryDocRef(uid))
          val teamSnap = tx.get(teamDocRef(uid))
          val adventureSnap = if (adventureProgress != null) tx.get(adventureDocRef(uid)) else null

          val existingUserVersion = (userSnap.data?.get("syncVersion") as? Number)?.toLong() ?: 0L
          val existingProgressVersion = (progressSnap.data?.get("syncVersion") as? Number)?.toLong() ?: 0L
          val existingInventoryVersion = (inventorySnap.data?.get("syncVersion") as? Number)?.toLong() ?: 0L
          val existingTeamVersion = (teamSnap.data?.get("syncVersion") as? Number)?.toLong() ?: 0L
          val existingAdventureVersion = (adventureSnap?.data?.get("syncVersion") as? Number)?.toLong() ?: 0L

          val expected = expectedBaseVersion ?: 0L
          if (existingProgressVersion != expected) {
            throw CloudSyncVersionConflictException(
              expectedVersion = expected,
              actualVersion = existingProgressVersion,
            )
          }

          val oldPokedexChunkCount = (progressSnap.data?.get("pokedexChunkCount") as? Number)?.toInt() ?: 0
          val oldPokemonChunkCount = (teamSnap.data?.get("pokemonChunkCount") as? Number)?.toInt() ?: 0

          val highestExisting =
            maxOf(
              existingUserVersion,
              existingProgressVersion,
              existingInventoryVersion,
              existingTeamVersion,
              existingAdventureVersion,
            )
          val resolvedVersion = highestExisting + 1L

          if (userSnap.exists()) {
            tx.update(
              userDocRef(uid),
              mapOf(
                "displayName" to safeDisplayName,
                "email" to account.email.trim().take(160),
                "photoUrl" to account.photoUrl.trim().take(500),
                "trainerName" to safeTrainerName,
                "badges" to trainer.badges.coerceIn(0, 4),
                "totalCaught" to ownedPokemon.size.coerceIn(0, 10000),
                "syncVersion" to resolvedVersion,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          } else {
            tx.set(
              userDocRef(uid),
              mapOf(
                "uid" to uid,
                "displayName" to safeDisplayName,
                "email" to account.email.trim().take(160),
                "photoUrl" to account.photoUrl.trim().take(500),
                "trainerName" to safeTrainerName,
                "badges" to trainer.badges.coerceIn(0, 4),
                "totalCaught" to ownedPokemon.size.coerceIn(0, 10000),
                "syncVersion" to resolvedVersion,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }

          tx.set(
            progressDocRef(uid),
            mapOf(
              "ownerId" to uid,
              "trainerName" to safeTrainerName,
              "coins" to trainer.coins.coerceIn(0, 100_000_000),
              "badges" to trainer.badges.coerceIn(0, 4),
              "stepsWalked" to trainer.stepsWalked.coerceIn(0, 100_000_000),
              "battlesWon" to trainer.battlesWon.coerceIn(0, 10_000_000),
              "pokemonCaught" to trainer.pokemonCaught.coerceIn(0, 100_000),
              "currentZoneId" to trainer.currentZoneId.ifBlank { "verdant_meadow" }.take(48),
              "playerX" to trainer.playerX.coerceIn(0, 20),
              "playerY" to trainer.playerY.coerceIn(0, 20),
              "achievementsJson" to achievementsJson,
              "pokedexJson" to pokedexInlineJson,
              "pokedexChunkCount" to pokedexChunks.size,
              "localLastSavedAt" to trainer.lastSavedAt.coerceAtLeast(0L),
              "syncVersion" to resolvedVersion,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )

          pokedexChunks.forEachIndexed { index, chunkJson ->
            tx.set(
              pokedexChunkDocRef(uid, index),
              mapOf(
                "ownerId" to uid,
                "chunkIndex" to index,
                "dataJson" to chunkJson,
                "syncVersion" to resolvedVersion,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          for (staleIndex in pokedexChunks.size until oldPokedexChunkCount.coerceAtMost(MAX_CHUNK_COUNT)) {
            tx.delete(pokedexChunkDocRef(uid, staleIndex))
          }

          tx.set(
            inventoryDocRef(uid),
            mapOf(
              "ownerId" to uid,
              "itemsJson" to itemsJson,
              "itemCount" to inventory.size.coerceIn(0, 100),
              "syncVersion" to resolvedVersion,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )

          tx.set(
            teamDocRef(uid),
            mapOf(
              "ownerId" to uid,
              "pokemonJson" to pokemonInlineJson,
              "pokemonChunkCount" to pokemonChunks.size,
              "ownedCount" to ownedPokemon.size.coerceIn(0, 500),
              "syncVersion" to resolvedVersion,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )

          pokemonChunks.forEachIndexed { index, chunkJson ->
            tx.set(
              pokemonChunkDocRef(uid, index),
              mapOf(
                "ownerId" to uid,
                "chunkIndex" to index,
                "dataJson" to chunkJson,
                "syncVersion" to resolvedVersion,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          for (staleIndex in pokemonChunks.size until oldPokemonChunkCount.coerceAtMost(MAX_CHUNK_COUNT)) {
            tx.delete(pokemonChunkDocRef(uid, staleIndex))
          }

          if (adventureProgress != null && adventureJson != null) {
            tx.set(
              adventureDocRef(uid),
              mapOf(
                "ownerId" to uid,
                "adventureJson" to adventureJson,
                "discoveredCount" to adventureProgress.discoveredLocationIds.size.coerceIn(0, 100),
                "completedQuestsCount" to adventureProgress.completedQuestIds.size.coerceIn(0, 100),
                "syncVersion" to resolvedVersion,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }

          resolvedVersion
        }.await()

      Result.success(committedVersion)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      val unwrapped = unwrapConflictOrValidation(e)
      handleFirestoreError(unwrapped, FirestoreOperationType.WRITE, path)
      Result.failure(unwrapped)
    }
  }

  override suspend fun deleteAllUserData(uid: String): Result<Unit> {
    val path = "users/$uid"
    return try {
      val pokedexChunkSnaps =
        try {
          pokedexChunksCol(uid).get().await().documents
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          emptyList()
        }
      val pokemonChunkSnaps =
        try {
          pokemonChunksCol(uid).get().await().documents
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          emptyList()
        }

      val batch = firestore.batch()
      pokedexChunkSnaps.forEach { batch.delete(it.reference) }
      pokemonChunkSnaps.forEach { batch.delete(it.reference) }
      batch.delete(progressDocRef(uid))
      batch.delete(inventoryDocRef(uid))
      batch.delete(teamDocRef(uid))
      batch.delete(adventureDocRef(uid))
      batch.delete(userDocRef(uid))
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, FirestoreOperationType.DELETE, path)
      Result.failure(e)
    }
  }

  private fun unwrapConflictOrValidation(error: Exception): Exception {
    var cursor: Throwable? = error
    while (cursor != null) {
      if (cursor is CloudSyncVersionConflictException ||
        cursor is CloudPayloadTooLargeException ||
        cursor is CloudDataCorruptedException
      ) {
        return cursor as Exception
      }
      cursor = cursor.cause
    }
    return error
  }

  private companion object {
    const val MAX_ACHIEVEMENTS_BYTES = 32_768
    const val MAX_INVENTORY_BYTES = 65_536
    const val MAX_ADVENTURE_BYTES = 131_072
    const val MAX_INLINE_POKEDEX_BYTES = 150_000
    const val MAX_INLINE_POKEMON_BYTES = 220_000
    const val CHUNK_TARGET_BYTES = 150_000
    const val MAX_CHUNK_COUNT = 50
  }
}
