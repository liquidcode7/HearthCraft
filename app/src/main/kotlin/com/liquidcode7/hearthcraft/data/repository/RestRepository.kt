package com.liquidcode7.hearthcraft.data.repository

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import androidx.work.await
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.engine.Outcome
import com.liquidcode7.hearthcraft.worker.SAFETY_NET_WOUND_MS
import com.liquidcode7.hearthcraft.worker.WoundRecoveryWorker
import com.liquidcode7.hearthcraft.worker.recoveryWorkName
import com.liquidcode7.hearthcraft.worker.restAfter
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private const val PLAIN_WOUND = "physical"     // for someone hurt in an earlier fight of the trip, whose report is gone

/** Everyone coming home, and resting if they have to. */
@Singleton
class RestRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val band: BandRepository,
    private val player: PlayerRepository,
    private val sessions: SessionRepository,
    private val testMode: TestMode,
    private val transactions: Transactions
) {
    /**
     * Rests everyone in [wounds], as [outcome] says they should. Returns true if someone who would have needed a remedy
     * gets a long rest instead, because the player can't make one yet.
     */
    suspend fun sendToRest(outcome: String, wounds: Map<String, Int>, woundTypes: Map<String, List<String>>, hohAvailable: Boolean): Boolean {
        var safetyNetTriggered = false
        wounds.forEach { (memberId, count) ->
            val rest = restAfter(outcome, count, hohAvailable) ?: return@forEach
            val restMs = testMode.timer(rest.durationMs)
            band.woundMember(memberId, rest.grievous, restMs, if (rest.grievous) woundTypes[memberId] ?: listOf(PLAIN_WOUND) else emptyList())
            if (!rest.grievous) {
                scheduleRecovery(memberId, restMs)
                if (rest.durationMs == SAFETY_NET_WOUND_MS) safetyNetTriggered = true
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

    /** Turns back at a campfire. Nothing is lost but the trip, and the wounded rest. */
    suspend fun goHome() = transactions.run {
        val saved = player.get() ?: return@run
        val trip = saved.home.trip ?: return@run
        if (sessions.activeEncounter(saved.chosenBandId) != null) return@run
        player.changeHome { it.copy(trip = null) }
        sendToRest(Outcome.VICTORY.name, trip.conditions.mapValues { it.value.wounds }, emptyMap(), hohAvailable = false)
    }

    // Both of these wait until Android has stored the change. They run inside the payout's
    // transaction, so the fight can't be marked as paid while a recovery timer is still
    // unsaved. Otherwise the app dying in between would leave someone wounded for good.
    private suspend fun scheduleRecovery(memberId: String, durationMs: Long) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            recoveryWorkName(memberId),
            ExistingWorkPolicy.REPLACE,
            WoundRecoveryWorker.buildRequest(memberId, durationMs)
        ).await()
    }

    private suspend fun cancelRecovery(memberId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(recoveryWorkName(memberId)).await()
    }
}
