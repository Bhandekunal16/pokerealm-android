package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.PvpBattleRepository
import com.example.domain.battle.PvpAction
import com.example.domain.battle.PvpBattleResolver
import com.example.domain.battle.PvpBattleRoom
import com.example.domain.battle.PvpBattleStatus
import com.example.domain.battle.PvpPokemonSlot
import com.example.domain.battle.PvpRoomCodeGenerator
import com.example.domain.model.OwnedPokemon
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PvpUiState(
  val isBusy: Boolean = false,
  val busyLabel: String = "",
  val activeRoomCode: String? = null,
  val room: PvpBattleRoom? = null,
  val joinCodeInput: String = "",
  val errorMessage: String? = null,
  val infoBanner: String? = null,
)

class PvpBattleViewModel(
  private val repository: PvpBattleRepository,
  private val resolver: PvpBattleResolver = PvpBattleResolver(),
) : ViewModel() {

  companion object {
    fun factory(appContext: Context): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          require(modelClass.isAssignableFrom(PvpBattleViewModel::class.java))
          return PvpBattleViewModel(PvpBattleRepository(appContext.applicationContext)) as T
        }
      }
  }

  private val _uiState = MutableStateFlow(PvpUiState())
  val uiState: StateFlow<PvpUiState> = _uiState.asStateFlow()

  private var observeJob: Job? = null
  private var lastResolvedTurn: Int = -1
  private var isResolvingTurn: Boolean = false

  fun onJoinCodeChanged(raw: String) {
    _uiState.update {
      it.copy(
        joinCodeInput = PvpRoomCodeGenerator.sanitize(raw),
        errorMessage = null,
      )
    }
  }

  fun clearError() {
    _uiState.update { it.copy(errorMessage = null) }
  }

  fun clearInfoBanner() {
    _uiState.update { it.copy(infoBanner = null) }
  }

  fun createRoom(trainerName: String, party: List<OwnedPokemon>) {
    if (_uiState.value.isBusy) return
    val team = party.take(6).map { PvpPokemonSlot.fromOwnedPokemonHealed(it) }
    if (team.isEmpty()) {
      _uiState.update { it.copy(errorMessage = "Add at least 1 Pokémon to your party first.") }
      return
    }
    viewModelScope.launch {
      _uiState.update {
        it.copy(isBusy = true, busyLabel = "Creating battle room…", errorMessage = null, infoBanner = null)
      }
      try {
        val code = repository.createRoom(hostName = trainerName, hostTeam = team)
        lastResolvedTurn = -1
        isResolvingTurn = false
        startObservingRoom(code)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            isBusy = false,
            busyLabel = "",
            errorMessage = friendlyError(e, "Could not create battle room."),
          )
        }
      }
    }
  }

  fun joinRoom(trainerName: String, party: List<OwnedPokemon>) {
    if (_uiState.value.isBusy) return
    val code = PvpRoomCodeGenerator.sanitize(_uiState.value.joinCodeInput)
    if (!PvpRoomCodeGenerator.isValid(code)) {
      _uiState.update {
        it.copy(errorMessage = "Enter a 6-character code (A–Z, 2–9).")
      }
      return
    }
    val team = party.take(6).map { PvpPokemonSlot.fromOwnedPokemonHealed(it) }
    if (team.isEmpty()) {
      _uiState.update { it.copy(errorMessage = "Add at least 1 Pokémon to your party first.") }
      return
    }
    viewModelScope.launch {
      _uiState.update {
        it.copy(isBusy = true, busyLabel = "Joining room $code…", errorMessage = null, infoBanner = null)
      }
      try {
        val joined = repository.joinRoom(rawCode = code, guestName = trainerName, guestTeam = team)
        lastResolvedTurn = -1
        isResolvingTurn = false
        startObservingRoom(joined)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            isBusy = false,
            busyLabel = "",
            errorMessage = friendlyError(e, "Could not join room $code."),
          )
        }
      }
    }
  }

  fun submitMove(moveIndex: Int) {
    val room = _uiState.value.room ?: return
    val uid = repository.currentUserId() ?: return
    if (room.status != PvpBattleStatus.ACTIVE) return
    if (room.iNeedSwitch(uid) || room.opponentNeedsSwitch(uid)) return
    if (room.myAction(uid).isNotBlank()) return

    val active = room.myTeam(uid).getOrNull(room.myActiveIndex(uid)) ?: return
    val action =
      if (!active.hasUsableMove) {
        PvpAction.Struggle
      } else {
        val chosen = active.moves.getOrNull(moveIndex) ?: return
        if (chosen.currentPp <= 0) return
        PvpAction.UseMove(moveIndex)
      }

    submitActionInternal(room, uid, action)
  }

  fun submitSwitch(teamIndex: Int) {
    val room = _uiState.value.room ?: return
    val uid = repository.currentUserId() ?: return
    if (room.status != PvpBattleStatus.ACTIVE) return
    val myTeam = room.myTeam(uid)
    val target = myTeam.getOrNull(teamIndex) ?: return
    if (target.isFainted || teamIndex == room.myActiveIndex(uid)) return

    if (room.iNeedSwitch(uid)) {
      viewModelScope.launch {
        _uiState.update { it.copy(errorMessage = null) }
        try {
          repository.submitForcedSwitch(
            roomCode = room.roomCode,
            isHost = room.isHost(uid),
            trainerName = room.myName(uid),
            newActiveIndex = teamIndex,
            pokemonDisplayName = target.displayName,
          )
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _uiState.update { it.copy(errorMessage = friendlyError(e, "Could not switch Pokémon.")) }
        }
      }
    } else {
      if (room.opponentNeedsSwitch(uid) || room.myAction(uid).isNotBlank()) return
      submitActionInternal(room, uid, PvpAction.SwitchPokemon(teamIndex))
    }
  }

  fun cancelWaitingRoom() {
    val room = _uiState.value.room ?: return
    viewModelScope.launch {
      try {
        if (room.status == PvpBattleStatus.WAITING) {
          repository.cancelWaitingRoom(room.roomCode)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update { it.copy(errorMessage = friendlyError(e, "Failed to cancel room.")) }
      } finally {
        leaveRoomLocally()
      }
    }
  }

  fun forfeitBattle() {
    val room = _uiState.value.room ?: return
    if (room.status != PvpBattleStatus.ACTIVE) {
      leaveRoomLocally()
      return
    }
    viewModelScope.launch {
      try {
        repository.forfeitRoom(room)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update { it.copy(errorMessage = friendlyError(e, "Could not forfeit battle.")) }
      }
    }
  }

  fun leaveRoomLocally() {
    observeJob?.cancel()
    observeJob = null
    lastResolvedTurn = -1
    isResolvingTurn = false
    _uiState.update {
      it.copy(
        isBusy = false,
        busyLabel = "",
        activeRoomCode = null,
        room = null,
        errorMessage = null,
        infoBanner = null,
      )
    }
  }

  private fun submitActionInternal(room: PvpBattleRoom, uid: String, action: PvpAction) {
    viewModelScope.launch {
      _uiState.update { it.copy(errorMessage = null) }
      try {
        repository.submitAction(
          roomCode = room.roomCode,
          isHost = room.isHost(uid),
          action = action,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update { it.copy(errorMessage = friendlyError(e, "Could not submit action.")) }
      }
    }
  }

  private fun startObservingRoom(roomCode: String) {
    observeJob?.cancel()
    _uiState.update { it.copy(activeRoomCode = roomCode, isBusy = true, busyLabel = "Syncing room $roomCode…") }
    observeJob =
      viewModelScope.launch {
        try {
          repository.observeRoom(roomCode).collect { room ->
            _uiState.update {
              it.copy(
                isBusy = false,
                busyLabel = "",
                room = room,
                errorMessage =
                  if (room == null) "Room $roomCode was closed." else it.errorMessage,
              )
            }
            if (room != null) {
              maybeResolveTurnAsHost(room)
            }
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _uiState.update {
            it.copy(
              isBusy = false,
              busyLabel = "",
              errorMessage = friendlyError(e, "Lost connection to room $roomCode."),
            )
          }
        }
      }
  }

  private fun maybeResolveTurnAsHost(room: PvpBattleRoom) {
    val uid = repository.currentUserId() ?: return
    if (!room.isHost(uid)) return
    if (room.status != PvpBattleStatus.ACTIVE) return
    if (room.hostNeedsSwitch || room.guestNeedsSwitch) return
    if (room.hostAction.isBlank() || room.guestAction.isBlank()) return
    if (isResolvingTurn || lastResolvedTurn == room.turnNumber) return

    val hostAction = PvpAction.decode(room.hostAction) ?: return
    val guestAction = PvpAction.decode(room.guestAction) ?: return

    isResolvingTurn = true
    lastResolvedTurn = room.turnNumber
    val targetTurn = room.turnNumber

    viewModelScope.launch {
      try {
        val resolution = resolver.resolveTurn(room, hostAction, guestAction)
        repository.commitTurnResolutionAsHost(
          roomCode = room.roomCode,
          expectedTurnNumber = targetTurn,
          resolution = resolution,
        )
      } catch (e: CancellationException) {
        lastResolvedTurn = -1
        throw e
      } catch (e: Exception) {
        lastResolvedTurn = -1
        _uiState.update {
          it.copy(errorMessage = friendlyError(e, "Turn sync error. Retrying…"))
        }
      } finally {
        isResolvingTurn = false
      }
    }
  }

  private fun friendlyError(e: Exception, fallback: String): String {
    val msg = e.message?.trim().orEmpty()
    return when {
      msg.isBlank() -> fallback
      msg.contains("PERMISSION_DENIED", ignoreCase = true) ->
        "Access denied. Make sure you are signed in with Google and the room code is valid."
      msg.contains("UNAVAILABLE", ignoreCase = true) ->
        "Network unavailable. Check your internet connection and try again."
      else -> msg
    }
  }

  override fun onCleared() {
    super.onCleared()
    observeJob?.cancel()
  }
}
