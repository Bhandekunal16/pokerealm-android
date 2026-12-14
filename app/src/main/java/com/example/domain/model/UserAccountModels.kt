package com.example.domain.model

import androidx.annotation.Keep
import com.example.domain.battle.StatusCondition
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import org.json.JSONArray
import org.json.JSONObject

@Keep
@IgnoreExtraProperties
data class UserAccount(
  @DocumentId val id: String = "",
  val uid: String = "",
  val displayName: String = "",
  val email: String = "",
  val photoUrl: String = "",
  val trainerName: String = "Ashwin",
  val badges: Int = 0,
  val totalCaught: Int = 0,
  val syncVersion: Long = 1L,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
)

sealed interface AuthSessionState {
  data object Restoring : AuthSessionState

  data object Unauthenticated : AuthSessionState

  data object Guest : AuthSessionState

  data class Authenticated(val user: UserAccount) : AuthSessionState
}

sealed interface CloudSyncStatus {
  data object Idle : CloudSyncStatus

  data object Syncing : CloudSyncStatus

  data class Synced(val syncVersion: Long, val syncedAtMillis: Long) : CloudSyncStatus

  data class PendingOffline(val reason: String) : CloudSyncStatus

  data class Error(val message: String) : CloudSyncStatus
}

data class PokedexEntry(
  val speciesId: Int,
  val seen: Boolean,
  val caught: Boolean,
  val firstSeenAt: Long = System.currentTimeMillis(),
  val caughtAt: Long? = null,
)

data class CloudSaveBundle(
  val account: UserAccount,
  val trainer: TrainerProfile,
  val ownedPokemon: List<OwnedPokemon>,
  val inventory: List<InventoryItem>,
  val pokedexEntries: List<PokedexEntry>,
  val syncVersion: Long,
  val adventureProgress: ExplorationProgress? = null,
)

enum class SaveSyncComparison {
  NO_CHANGES,
  LOCAL_NEWER,
  CLOUD_NEWER,
  CONFLICT,
  INVALID_SNAPSHOT,
}

sealed interface SignOutOutcome {
  data object SignedOutSafely : SignOutOutcome

  data class BackupFailed(
    val reason: String,
    val isConflict: Boolean = false,
  ) : SignOutOutcome
}

data class SignOutBackupWarning(
  val reason: String,
  val isConflict: Boolean = false,
)

class CloudDataCorruptedException(
  message: String,
  cause: Throwable? = null,
) : IllegalStateException(message, cause)

class CloudPayloadTooLargeException(
  message: String,
) : IllegalArgumentException(message)

class CloudSyncVersionConflictException(
  val expectedVersion: Long,
  val actualVersion: Long,
  message: String = "Cloud save changed remotely (expected v$expectedVersion, found v$actualVersion).",
) : IllegalStateException(message)

class CloudSyncConflictException(
  val conflict: SyncConflictInfo,
) : IllegalStateException(conflict.reason)

data class SyncConflictInfo(
  val localLastSavedAt: Long,
  val localTrainerName: String,
  val localCaughtCount: Int,
  val cloudBundle: CloudSaveBundle,
  val localAdventureDiscoveredCount: Int = 1,
  val localBadges: Int = 0,
  val localCoins: Int = 0,
  val localStepsWalked: Int = 0,
  val lastSyncedCloudVersion: Long = 0L,
  val localRevision: Long = 0L,
  val reason: String = "Both local and cloud saves contain distinct changes.",
)

object CloudJsonCodec {
  fun utf8ByteLength(value: String): Int = value.toByteArray(Charsets.UTF_8).size

  fun encodeInventory(items: List<InventoryItem>): String {
    val array = JSONArray()
    items.forEach { item ->
      array.put(
        JSONObject().apply {
          put("itemId", item.itemId)
          put("name", item.name)
          put("category", item.category.name)
          put("quantity", item.quantity)
          put("description", item.description)
          put("price", item.price)
          put("power", item.power)
        }
      )
    }
    return array.toString()
  }

  fun decodeInventory(json: String): List<InventoryItem> {
    if (json.isBlank()) return emptyList()
    return decodeInventoryStrict(json).getOrDefault(emptyList())
  }

  fun decodeInventoryStrict(json: String): Result<List<InventoryItem>> {
    val trimmed = json.trim()
    if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
      return Result.failure(CloudDataCorruptedException("Inventory JSON payload is blank or truncated."))
    }
    return try {
      val array = JSONArray(trimmed)
      val items =
        buildList {
          for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val itemId = obj.optString("itemId", "").trim()
            if (itemId.isBlank()) {
              throw CloudDataCorruptedException("Inventory entry $i missing itemId.")
            }
            val categoryRaw = obj.optString("category", "BALL")
            val category =
              ItemCategory.entries.firstOrNull { it.name == categoryRaw }
                ?: throw CloudDataCorruptedException("Inventory entry $itemId has invalid category '$categoryRaw'.")
            val quantity = obj.optInt("quantity", -1)
            if (quantity < 0) {
              throw CloudDataCorruptedException("Inventory entry $itemId has invalid quantity.")
            }
            add(
              InventoryItem(
                itemId = itemId,
                name = obj.optString("name", "Item").ifBlank { "Item" },
                category = category,
                quantity = quantity,
                description = obj.optString("description", ""),
                price = obj.optInt("price", 100).coerceAtLeast(0),
                power = obj.optInt("power", 1).coerceAtLeast(0),
              )
            )
          }
        }
      Result.success(items)
    } catch (e: CloudDataCorruptedException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(CloudDataCorruptedException("Malformed inventory JSON payload.", e))
    }
  }

  fun encodePokedex(entries: List<PokedexEntry>): String {
    val array = JSONArray()
    entries.forEach { entry ->
      array.put(pokedexEntryToJson(entry))
    }
    return array.toString()
  }

  fun chunkPokedexEntries(
    entries: List<PokedexEntry>,
    maxChunkBytes: Int,
  ): List<String> = chunkByJsonElementSize(entries, maxChunkBytes) { pokedexEntryToJson(it) }

  private fun pokedexEntryToJson(entry: PokedexEntry): JSONObject =
    JSONObject().apply {
      put("speciesId", entry.speciesId)
      put("seen", entry.seen)
      put("caught", entry.caught)
      put("firstSeenAt", entry.firstSeenAt)
      put("caughtAt", entry.caughtAt ?: 0L)
    }

  fun decodePokedex(json: String): List<PokedexEntry> {
    if (json.isBlank()) return emptyList()
    return decodePokedexStrict(json).getOrDefault(emptyList())
  }

  fun decodePokedexStrict(json: String): Result<List<PokedexEntry>> {
    val trimmed = json.trim()
    if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
      return Result.failure(CloudDataCorruptedException("Pokédex JSON payload is blank or truncated."))
    }
    return try {
      val array = JSONArray(trimmed)
      val entries =
        buildList {
          for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val speciesId = obj.optInt("speciesId", -1)
            if (speciesId <= 0) {
              throw CloudDataCorruptedException("Pokédex entry $i has invalid speciesId.")
            }
            val caughtAt = obj.optLong("caughtAt", 0L).takeIf { it > 0L }
            add(
              PokedexEntry(
                speciesId = speciesId,
                seen = obj.optBoolean("seen", true),
                caught = obj.optBoolean("caught", false),
                firstSeenAt = obj.optLong("firstSeenAt", System.currentTimeMillis()),
                caughtAt = caughtAt,
              )
            )
          }
        }
      Result.success(entries)
    } catch (e: CloudDataCorruptedException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(CloudDataCorruptedException("Malformed Pokédex JSON payload.", e))
    }
  }

  fun encodeOwnedPokemon(list: List<OwnedPokemon>): String {
    val array = JSONArray()
    list.forEach { mon ->
      array.put(ownedPokemonToJson(mon))
    }
    return array.toString()
  }

  fun chunkOwnedPokemon(
    list: List<OwnedPokemon>,
    maxChunkBytes: Int,
  ): List<String> = chunkByJsonElementSize(list, maxChunkBytes) { ownedPokemonToJson(it) }

  private fun ownedPokemonToJson(mon: OwnedPokemon): JSONObject =
    JSONObject().apply {
      put("uid", mon.uid)
      put("speciesId", mon.speciesId)
      put("speciesName", mon.speciesName)
      put("nickname", mon.nickname ?: "")
      put("level", mon.level)
      put("exp", mon.exp)
      put("currentHp", mon.currentHp)
      put("maxHp", mon.maxHp)
      put("attack", mon.attack)
      put("defense", mon.defense)
      put("specialAttack", mon.specialAttack)
      put("specialDefense", mon.specialDefense)
      put("speed", mon.speed)
      put("statusCondition", mon.statusCondition.name)
      put("primaryType", mon.primaryType)
      put("secondaryType", mon.secondaryType ?: "")
      put("spriteUrl", mon.spriteUrl)
      put("artworkUrl", mon.artworkUrl)
      put("abilityName", mon.abilityName)
      put("movesJson", MoveJsonCodec.encodeMoves(mon.moves))
      put("friendship", mon.friendship.coerceIn(0, 255))
      put("pendingMovesJson", MoveJsonCodec.encodeMoves(mon.pendingMoves))
      put("isInParty", mon.isInParty)
      put("partySlot", mon.partySlot)
      put("caughtBiome", mon.caughtBiome)
      put("caughtAt", mon.caughtAt)
    }

  fun decodeOwnedPokemon(json: String): List<OwnedPokemon> {
    if (json.isBlank()) return emptyList()
    return decodeOwnedPokemonStrict(json).getOrDefault(emptyList())
  }

  fun decodeOwnedPokemonStrict(json: String): Result<List<OwnedPokemon>> {
    val trimmed = json.trim()
    if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
      return Result.failure(CloudDataCorruptedException("Team Pokémon JSON payload is blank or truncated."))
    }
    return try {
      val array = JSONArray(trimmed)
      val roster =
        buildList {
          for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val speciesId = obj.optInt("speciesId", -1)
            val speciesName = obj.optString("speciesName", "").trim()
            if (speciesId <= 0 || speciesName.isBlank()) {
              throw CloudDataCorruptedException("Owned Pokémon entry $i missing valid species metadata.")
            }
            val nickname = obj.optString("nickname", "").takeIf { it.isNotBlank() }
            val secondary = obj.optString("secondaryType", "").takeIf { it.isNotBlank() }
            val attack = obj.optInt("attack", 10).coerceAtLeast(1)
            val defense = obj.optInt("defense", 10).coerceAtLeast(1)
            val specialAttack = obj.optInt("specialAttack", attack).coerceAtLeast(1)
            val specialDefense = obj.optInt("specialDefense", defense).coerceAtLeast(1)
            val statusCondition = StatusCondition.fromNameOrNone(obj.optString("statusCondition", ""))
            add(
              OwnedPokemon(
                uid = obj.optLong("uid", 0L),
                speciesId = speciesId,
                speciesName = speciesName,
                nickname = nickname,
                level = obj.optInt("level", 5).coerceIn(1, 100),
                exp = obj.optInt("exp", 0).coerceAtLeast(0),
                currentHp = obj.optInt("currentHp", 20).coerceAtLeast(0),
                maxHp = obj.optInt("maxHp", 20).coerceAtLeast(1),
                attack = attack,
                defense = defense,
                speed = obj.optInt("speed", 10).coerceAtLeast(1),
                primaryType = obj.optString("primaryType", "normal").ifBlank { "normal" },
                secondaryType = secondary,
                spriteUrl = obj.optString("spriteUrl", ""),
                artworkUrl = obj.optString("artworkUrl", ""),
                abilityName = obj.optString("abilityName", "Overgrow"),
                moves = MoveJsonCodec.decodeMoves(obj.optString("movesJson", "")),
                isInParty = obj.optBoolean("isInParty", false),
                partySlot = obj.optInt("partySlot", -1),
                caughtBiome = obj.optString("caughtBiome", "Verdant Meadow"),
                caughtAt = obj.optLong("caughtAt", System.currentTimeMillis()),
                specialAttack = specialAttack,
                specialDefense = specialDefense,
                statusCondition = statusCondition,
                friendship = obj.optInt("friendship", 70).coerceIn(0, 255),
                pendingMoves = MoveJsonCodec.decodeMoves(obj.optString("pendingMovesJson", "")),
              )
            )
          }
        }
      Result.success(roster)
    } catch (e: CloudDataCorruptedException) {
      Result.failure(e)
    } catch (e: Exception) {
      Result.failure(CloudDataCorruptedException("Malformed team Pokémon JSON payload.", e))
    }
  }

  private fun <T> chunkByJsonElementSize(
    items: List<T>,
    maxChunkBytes: Int,
    toJson: (T) -> JSONObject,
  ): List<String> {
    if (items.isEmpty()) return listOf("[]")
    val result = mutableListOf<String>()
    var currentArray = JSONArray()
    var currentBytes = 2 // "[]"

    items.forEach { item ->
      val obj = toJson(item)
      val elemBytes = utf8ByteLength(obj.toString()) + 1 // comma/bracket overhead
      if (elemBytes + 2 > maxChunkBytes) {
        throw CloudPayloadTooLargeException("Single save item exceeds maximum chunk size ($elemBytes bytes).")
      }
      if (currentArray.length() > 0 && currentBytes + elemBytes > maxChunkBytes) {
        result.add(currentArray.toString())
        currentArray = JSONArray()
        currentBytes = 2
      }
      currentArray.put(obj)
      currentBytes += elemBytes
    }
    if (currentArray.length() > 0) {
      result.add(currentArray.toString())
    }
    return result
  }
}
