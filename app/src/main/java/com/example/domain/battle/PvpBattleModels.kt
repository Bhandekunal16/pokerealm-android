package com.example.domain.battle

import com.example.domain.model.OwnedPokemon
import com.example.domain.model.PokemonMove
import java.security.SecureRandom
import org.json.JSONArray
import org.json.JSONObject

enum class PvpBattleStatus {
  WAITING,
  ACTIVE,
  FINISHED,
  CANCELLED;

  companion object {
    fun fromString(raw: String?): PvpBattleStatus =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: WAITING
  }
}

sealed interface PvpAction {
  data class UseMove(val moveIndex: Int) : PvpAction

  data object Struggle : PvpAction

  data class SwitchPokemon(val teamIndex: Int) : PvpAction

  fun encode(): String =
    when (this) {
      is UseMove -> "MOVE:$moveIndex"
      Struggle -> "STRUGGLE"
      is SwitchPokemon -> "SWITCH:$teamIndex"
    }

  companion object {
    fun decode(raw: String?): PvpAction? {
      val value = raw?.trim().orEmpty()
      if (value.isEmpty()) return null
      if (value == "STRUGGLE") return Struggle
      if (value.startsWith("MOVE:")) {
        val idx = value.removePrefix("MOVE:").toIntOrNull() ?: return null
        if (idx in 0..3) return UseMove(idx)
      }
      if (value.startsWith("SWITCH:")) {
        val idx = value.removePrefix("SWITCH:").toIntOrNull() ?: return null
        if (idx in 0..5) return SwitchPokemon(idx)
      }
      return null
    }
  }
}

data class PvpPokemonSlot(
  val speciesId: Int,
  val speciesName: String,
  val displayName: String,
  val level: Int,
  val currentHp: Int,
  val maxHp: Int,
  val attack: Int,
  val defense: Int,
  val specialAttack: Int,
  val specialDefense: Int,
  val speed: Int,
  val primaryType: String,
  val secondaryType: String? = null,
  val spriteUrl: String = "",
  val artworkUrl: String = "",
  val abilityName: String = "",
  val moves: List<PokemonMove>,
  val status: StatusCondition = StatusCondition.NONE,
  val sleepTurnsRemaining: Int = 0,
  val attackStage: Int = 0,
  val flashFireBoosted: Boolean = false,
) {
  val isFainted: Boolean
    get() = currentHp <= 0

  val hpFraction: Float
    get() = if (maxHp <= 0) 0f else (currentHp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f)

  val hasUsableMove: Boolean
    get() = moves.any { it.currentPp > 0 && it.maxPp > 0 }

  fun toCombatant(): BattleCombatant =
    BattleCombatant(
      name = displayName,
      primaryType = primaryType,
      secondaryType = secondaryType,
      level = level,
      currentHp = currentHp,
      maxHp = maxHp,
      attack = attack,
      defense = defense,
      specialAttack = specialAttack,
      specialDefense = specialDefense,
      speed = speed,
      abilityName = abilityName,
      status = status,
      sleepTurnsRemaining = sleepTurnsRemaining,
      attackStage = attackStage,
      flashFireBoosted = flashFireBoosted,
    )

  companion object {
    /**
     * Builds a fair, fully healed snapshot copy of the player's owned party Pokémon
     * so 2-device sparring never damages single-player save HP/PP.
     */
    fun fromOwnedPokemonHealed(owned: OwnedPokemon): PvpPokemonSlot {
      val safeMaxHp = owned.maxHp.coerceAtLeast(1)
      val healedMoves =
        owned.moves
          .take(4)
          .map { move ->
            val safeMaxPp = move.maxPp.coerceAtLeast(1)
            move.copy(maxPp = safeMaxPp, currentPp = safeMaxPp)
          }
          .ifEmpty {
            listOf(
              PokemonMove(
                name = "Tackle",
                type = "normal",
                power = 40,
                accuracy = 100,
                maxPp = 35,
                currentPp = 35,
                category = "Physical",
              )
            )
          }
      return PvpPokemonSlot(
        speciesId = owned.speciesId,
        speciesName = owned.speciesName,
        displayName = owned.displayName,
        level = owned.level.coerceAtLeast(1),
        currentHp = safeMaxHp,
        maxHp = safeMaxHp,
        attack = owned.attack.coerceAtLeast(1),
        defense = owned.defense.coerceAtLeast(1),
        specialAttack = owned.specialAttack.coerceAtLeast(1),
        specialDefense = owned.specialDefense.coerceAtLeast(1),
        speed = owned.speed.coerceAtLeast(1),
        primaryType = owned.primaryType,
        secondaryType = owned.secondaryType,
        spriteUrl = owned.spriteUrl,
        artworkUrl = owned.artworkUrl,
        abilityName = owned.abilityName,
        moves = healedMoves,
        status = StatusCondition.NONE,
        sleepTurnsRemaining = 0,
        attackStage = 0,
        flashFireBoosted = false,
      )
    }
  }
}

data class PvpTurnSummary(
  val turn: Int = 0,
  val damageToHost: Int = 0,
  val damageToGuest: Int = 0,
  val hostCrit: Boolean = false,
  val guestCrit: Boolean = false,
  val hostMoveName: String = "",
  val guestMoveName: String = "",
  val hostEffectiveness: String = "",
  val guestEffectiveness: String = "",
  val logs: List<String> = emptyList(),
)

data class PvpBattleRoom(
  val roomCode: String,
  val hostUid: String,
  val hostName: String,
  val guestUid: String,
  val guestName: String,
  val memberUids: List<String>,
  val status: PvpBattleStatus,
  val turnNumber: Int,
  val hostTeam: List<PvpPokemonSlot>,
  val guestTeam: List<PvpPokemonSlot>,
  val hostActiveIndex: Int,
  val guestActiveIndex: Int,
  val hostAction: String,
  val guestAction: String,
  val hostNeedsSwitch: Boolean,
  val guestNeedsSwitch: Boolean,
  val winnerUid: String,
  val battleLog: String,
  val lastTurnSummary: PvpTurnSummary?,
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
) {
  fun isHost(uid: String): Boolean = uid.isNotBlank() && uid == hostUid

  fun isGuest(uid: String): Boolean = uid.isNotBlank() && uid == guestUid

  fun myTeam(uid: String): List<PvpPokemonSlot> = if (isHost(uid)) hostTeam else guestTeam

  fun opponentTeam(uid: String): List<PvpPokemonSlot> = if (isHost(uid)) guestTeam else hostTeam

  fun myActiveIndex(uid: String): Int = if (isHost(uid)) hostActiveIndex else guestActiveIndex

  fun opponentActiveIndex(uid: String): Int = if (isHost(uid)) guestActiveIndex else hostActiveIndex

  fun myName(uid: String): String = if (isHost(uid)) hostName else guestName

  fun opponentName(uid: String): String = if (isHost(uid)) guestName else hostName

  fun myAction(uid: String): String = if (isHost(uid)) hostAction else guestAction

  fun opponentAction(uid: String): String = if (isHost(uid)) guestAction else hostAction

  fun iNeedSwitch(uid: String): Boolean = if (isHost(uid)) hostNeedsSwitch else guestNeedsSwitch

  fun opponentNeedsSwitch(uid: String): Boolean =
    if (isHost(uid)) guestNeedsSwitch else hostNeedsSwitch
}

object PvpRoomCodeGenerator {
  // Excludes ambiguous characters 0, O, 1, I to make sharing across 2 devices effortless.
  private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
  private const val CODE_LENGTH = 6
  private val secureRandom = SecureRandom()
  private val validRegex = Regex("^[A-Z2-9]{6}$")

  fun generate(): String =
    buildString(CODE_LENGTH) {
      repeat(CODE_LENGTH) {
        append(ALPHABET[secureRandom.nextInt(ALPHABET.length)])
      }
    }

  fun sanitize(input: String): String =
    input.uppercase().filter { it in 'A'..'Z' || it in '2'..'9' }.take(CODE_LENGTH)

  fun isValid(code: String): Boolean = validRegex.matches(code)
}

object PvpJsonCodec {
  fun encodeTeam(team: List<PvpPokemonSlot>): String {
    val array = JSONArray()
    team.take(6).forEach { slot ->
      val movesArr = JSONArray()
      slot.moves.take(4).forEach { move ->
        movesArr.put(
          JSONObject().apply {
            put("name", move.name)
            put("type", move.type)
            put("power", move.power)
            put("accuracy", move.accuracy)
            put("maxPp", move.maxPp)
            put("currentPp", move.currentPp)
            put("category", move.category)
            put("priority", move.priority)
            put("inflictedStatus", move.inflictedStatus?.name ?: "")
            put("statusChancePercent", move.statusChancePercent)
            put("neverMisses", move.neverMisses)
            put("healPercent", move.healPercent)
            put("recoilPercent", move.recoilPercent)
            put("drainPercent", move.drainPercent)
            put("selfAttackStageDelta", move.selfAttackStageDelta)
            put("targetAttackStageDelta", move.targetAttackStageDelta)
          }
        )
      }
      array.put(
        JSONObject().apply {
          put("speciesId", slot.speciesId)
          put("speciesName", slot.speciesName)
          put("displayName", slot.displayName)
          put("level", slot.level)
          put("currentHp", slot.currentHp)
          put("maxHp", slot.maxHp)
          put("attack", slot.attack)
          put("defense", slot.defense)
          put("specialAttack", slot.specialAttack)
          put("specialDefense", slot.specialDefense)
          put("speed", slot.speed)
          put("primaryType", slot.primaryType)
          put("secondaryType", slot.secondaryType ?: "")
          put("spriteUrl", slot.spriteUrl)
          put("artworkUrl", slot.artworkUrl)
          put("abilityName", slot.abilityName)
          put("status", slot.status.name)
          put("sleepTurnsRemaining", slot.sleepTurnsRemaining)
          put("attackStage", slot.attackStage)
          put("flashFireBoosted", slot.flashFireBoosted)
          put("moves", movesArr)
        }
      )
    }
    return array.toString()
  }

  fun decodeTeam(raw: String?): List<PvpPokemonSlot> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList(array.length()) {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          val movesArr = obj.optJSONArray("moves") ?: JSONArray()
          val moves =
            buildList(movesArr.length()) {
              for (m in 0 until movesArr.length()) {
                val mObj = movesArr.getJSONObject(m)
                val statusRaw = mObj.optString("inflictedStatus", "")
                val inflicted =
                  statusRaw.takeIf { it.isNotBlank() }?.let { StatusCondition.fromNameOrNone(it) }
                    ?.takeIf { it != StatusCondition.NONE }
                add(
                  PokemonMove(
                    name = mObj.optString("name", "Tackle"),
                    type = mObj.optString("type", "normal"),
                    power = mObj.optInt("power", 40),
                    accuracy = mObj.optInt("accuracy", 100),
                    maxPp = mObj.optInt("maxPp", 20).coerceAtLeast(1),
                    currentPp = mObj.optInt("currentPp", 20).coerceAtLeast(0),
                    category = mObj.optString("category", "Physical"),
                    priority = mObj.optInt("priority", 0),
                    inflictedStatus = inflicted,
                    statusChancePercent = mObj.optInt("statusChancePercent", 0),
                    neverMisses = mObj.optBoolean("neverMisses", false),
                    healPercent = mObj.optInt("healPercent", 0),
                    recoilPercent = mObj.optInt("recoilPercent", 0),
                    drainPercent = mObj.optInt("drainPercent", 0),
                    selfAttackStageDelta = mObj.optInt("selfAttackStageDelta", 0),
                    targetAttackStageDelta = mObj.optInt("targetAttackStageDelta", 0),
                  )
                )
              }
            }
          val secondary = obj.optString("secondaryType", "").takeIf { it.isNotBlank() }
          add(
            PvpPokemonSlot(
              speciesId = obj.optInt("speciesId", 25),
              speciesName = obj.optString("speciesName", "pikachu"),
              displayName = obj.optString("displayName", "Pikachu"),
              level = obj.optInt("level", 5).coerceAtLeast(1),
              currentHp = obj.optInt("currentHp", 20).coerceAtLeast(0),
              maxHp = obj.optInt("maxHp", 20).coerceAtLeast(1),
              attack = obj.optInt("attack", 10).coerceAtLeast(1),
              defense = obj.optInt("defense", 10).coerceAtLeast(1),
              specialAttack = obj.optInt("specialAttack", 10).coerceAtLeast(1),
              specialDefense = obj.optInt("specialDefense", 10).coerceAtLeast(1),
              speed = obj.optInt("speed", 10).coerceAtLeast(1),
              primaryType = obj.optString("primaryType", "normal"),
              secondaryType = secondary,
              spriteUrl = obj.optString("spriteUrl", ""),
              artworkUrl = obj.optString("artworkUrl", ""),
              abilityName = obj.optString("abilityName", ""),
              moves = moves,
              status = StatusCondition.fromNameOrNone(obj.optString("status", "NONE")),
              sleepTurnsRemaining = obj.optInt("sleepTurnsRemaining", 0).coerceAtLeast(0),
              attackStage = obj.optInt("attackStage", 0).coerceIn(-6, 6),
              flashFireBoosted = obj.optBoolean("flashFireBoosted", false),
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  fun encodeSummary(summary: PvpTurnSummary): String {
    val logsArr = JSONArray()
    summary.logs.forEach { logsArr.put(it) }
    return JSONObject().apply {
      put("turn", summary.turn)
      put("damageToHost", summary.damageToHost)
      put("damageToGuest", summary.damageToGuest)
      put("hostCrit", summary.hostCrit)
      put("guestCrit", summary.guestCrit)
      put("hostMoveName", summary.hostMoveName)
      put("guestMoveName", summary.guestMoveName)
      put("hostEffectiveness", summary.hostEffectiveness)
      put("guestEffectiveness", summary.guestEffectiveness)
      put("logs", logsArr)
    }.toString()
  }

  fun decodeSummary(raw: String?): PvpTurnSummary? {
    if (raw.isNullOrBlank()) return null
    return runCatching {
      val obj = JSONObject(raw)
      val logsArr = obj.optJSONArray("logs") ?: JSONArray()
      val logs = buildList(logsArr.length()) {
        for (i in 0 until logsArr.length()) {
          add(logsArr.optString(i, ""))
        }
      }.filter { it.isNotBlank() }
      PvpTurnSummary(
        turn = obj.optInt("turn", 0),
        damageToHost = obj.optInt("damageToHost", 0),
        damageToGuest = obj.optInt("damageToGuest", 0),
        hostCrit = obj.optBoolean("hostCrit", false),
        guestCrit = obj.optBoolean("guestCrit", false),
        hostMoveName = obj.optString("hostMoveName", ""),
        guestMoveName = obj.optString("guestMoveName", ""),
        hostEffectiveness = obj.optString("hostEffectiveness", ""),
        guestEffectiveness = obj.optString("guestEffectiveness", ""),
        logs = logs,
      )
    }.getOrNull()
  }
}
