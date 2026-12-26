package com.liquidcode7.hearthcraft.worker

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
import com.liquidcode7.hearthcraft.data.model.FIND_GRADE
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
import com.liquidcode7.hearthcraft.engine.Outcome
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
    private val gameData: GameDataRepository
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
        val members = band.memberInputsForBand(bandId, emptyMap(), emptyMap(), went, encounter.enemyCategory)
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
                val grimoires = encounter.grimoireDrops
                if (grimoires.isNotEmpty()) {
                    player.discoverGrimoires(grimoires)
                }
                player.addCookingXp(PlayerRepository.XP_COOK_WIN)
                band.grantCombatXp(bandId, xp = 40)
                recordRewards(bandId, money = money, grimoires = grimoires, xp = 40)
                "Mission Complete" to "${encounter.name} — your band has returned."
            }
            "STALEMATE" -> {
                band.grantCombatXp(bandId, xp = 15)
                recordRewards(bandId, money = 0, grimoires = emptyList(), xp = 15)
                "No Result" to "${encounter.name} — the band held but couldn't finish it."
            }
            else -> { // DEFEAT
                val foundGrimoires = player.getFoundGrimoireIds()
                val hohAvailable = gameData.recipes.any { isHealingKnown(it, foundGrimoires) }
                val safetyNetTriggered = applyWounds(result.wounds, hohAvailable, result.grievousWoundTypes)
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
            else -> inventory.addIngredient(report.foundId, FIND_GRADE.ordinal, FIND_SIZE)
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
    private suspend fun applyWounds(woundsByMember: Map<String, Int>, hohAvailable: Boolean, grievousWoundTypes: Map<String, List<String>>): Boolean {
        var safetyNetTriggered = false
        woundsByMember.forEach { (memberId, wounds) ->
            val outcome = resolveWoundOutcome(wounds, hohAvailable) ?: return@forEach
            val woundTypes = if (outcome.grievous) grievousWoundTypes[memberId] ?: emptyList() else emptyList()
            band.woundMember(memberId, outcome.grievous, outcome.durationMs, woundTypes)
            if (!outcome.grievous) {
                scheduleRecovery(memberId, outcome.durationMs)
                if (wounds >= 5) safetyNetTriggered = true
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
            "wound_recovery_$memberId",
            ExistingWorkPolicy.REPLACE,
            WoundRecoveryWorker.buildRequest(memberId, durationMs)
        ).await()
    }

    private suspend fun cancelRecovery(memberId: String) {
        WorkManager.getInstance(applicationContext).cancelUniqueWork("wound_recovery_$memberId").await()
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
            durationMs: Long
        ): OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<EncounterWorker>()
                .setInputData(workDataOf(
                    KEY_ENCOUNTER_ID    to encounterId,
                    KEY_BAND_ID         to bandId
                ))
                .setInitialDelay(durationMs, TimeUnit.MILLISECONDS)
                .build()
    }
}

// Wound recovery durations (master-design.md §6.8). Corrected 05 Jul 2026 — both the
// original 1h/2h/6h design figures and this file's earlier seconds-scale test
// stand-ins were wrong. These are the real production values.
private const val LIGHT_WOUND_MS       = 1_080_000L  // 18 minutes
private const val HEAVY_WOUND_MS       = 1_800_000L  // 30 minutes
// Deliberately harsh, not a soft nudge toward HoH: a real penalty for
// under-provisioning. Starting areas have no HoH recipe available at all, so this
// is the only consequence a new player faces for a 5+ down-count result.
private const val SAFETY_NET_WOUND_MS  = 7_200_000L  // 2 hours

data class WoundOutcome(val grievous: Boolean, val durationMs: Long)

// Pure function extracted from EncounterWorker — testable without Android context.
// Down-count -> severity. Wounds never kill (death-by-combat-wound was removed).
// 5+ wounds is genuinely grievous only if the player has a usable HoH recipe;
// otherwise it's capped at heavy-wounded with a longer safety-net timer so the
// band never gets permanently stuck before HoH content exists.
fun resolveWoundOutcome(wounds: Int, hohAvailable: Boolean): WoundOutcome? = when {
    wounds >= 5 -> if (hohAvailable) WoundOutcome(grievous = true, durationMs = 0L)
                   else WoundOutcome(grievous = false, durationMs = SAFETY_NET_WOUND_MS)
    wounds >= 3 -> WoundOutcome(grievous = false, durationMs = HEAVY_WOUND_MS)
    wounds >= 1 -> WoundOutcome(grievous = false, durationMs = LIGHT_WOUND_MS)
    else        -> null
}
