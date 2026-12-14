package com.example.domain.battle

import com.example.domain.model.PokemonMove
import kotlin.math.roundToInt

data class PvpTurnResolution(
  val hostTeam: List<PvpPokemonSlot>,
  val guestTeam: List<PvpPokemonSlot>,
  val hostActiveIndex: Int,
  val guestActiveIndex: Int,
  val hostNeedsSwitch: Boolean,
  val guestNeedsSwitch: Boolean,
  val nextTurnNumber: Int,
  val status: PvpBattleStatus,
  val winnerUid: String,
  val battleLog: String,
  val summary: PvpTurnSummary,
)

/**
 * Deterministic, authoritative 1v1 turn resolver executed by the room Host once
 * both Host and Guest actions are submitted. Reuses the game's canonical
 * [DamageCalculator], [TypeEffectivenessCalculator], [AccuracyCalculator],
 * [StatusEffectEngine], [AbilityEffectEngine], and [TurnOrderResolver].
 */
class PvpBattleResolver(
  private val random: BattleRandom = DefaultBattleRandom,
  private val rules: BattleRulesConfig = BattleRulesConfig(),
) {
  private val struggleMove =
    PokemonMove(
      name = "Struggle",
      type = "normal",
      power = 50,
      accuracy = 100,
      maxPp = 1,
      currentPp = 1,
      category = "Physical",
      neverMisses = true,
      recoilPercent = 25,
    )

  fun resolveTurn(
    room: PvpBattleRoom,
    hostAction: PvpAction,
    guestAction: PvpAction,
  ): PvpTurnResolution {
    val hostTeam = room.hostTeam.toMutableList()
    val guestTeam = room.guestTeam.toMutableList()
    var hostIdx = room.hostActiveIndex.coerceIn(0, (hostTeam.size - 1).coerceAtLeast(0))
    var guestIdx = room.guestActiveIndex.coerceIn(0, (guestTeam.size - 1).coerceAtLeast(0))
    val logs = mutableListOf<String>()

    var damageToHost = 0
    var damageToGuest = 0
    var hostCrit = false
    var guestCrit = false
    var hostMoveName = ""
    var guestMoveName = ""
    var hostEffectiveness = ""
    var guestEffectiveness = ""

    val hostActive = hostTeam.getOrNull(hostIdx)
    val guestActive = guestTeam.getOrNull(guestIdx)
    if (hostActive == null || guestActive == null) {
      return PvpTurnResolution(
        hostTeam = hostTeam,
        guestTeam = guestTeam,
        hostActiveIndex = hostIdx,
        guestActiveIndex = guestIdx,
        hostNeedsSwitch = false,
        guestNeedsSwitch = false,
        nextTurnNumber = room.turnNumber,
        status = PvpBattleStatus.FINISHED,
        winnerUid = if (hostActive != null) room.hostUid else room.guestUid,
        battleLog = "Battle ended due to invalid team state.",
        summary = PvpTurnSummary(turn = room.turnNumber),
      )
    }

    val order =
      TurnOrderResolver.resolve(
        playerAction = hostAction.toBattleAction(),
        playerMoves = hostActive.moves,
        playerSpeed = hostActive.speed,
        playerStatus = hostActive.status,
        playerAbility = hostActive.abilityName,
        enemyAction = guestAction.toBattleAction(),
        enemyMoves = guestActive.moves,
        enemySpeed = guestActive.speed,
        enemyStatus = guestActive.status,
        enemyAbility = guestActive.abilityName,
        random = random,
      )

    val sequence =
      if (order == TurnOrder.PLAYER_FIRST) {
        listOf(true to hostAction, false to guestAction)
      } else {
        listOf(false to guestAction, true to hostAction)
      }

    for ((isHostActing, action) in sequence) {
      val actorTeam = if (isHostActing) hostTeam else guestTeam
      val defenderTeam = if (isHostActing) guestTeam else hostTeam
      val actorIdx = if (isHostActing) hostIdx else guestIdx
      val defenderIdx = if (isHostActing) guestIdx else hostIdx
      val actorTrainerName = if (isHostActing) room.hostName else room.guestName

      val actor = actorTeam.getOrNull(actorIdx) ?: continue
      val defender = defenderTeam.getOrNull(defenderIdx) ?: continue

      when (action) {
        is PvpAction.SwitchPokemon -> {
          val targetIdx = action.teamIndex
          val replacement = actorTeam.getOrNull(targetIdx)
          if (targetIdx != actorIdx && replacement != null && !replacement.isFainted) {
            // Reset volatile attack stage on switch-out
            actorTeam[actorIdx] = actor.copy(attackStage = 0, flashFireBoosted = false)
            if (isHostActing) hostIdx = targetIdx else guestIdx = targetIdx
            logs.add("$actorTrainerName switched out ${actor.displayName} for ${replacement.displayName}!")
            val enter =
              AbilityEffectEngine.onCombatantEnter(
                combatantName = replacement.displayName,
                abilityName = replacement.abilityName,
                targetCurrentAttackStage = defender.attackStage,
                targetAbilityName = defender.abilityName,
              )
            if (enter.targetAttackStageDelta != 0 && !defender.isFainted) {
              defenderTeam[defenderIdx] =
                defender.copy(
                  attackStage = (defender.attackStage + enter.targetAttackStageDelta).coerceIn(-6, 6)
                )
            }
            enter.logMessage?.let { logs.add(it) }
          }
        }

        is PvpAction.UseMove,
        PvpAction.Struggle -> {
          if (actor.isFainted || defender.isFainted) continue

          val isStruggle =
            action is PvpAction.Struggle ||
              !actor.hasUsableMove ||
              (action is PvpAction.UseMove &&
                AccuracyCalculator.validateMoveSelection(actor.moves, action.moveIndex) is MoveValidationResult.Invalid)

          val moveIndex = if (action is PvpAction.UseMove) action.moveIndex else -1
          val move = if (isStruggle) struggleMove else actor.moves[moveIndex]

          if (isHostActing) hostMoveName = move.name else guestMoveName = move.name

          val statusCheck =
            StatusEffectEngine.evaluateTurnAction(
              combatantName = actor.displayName,
              status = actor.status,
              sleepTurnsRemaining = actor.sleepTurnsRemaining,
              moveType = move.type,
              random = random,
            )
          var updatedActor =
            actor.copy(
              status = statusCheck.updatedStatus,
              sleepTurnsRemaining = statusCheck.updatedSleepTurns,
            )
          statusCheck.logMessage?.let { logs.add(it) }

          if (!statusCheck.canAct) {
            actorTeam[actorIdx] = updatedActor
            continue
          }

          if (!isStruggle && moveIndex in updatedActor.moves.indices) {
            updatedActor = updatedActor.copy(moves = AccuracyCalculator.consumePp(updatedActor.moves, moveIndex))
          }

          logs.add("${updatedActor.displayName} used ${move.name}!")

          val hits =
            AccuracyCalculator.doesMoveHit(
              move = move,
              attackerAbility = updatedActor.abilityName,
              random = random,
            )
          if (!hits) {
            logs.add("${updatedActor.displayName}'s attack missed!")
            actorTeam[actorIdx] = updatedActor
            continue
          }

          var updatedDefender = defender
          val category = MoveCategory.fromString(move.category)

          if (category != MoveCategory.STATUS && move.power > 0) {
            val dmgResult =
              DamageCalculator.calculate(
                attacker = updatedActor.toCombatant(),
                defender = updatedDefender.toCombatant(),
                move = move,
                random = random,
                rules = rules,
              )

            if (dmgResult.isImmune) {
              if (dmgResult.absorbedByAbilityHeal > 0) {
                val healedHp =
                  (updatedDefender.currentHp + dmgResult.absorbedByAbilityHeal)
                    .coerceAtMost(updatedDefender.maxHp)
                updatedDefender = updatedDefender.copy(currentHp = healedHp)
              }
              if (dmgResult.activateFlashFire) {
                updatedDefender = updatedDefender.copy(flashFireBoosted = true)
              }
              val msg = dmgResult.abilityNote ?: "It doesn't affect ${updatedDefender.displayName}..."
              logs.add(msg)
              if (isHostActing) hostEffectiveness = "No effect" else guestEffectiveness = "No effect"
            } else {
              val actualDmg = dmgResult.damage.coerceAtMost(updatedDefender.currentHp)
              updatedDefender = updatedDefender.copy(currentHp = (updatedDefender.currentHp - actualDmg).coerceAtLeast(0))

              if (isHostActing) {
                damageToGuest += actualDmg
                if (dmgResult.isCriticalHit) hostCrit = true
              } else {
                damageToHost += actualDmg
                if (dmgResult.isCriticalHit) guestCrit = true
              }

              if (dmgResult.isCriticalHit) {
                logs.add("A critical hit!")
              }
              TypeEffectivenessCalculator.describeEffectiveness(dmgResult.effectivenessMultiplier)?.let { eff ->
                logs.add(eff)
                val shortLabel =
                  when {
                    dmgResult.effectivenessMultiplier >= 1.75f -> "Super effective!"
                    dmgResult.effectivenessMultiplier <= 0.6f -> "Not very effective"
                    else -> ""
                  }
                if (isHostActing) hostEffectiveness = shortLabel else guestEffectiveness = shortLabel
              }
              dmgResult.abilityNote?.let { logs.add(it) }

              // Drain healing
              if (move.drainPercent > 0 && actualDmg > 0 && !updatedActor.isFainted) {
                val drainHeal = ((actualDmg * move.drainPercent) / 100f).roundToInt().coerceAtLeast(1)
                updatedActor =
                  updatedActor.copy(
                    currentHp = (updatedActor.currentHp + drainHeal).coerceAtMost(updatedActor.maxHp)
                  )
                logs.add("${updatedActor.displayName} drained $drainHeal HP!")
              }

              // Recoil damage
              if (move.recoilPercent > 0 && actualDmg > 0 && !updatedActor.isFainted) {
                val recoil =
                  if (isStruggle) {
                    (updatedActor.maxHp / 4).coerceAtLeast(1)
                  } else {
                    ((actualDmg * move.recoilPercent) / 100f).roundToInt().coerceAtLeast(1)
                  }
                updatedActor = updatedActor.copy(currentHp = (updatedActor.currentHp - recoil).coerceAtLeast(0))
                if (isHostActing) damageToHost += recoil else damageToGuest += recoil
                logs.add("${updatedActor.displayName} was hurt by recoil! (-$recoil HP)")
              }

              // Secondary status condition
              if (!updatedDefender.isFainted && move.inflictedStatus != null && move.statusChancePercent > 0) {
                val applied =
                  StatusEffectEngine.tryInflictStatus(
                    status = move.inflictedStatus,
                    targetPrimaryType = updatedDefender.primaryType,
                    targetSecondaryType = updatedDefender.secondaryType,
                    currentStatus = updatedDefender.status,
                    chancePercent = move.statusChancePercent,
                    defenderAbility = updatedDefender.abilityName,
                    fromSecondaryEffect = true,
                    random = random,
                  )
                if (applied.applied) {
                  updatedDefender =
                    updatedDefender.copy(
                      status = applied.status,
                      sleepTurnsRemaining = applied.initialSleepTurns,
                    )
                  logs.add("${updatedDefender.displayName} became ${applied.status.displayName.lowercase()}!")
                }
              }
            }
          } else {
            // Status / self-heal / stat stage move
            if (move.healPercent > 0) {
              val healAmt = ((updatedActor.maxHp * move.healPercent) / 100f).roundToInt().coerceAtLeast(1)
              updatedActor =
                updatedActor.copy(
                  currentHp = (updatedActor.currentHp + healAmt).coerceAtMost(updatedActor.maxHp)
                )
              logs.add("${updatedActor.displayName} restored $healAmt HP!")
            }
            if (move.selfAttackStageDelta != 0) {
              val nextStage = (updatedActor.attackStage + move.selfAttackStageDelta).coerceIn(-6, 6)
              updatedActor = updatedActor.copy(attackStage = nextStage)
              val dir = if (move.selfAttackStageDelta > 0) "rose" else "fell"
              logs.add("${updatedActor.displayName}'s Attack $dir!")
            }
            if (move.targetAttackStageDelta != 0 && !updatedDefender.isFainted) {
              val nextStage = (updatedDefender.attackStage + move.targetAttackStageDelta).coerceIn(-6, 6)
              updatedDefender = updatedDefender.copy(attackStage = nextStage)
              val dir = if (move.targetAttackStageDelta > 0) "rose" else "fell"
              logs.add("${updatedDefender.displayName}'s Attack $dir!")
            }
            if (move.inflictedStatus != null && !updatedDefender.isFainted) {
              val chance = if (move.statusChancePercent > 0) move.statusChancePercent else 100
              val applied =
                StatusEffectEngine.tryInflictStatus(
                  status = move.inflictedStatus,
                  targetPrimaryType = updatedDefender.primaryType,
                  targetSecondaryType = updatedDefender.secondaryType,
                  currentStatus = updatedDefender.status,
                  chancePercent = chance,
                  defenderAbility = updatedDefender.abilityName,
                  fromSecondaryEffect = false,
                  random = random,
                )
              if (applied.applied) {
                updatedDefender =
                  updatedDefender.copy(
                    status = applied.status,
                    sleepTurnsRemaining = applied.initialSleepTurns,
                  )
                logs.add("${updatedDefender.displayName} became ${applied.status.displayName.lowercase()}!")
              } else {
                logs.add("It had no effect on ${updatedDefender.displayName}...")
              }
            }
          }

          actorTeam[actorIdx] = updatedActor
          defenderTeam[defenderIdx] = updatedDefender

          if (updatedDefender.isFainted) {
            logs.add("${updatedDefender.displayName} fainted!")
          }
          if (updatedActor.isFainted) {
            logs.add("${updatedActor.displayName} fainted!")
          }
        }
      }
    }

    // End-of-turn residual status effects (burn / poison)
    val hostPost = hostTeam.getOrNull(hostIdx)
    if (hostPost != null && !hostPost.isFainted) {
      val eot =
        StatusEffectEngine.applyEndOfTurnResidual(
          combatantName = hostPost.displayName,
          currentHp = hostPost.currentHp,
          maxHp = hostPost.maxHp,
          status = hostPost.status,
          abilityName = hostPost.abilityName,
          random = random,
        )
      if (eot.residualDamage > 0 || eot.updatedStatus != hostPost.status) {
        hostTeam[hostIdx] = hostPost.copy(currentHp = eot.newHp, status = eot.updatedStatus)
        damageToHost += eot.residualDamage
        logs.addAll(eot.logMessages)
        if (eot.newHp <= 0) logs.add("${hostPost.displayName} fainted!")
      }
    }

    val guestPost = guestTeam.getOrNull(guestIdx)
    if (guestPost != null && !guestPost.isFainted) {
      val eot =
        StatusEffectEngine.applyEndOfTurnResidual(
          combatantName = guestPost.displayName,
          currentHp = guestPost.currentHp,
          maxHp = guestPost.maxHp,
          status = guestPost.status,
          abilityName = guestPost.abilityName,
          random = random,
        )
      if (eot.residualDamage > 0 || eot.updatedStatus != guestPost.status) {
        guestTeam[guestIdx] = guestPost.copy(currentHp = eot.newHp, status = eot.updatedStatus)
        damageToGuest += eot.residualDamage
        logs.addAll(eot.logMessages)
        if (eot.newHp <= 0) logs.add("${guestPost.displayName} fainted!")
      }
    }

    val hostHasAlive = hostTeam.any { !it.isFainted }
    val guestHasAlive = guestTeam.any { !it.isFainted }

    val (nextStatus, winnerUid) =
      when {
        !guestHasAlive && hostHasAlive -> {
          logs.add("${room.hostName} wins the PvP battle!")
          PvpBattleStatus.FINISHED to room.hostUid
        }
        !hostHasAlive && guestHasAlive -> {
          logs.add("${room.guestName} wins the PvP battle!")
          PvpBattleStatus.FINISHED to room.guestUid
        }
        !hostHasAlive && !guestHasAlive -> {
          // Double KO: faster mover who acted first wins the tiebreak
          val tieWinner =
            if (order == TurnOrder.PLAYER_FIRST) room.hostUid else room.guestUid
          val tieWinnerName =
            if (tieWinner == room.hostUid) room.hostName else room.guestName
          logs.add("Double KO! $tieWinnerName wins the tiebreaker!")
          PvpBattleStatus.FINISHED to tieWinner
        }
        else -> PvpBattleStatus.ACTIVE to ""
      }

    val hostNeedsSwitch =
      nextStatus == PvpBattleStatus.ACTIVE && hostTeam[hostIdx].isFainted && hostHasAlive
    val guestNeedsSwitch =
      nextStatus == PvpBattleStatus.ACTIVE && guestTeam[guestIdx].isFainted && guestHasAlive

    val summary =
      PvpTurnSummary(
        turn = room.turnNumber,
        damageToHost = damageToHost,
        damageToGuest = damageToGuest,
        hostCrit = hostCrit,
        guestCrit = guestCrit,
        hostMoveName = hostMoveName,
        guestMoveName = guestMoveName,
        hostEffectiveness = hostEffectiveness,
        guestEffectiveness = guestEffectiveness,
        logs = logs,
      )

    val headlineLog = logs.joinToString("\n").take(8000).ifBlank { "Turn ${room.turnNumber} complete." }

    return PvpTurnResolution(
      hostTeam = hostTeam,
      guestTeam = guestTeam,
      hostActiveIndex = hostIdx,
      guestActiveIndex = guestIdx,
      hostNeedsSwitch = hostNeedsSwitch,
      guestNeedsSwitch = guestNeedsSwitch,
      nextTurnNumber = (room.turnNumber + 1).coerceAtMost(500),
      status = nextStatus,
      winnerUid = winnerUid,
      battleLog = headlineLog,
      summary = summary,
    )
  }

  private fun PvpAction.toBattleAction(): BattleAction =
    when (this) {
      is PvpAction.UseMove -> BattleAction.UseMove(moveIndex)
      PvpAction.Struggle -> BattleAction.UseMove(-1)
      is PvpAction.SwitchPokemon -> BattleAction.SwitchPokemon(teamIndex)
    }
}
