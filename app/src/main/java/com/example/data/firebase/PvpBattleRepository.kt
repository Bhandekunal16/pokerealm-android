package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.domain.battle.PvpAction
import com.example.domain.battle.PvpBattleRoom
import com.example.domain.battle.PvpBattleStatus
import com.example.domain.battle.PvpJsonCodec
import com.example.domain.battle.PvpPokemonSlot
import com.example.domain.battle.PvpRoomCodeGenerator
import com.example.domain.battle.PvpTurnResolution
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore repository for real-time 2-device 1v1 PvP battle rooms at `/pvpBattles/{roomCode}`.
 * Always targets the provisioned named database via [R.string.firestore_database_id].
 */
class PvpBattleRepository(
  appContext: Context,
  private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
  private val firestore: FirebaseFirestore =
    FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id)),
) {
  private val roomsCollection = firestore.collection(COLLECTION_PVP_BATTLES)

  fun currentUserId(): String? = auth.currentUser?.uid

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Please sign in with Google to start a 2-device battle.")

  fun observeRoom(roomCode: String): Flow<PvpBattleRoom?> {
    val sanitized = PvpRoomCodeGenerator.sanitize(roomCode)
    val docRef = roomsCollection.document(sanitized)
    return docRef
      .snapshots()
      .map { snap -> snap.toPvpBattleRoom() }
      .catch { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, FirestoreOperationType.GET, "$COLLECTION_PVP_BATTLES/$sanitized", auth)
        throw e
      }
  }

  suspend fun createRoom(
    hostName: String,
    hostTeam: List<PvpPokemonSlot>,
  ): String {
    val uid = requireUserId()
    val safeName = hostName.trim().ifBlank { "Trainer" }.take(32)
    require(hostTeam.isNotEmpty()) { "You need at least 1 Pokémon in your party to battle." }
    val teamJson = PvpJsonCodec.encodeTeam(hostTeam)

    repeat(5) { attempt ->
      val code = PvpRoomCodeGenerator.generate()
      val path = "$COLLECTION_PVP_BATTLES/$code"
      val docRef = roomsCollection.document(code)
      try {
        val payload =
          hashMapOf<String, Any>(
            "hostUid" to uid,
            "hostName" to safeName,
            "guestUid" to "",
            "guestName" to "",
            "memberUids" to listOf(uid),
            "status" to PvpBattleStatus.WAITING.name,
            "turnNumber" to 1,
            "hostTeamJson" to teamJson,
            "guestTeamJson" to "",
            "hostActiveIndex" to 0,
            "guestActiveIndex" to 0,
            "hostAction" to "",
            "guestAction" to "",
            "hostNeedsSwitch" to false,
            "guestNeedsSwitch" to false,
            "winnerUid" to "",
            "battleLog" to "Room $code created! Share this code with your opponent.",
            "lastTurnSummaryJson" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
        return code
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, FirestoreOperationType.CREATE, path, auth)
        if (attempt == 4) throw e
      }
    }
    throw IllegalStateException("Failed to create PvP room.")
  }

  suspend fun joinRoom(
    rawCode: String,
    guestName: String,
    guestTeam: List<PvpPokemonSlot>,
  ): String {
    val uid = requireUserId()
    val code = PvpRoomCodeGenerator.sanitize(rawCode)
    require(PvpRoomCodeGenerator.isValid(code)) {
      "Enter a valid 6-character room code (letters A–Z and numbers 2–9)."
    }
    require(guestTeam.isNotEmpty()) { "You need at least 1 Pokémon in your party to battle." }
    val safeName = guestName.trim().ifBlank { "Challenger" }.take(32)
    val guestTeamJson = PvpJsonCodec.encodeTeam(guestTeam)
    val path = "$COLLECTION_PVP_BATTLES/$code"
    val docRef = roomsCollection.document(code)

    try {
      firestore
        .runTransaction { tx ->
          val snap = tx.get(docRef)
          if (!snap.exists()) {
            throw IllegalStateException("Room $code was not found.")
          }
          val status = PvpBattleStatus.fromString(snap.getString("status"))
          val hostUid = snap.getString("hostUid").orEmpty()
          val hostName = snap.getString("hostName").orEmpty().ifBlank { "Host" }
          val existingGuest = snap.getString("guestUid").orEmpty()

          if (hostUid == uid) {
            throw IllegalStateException("You cannot join your own room from the same account. Sign in with another Google account on the second device.")
          }
          if (status != PvpBattleStatus.WAITING || existingGuest.isNotBlank()) {
            throw IllegalStateException("Room $code is already in progress or closed.")
          }

          tx.update(
            docRef,
            mapOf(
              "guestUid" to uid,
              "guestName" to safeName,
              "memberUids" to listOf(hostUid, uid),
              "status" to PvpBattleStatus.ACTIVE.name,
              "guestTeamJson" to guestTeamJson,
              "guestActiveIndex" to 0,
              "battleLog" to "$safeName joined! $hostName vs $safeName — choose your first move!",
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        .await()
      return code
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, FirestoreOperationType.UPDATE, path, auth)
      throw e
    }
  }

  suspend fun submitAction(
    roomCode: String,
    isHost: Boolean,
    action: PvpAction,
  ) {
    requireUserId()
    val code = PvpRoomCodeGenerator.sanitize(roomCode)
    val path = "$COLLECTION_PVP_BATTLES/$code"
    val field = if (isHost) "hostAction" else "guestAction"
    try {
      roomsCollection
        .document(code)
        .update(
          mapOf(
            field to action.encode(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, FirestoreOperationType.UPDATE, path, auth)
      throw e
    }
  }

  suspend fun submitForcedSwitch(
    roomCode: String,
    isHost: Boolean,
    trainerName: String,
    newActiveIndex: Int,
    pokemonDisplayName: String,
  ) {
    requireUserId()
    val code = PvpRoomCodeGenerator.sanitize(roomCode)
    val path = "$COLLECTION_PVP_BATTLES/$code"
    val updates =
      if (isHost) {
        mapOf(
          "hostActiveIndex" to newActiveIndex.coerceIn(0, 5),
          "hostNeedsSwitch" to false,
          "battleLog" to "$trainerName sent out $pokemonDisplayName!",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      } else {
        mapOf(
          "guestActiveIndex" to newActiveIndex.coerceIn(0, 5),
          "guestNeedsSwitch" to false,
          "battleLog" to "$trainerName sent out $pokemonDisplayName!",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      }
    try {
      roomsCollection.document(code).update(updates).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, FirestoreOperationType.UPDATE, path, auth)
      throw e
    }
  }

  suspend fun commitTurnResolutionAsHost(
    roomCode: String,
    expectedTurnNumber: Int,
    resolution: PvpTurnResolution,
  ) {
    val uid = requireUserId()
    val code = PvpRoomCodeGenerator.sanitize(roomCode)
    val path = "$COLLECTION_PVP_BATTLES/$code"
    val docRef = roomsCollection.document(code)

    try {
      firestore
        .runTransaction { tx ->
          val snap = tx.get(docRef)
          if (!snap.exists()) return@runTransaction
          val hostUid = snap.getString("hostUid").orEmpty()
          val currentTurn = (snap.getLong("turnNumber") ?: 1L).toInt()
          val currentStatus = PvpBattleStatus.fromString(snap.getString("status"))
          if (hostUid != uid || currentStatus != PvpBattleStatus.ACTIVE || currentTurn != expectedTurnNumber) {
            return@runTransaction
          }
          tx.update(
            docRef,
            mapOf(
              "turnNumber" to resolution.nextTurnNumber,
              "hostTeamJson" to PvpJsonCodec.encodeTeam(resolution.hostTeam),
              "guestTeamJson" to PvpJsonCodec.encodeTeam(resolution.guestTeam),
              "hostActiveIndex" to resolution.hostActiveIndex,
              "guestActiveIndex" to resolution.guestActiveIndex,
              "hostAction" to "",
              "guestAction" to "",
              "hostNeedsSwitch" to resolution.hostNeedsSwitch,
              "guestNeedsSwitch" to resolution.guestNeedsSwitch,
              "status" to resolution.status.name,
              "winnerUid" to resolution.winnerUid,
              "battleLog" to resolution.battleLog,
              "lastTurnSummaryJson" to PvpJsonCodec.encodeSummary(resolution.summary),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, FirestoreOperationType.UPDATE, path, auth)
      throw e
    }
  }

  suspend fun cancelWaitingRoom(roomCode: String) {
    requireUserId()
    val code = PvpRoomCodeGenerator.sanitize(roomCode)
    val path = "$COLLECTION_PVP_BATTLES/$code"
    try {
      roomsCollection
        .document(code)
        .update(
          mapOf(
            "status" to PvpBattleStatus.CANCELLED.name,
            "battleLog" to "Host cancelled the room.",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, FirestoreOperationType.UPDATE, path, auth)
      throw e
    }
  }

  suspend fun forfeitRoom(room: PvpBattleRoom) {
    val uid = requireUserId()
    val code = PvpRoomCodeGenerator.sanitize(room.roomCode)
    val path = "$COLLECTION_PVP_BATTLES/$code"
    val winnerUid = if (uid == room.hostUid) room.guestUid else room.hostUid
    val forfeiterName = if (uid == room.hostUid) room.hostName else room.guestName
    try {
      roomsCollection
        .document(code)
        .update(
          mapOf(
            "status" to PvpBattleStatus.FINISHED.name,
            "winnerUid" to winnerUid,
            "battleLog" to "$forfeiterName forfeited the match.",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, FirestoreOperationType.UPDATE, path, auth)
      throw e
    }
  }

  private fun DocumentSnapshot.toPvpBattleRoom(): PvpBattleRoom? {
    if (!exists()) return null
    val memberRaw = get("memberUids") as? List<*>
    val memberUids = memberRaw?.mapNotNull { it as? String } ?: emptyList()
    val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    val updatedTs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    return PvpBattleRoom(
      roomCode = id,
      hostUid = getString("hostUid").orEmpty(),
      hostName = getString("hostName").orEmpty(),
      guestUid = getString("guestUid").orEmpty(),
      guestName = getString("guestName").orEmpty(),
      memberUids = memberUids,
      status = PvpBattleStatus.fromString(getString("status")),
      turnNumber = (getLong("turnNumber") ?: 1L).toInt(),
      hostTeam = PvpJsonCodec.decodeTeam(getString("hostTeamJson")),
      guestTeam = PvpJsonCodec.decodeTeam(getString("guestTeamJson")),
      hostActiveIndex = (getLong("hostActiveIndex") ?: 0L).toInt(),
      guestActiveIndex = (getLong("guestActiveIndex") ?: 0L).toInt(),
      hostAction = getString("hostAction").orEmpty(),
      guestAction = getString("guestAction").orEmpty(),
      hostNeedsSwitch = getBoolean("hostNeedsSwitch") ?: false,
      guestNeedsSwitch = getBoolean("guestNeedsSwitch") ?: false,
      winnerUid = getString("winnerUid").orEmpty(),
      battleLog = getString("battleLog").orEmpty(),
      lastTurnSummary = PvpJsonCodec.decodeSummary(getString("lastTurnSummaryJson")),
      createdAtMillis = createdTs?.toDate()?.time ?: 0L,
      updatedAtMillis = updatedTs?.toDate()?.time ?: 0L,
    )
  }

  companion object {
    const val COLLECTION_PVP_BATTLES = "pvpBattles"
  }
}
