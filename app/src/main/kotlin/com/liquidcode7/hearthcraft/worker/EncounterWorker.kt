package com.liquidcode7.hearthcraft.worker

import com.liquidcode7.hearthcraft.data.repository.ErrandRepository
import java.util.UUID
import com.liquidcode7.hearthcraft.data.repository.TestMode
import com.liquidcode7.hearthcraft.engine.Outcome
import com.liquidcode7.hearthcraft.engine.GRIEVOUS_WOUNDS
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.await
import androidx.work.workDataOf
import com.liquidcode7.hearthcraft.HearthCraftApp
import com.liquidcode7.hearthcraft.MainActivity
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.FIND_SIZE
import com.liquidcode7.hearthcraft.data.repository.BandRepository
import com.liquidcode7.hearthcraft.data.repository.CombatRepository
import com.liquidcode7.hearthcraft.data.repository.EncounterRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.model.firstBearer
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import com.liquidcode7.hearthcraft.data.repository.isHealingKnown
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit
import kotlin.random.Random

@HiltWorker
class EncounterWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val encounters: EncounterRepository,
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val sessions: SessionRepository,
    private val band: BandRepository,
    private val combatRepo: CombatRepository,
    private val errands: ErrandRepository,
    private val gameData: GameDataRepository,
    private val testMode: TestMode
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val encounterId = inputData.getString(KEY_ENCOUNTER_ID) ?: return Result.failure()
        val bandId      = inputData.getString(KEY_BAND_ID) ?: return Result.failure()
        val encounter   = encounters.get(encounterId) ?: return Result.failure()

        val result = fightResult(bandId, encounter) ?: return Result.failure()

        // Told to the player only after everything is saved.
        var news: Pair<String, String>? = null
        sessions.finishEncounter(bandId, id.toString()) {
            news = applyOutcome(bandId, encounter, result)
            // Recovery buffs fire once, on the first mission after treatment, whatever the outcome.
            band.consumeRecoveryBuffs(result.wounds.keys)
        }
        news?.let { (title, text) -> notify(title, text) }
        return Result.success()
    }

    private data class FightResult(
        val outcome: String,
        val wounds: Map<String, Int>,
        val grievousWoundTypes: Map<String, List<String>>
    )

    private suspend fun fightResult(bandId: String, encounter: Encounter): FightResult? {
        val report = combatRepo.get(bandId)
        if (report != null && encounter.grievousWoundSpecs.isEmpty()) {
            return FightResult(report.outcome, parseWounds(report.woundsJson), emptyMap())
        }
        // Either there's no report (work queued by an old version), or it's missing the grievous
        // wound types, which aren't saved. Both mean running the fight again. With a report,
        // the seed is fixed so a repeat gives the same wound types, and the report still
        // decides the outcome.
        val stage = encounter.stages.firstOrNull()
        // The report lists everyone who went. Someone at home may have recovered since.
        val went = report?.let { parseWounds(it.woundsJson).keys } ?: band.aliveMemberIds(bandId).toSet()
        val members = band.memberInputsForBand(bandId, emptyMap(), went, encounter.enemyCategory)
        val rerun = if (stage == null || members.isEmpty()) null else EncounterEngine.resolve(
            stage, members,
            seed = report?.encounterId?.hashCode()?.toLong() ?: Random.nextLong(),
            grievousWoundSpecs = encounter.grievousWoundSpecs
        )
        if (report != null) {
            return FightResult(report.outcome, parseWounds(report.woundsJson), rerun?.grievousWoundTypes ?: emptyMap())
        }
        return rerun?.let { FightResult(it.outcome.name, it.woundsByMember, it.grievousWoundTypes) }
    }

    /** Pays or wounds the band, and returns the notification to show. */
    private suspend fun applyOutcome(bandId: String, encounter: Encounter, result: FightResult): Pair<String, String> =
        when (result.outcome) {
            "VICTORY" -> {
                val multiplier = encounter.rewardMultiplier
                val money = (encounter.rewardMoneyMin..encounter.rewardMoneyMax).random() * multiplier
                player.addMoney(money)
                bringHomeFind(bandId)
                errands.won(encounter.id, gameData.errands, gameData.land, gameData.inns.first().visitsToTrust)
                val grimoires = encounter.grimoireDrops
                if (grimoires.isNotEmpty()) {
                    player.discoverGrimoires(grimoires)
                }
                band.grantCombatXp(bandId, xp = WIN_XP)
                recordRewards(bandId, money = money, grimoires = grimoires, xp = WIN_XP)
                sendToRest(result, hohAvailable = false)
                "Mission Complete" to "${encounter.name} — your band has returned."
            }
            "STALEMATE" -> {
                band.grantCombatXp(bandId, xp = 15)
                recordRewards(bandId, money = 0, grimoires = emptyList(), xp = 15)
                sendToRest(result, hohAvailable = false)
                "No Result" to "${encounter.name} — the band held but couldn't finish it."
            }
            else -> { // DEFEAT
                val foundGrimoires = player.getFoundGrimoireIds()
                val hohAvailable = gameData.recipes.any { isHealingKnown(it, foundGrimoires) }
                val safetyNetTriggered = sendToRest(result, hohAvailable)
                "Mission Failed" to if (safetyNetTriggered) {
                    "${encounter.name} — the band was nearly overwhelmed. Without a healer's " +
                        "true craft, they pulled back to recover. It will be a long recovery."
                } else {
                    "${encounter.name} — your band did not prevail."
                }
            }
        }

    private suspend fun bringHomeFind(bandId: String) {
        val report = combatRepo.get(bandId) ?: return
        gameData.relics.find { it.id == report.foundRelicId }?.let { relic ->
            player.addRelic(relic.id, firstBearer(relic, band.membersOf(bandId)))
        }
        when {
            report.foundId.isEmpty() -> return
            report.foundCutting -> player.addCutting(report.foundId)
            else -> inventory.addIngredient(report.foundId, FIND_SIZE)
        }
    }

    private suspend fun recordRewards(
        bandId: String,
        money: Int,
        grimoires: List<String>,
        xp: Int
    ) {
        val existing = combatRepo.get(bandId) ?: return
        combatRepo.save(existing.copy(
            moneyGranted = money,
            grimoireIdsGrantedJson = grimoires.joinToString(","),
            xpGranted = xp
        ))
    }

    private fun parseWounds(json: String): Map<String, Int> =
        json.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) parts[0] to (parts[1].toIntOrNull() ?: 0) else null
        }.toMap()

    // Returns true if the HoH-availability safety net downgraded any member's wound this call.
    private suspend fun sendToRest(result: FightResult, hohAvailable: Boolean): Boolean {
        var safetyNetTriggered = false
        result.wounds.forEach { (memberId, wounds) ->
            val outcome = restAfter(result.outcome, wounds, hohAvailable) ?: return@forEach
            val woundTypes = if (outcome.grievous) result.grievousWoundTypes[memberId] ?: emptyList() else emptyList()
            val restMs = testMode.timer(outcome.durationMs)
            band.woundMember(memberId, outcome.grievous, restMs, woundTypes)
            if (!outcome.grievous) {
                scheduleRecovery(memberId, restMs)
                if (outcome.durationMs == SAFETY_NET_WOUND_MS) safetyNetTriggered = true
            } else {
                // A genuinely grievous wound requires HoH treatment, not a timer. If this
                // member already had a recovery worker pending from an earlier lighter
                // wound, it must be cancelled here — otherwise that stale timer would still
                // fire on its original schedule and silently auto-heal a grievously wounded
                // member with no HoH treatment ever having happened.
                cancelRecovery(memberId)
            }
        }
        return safetyNetTriggered
    }

    // Both of these wait until Android has stored the change. They run inside the payout's
    // transaction, so the fight can't be marked as paid while a recovery timer is still
    // unsaved. Otherwise the app dying in between would leave someone wounded for good.
    private suspend fun scheduleRecovery(memberId: String, durationMs: Long) {
        WorkManager.getInstance(applicationContext).enqueueUniqueWork(
            recoveryWorkName(memberId),
            ExistingWorkPolicy.REPLACE,
            WoundRecoveryWorker.buildRequest(memberId, durationMs)
        ).await()
    }

    private suspend fun cancelRecovery(memberId: String) {
        WorkManager.getInstance(applicationContext).cancelUniqueWork(recoveryWorkName(memberId)).await()
    }

    private fun notify(title: String, text: String) {
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pending = PendingIntent.getActivity(
            applicationContext, NOTIFICATION_ID, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(applicationContext, HearthCraftApp.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {}
    }

    companion object {
        const val KEY_ENCOUNTER_ID    = "encounterId"
        const val KEY_BAND_ID         = "bandId"
        const val NOTIFICATION_ID     = 3

        fun buildRequest(
            encounterId: String,
            bandId: String,
            durationMs: Long,
            id: UUID = UUID.randomUUID()
        ): OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<EncounterWorker>()
                .setId(id)
                .setInputData(workDataOf(
                    KEY_ENCOUNTER_ID    to encounterId,
                    KEY_BAND_ID         to bandId
                ))
                .setInitialDelay(durationMs, TimeUnit.MILLISECONDS)
                .build()
    }
}

internal const val WIN_XP             = 30          // keeps the Wolf-Master a few days off, now that there's more food to fight on
private const val WOUND_REST_MS       = 600_000L    // 10 minutes
private const val LOST_REST_MS        = 1_800_000L  // 30 minutes
// Deliberately harsh. Until the player has a remedy, it's the only price for someone falling this often.
private const val SAFETY_NET_WOUND_MS = 7_200_000L  // 2 hours

data class WoundOutcome(val grievous: Boolean, val durationMs: Long)

/**
 * How long someone rests after a fight, or null if they don't have to. Nobody ever dies.
 * Any wound means resting, even after a win. Lose, and everyone rests, for longer.
 * Someone out for good in a fight that was lost needs a remedy, once the player can make one.
 */
fun restAfter(outcome: String, wounds: Int, hohAvailable: Boolean): WoundOutcome? = when {
    outcome != Outcome.DEFEAT.name -> if (wounds > 0) WoundOutcome(grievous = false, durationMs = WOUND_REST_MS) else null
    wounds < GRIEVOUS_WOUNDS       -> WoundOutcome(grievous = false, durationMs = LOST_REST_MS)
    hohAvailable                   -> WoundOutcome(grievous = true, durationMs = 0L)
    else                           -> WoundOutcome(grievous = false, durationMs = SAFETY_NET_WOUND_MS)
}
