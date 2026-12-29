package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.COOKING_PLACES
import com.liquidcode7.hearthcraft.data.db.BandMemberState
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.servingsFrom
import com.liquidcode7.hearthcraft.data.model.xpFrom
import com.liquidcode7.hearthcraft.worker.CookingWorker
import com.liquidcode7.hearthcraft.worker.EncounterWorker
import com.liquidcode7.hearthcraft.worker.GatheringWorker
import com.liquidcode7.hearthcraft.worker.HohCookingWorker
import com.liquidcode7.hearthcraft.worker.Promised
import com.liquidcode7.hearthcraft.worker.REMEDY_GRADE
import javax.inject.Inject

/**
 * Gives a new job to anything whose old one is gone.
 *
 * The game and its jobs are saved in two files. When the phone loses power, either one can lose its last few
 * seconds. If only the job is lost, nothing would ever end the wait. Each new job takes over the session, so
 * the old one can't pay for it as well.
 */
class LostTimers @Inject constructor(
    private val sessions: SessionRepository,
    private val transactions: Transactions,
    private val jobs: Jobs
) {
    suspend fun restartCooking(rules: Cooking, now: Long) {
        for (slot in 0 until COOKING_PLACES) {
            val batch = sessions.activeCookingSlot(slot) ?: continue
            val job = jobs.find(batch.workRequestId)
            if (job?.isOver == false) continue
            val promised = job?.let { CookingWorker.promised(it.tags) } ?: fineBatch(rules)
            replaceBatch(batch, batch.startedAtMs, waitLeft(batch.startedAtMs, batch.durationMs, now), promised)
        }
    }

    /** Does nothing if the batch has changed since it was read. */
    suspend fun replaceBatch(batch: CookingSession, startedAt: Long, wait: Long, promised: Promised) {
        val request = CookingWorker.buildRequest(batch.recipeId, wait, batch.id, promised)
        transactions.run {
            if (sessions.activeCookingSlot(batch.id) != batch) return@run
            sessions.startCookingInSlot(batch.copy(startedAtMs = startedAt, workRequestId = request.id.toString()))
            jobs.queue(request)
        }
        jobs.cancel(batch.workRequestId)
    }

    suspend fun restartDayOut(now: Long) {
        val outing = sessions.activeGathering()?.takeIf { it.pendingResultJson == null } ?: return
        if (!isLost(outing.workRequestId)) return
        val request = GatheringWorker.buildRequest(waitLeft(outing.startedAtMs, outing.durationMs, now))
        transactions.run {
            if (sessions.activeGathering() != outing) return@run
            sessions.startGathering(outing.copy(workRequestId = request.id.toString()))
            jobs.queue(request)
        }
    }

    suspend fun restartFight(bandId: String, now: Long) {
        val fight = sessions.activeEncounter(bandId) ?: return
        if (fight.isPaused || !isLost(fight.workRequestId)) return     // a paused one has no job until it goes on
        val request = EncounterWorker.buildRequest(fight.encounterId, bandId, waitLeft(fight.startedAtMs, fight.durationMs, now))
        transactions.run {
            if (sessions.activeEncounter(bandId) != fight) return@run
            sessions.startEncounter(fight.copy(workRequestId = request.id.toString()))
            jobs.queue(request)
        }
    }

    suspend fun restartPoultice(now: Long) {
        val brew = sessions.activeHohCookingSession() ?: return
        if (!isLost(brew.workRequestId)) return
        val request = HohCookingWorker.buildRequest(brew.recipeId, waitLeft(brew.startedAtMs, brew.durationMs, now), REMEDY_GRADE.ordinal)
        transactions.run {
            if (sessions.activeHohCookingSession() != brew) return@run
            sessions.startHohCooking(brew.copy(workRequestId = request.id.toString()))
            jobs.queue(request)
        }
    }

    suspend fun restartRests(members: List<BandMemberState>, now: Long) {
        members.filter { it.woundStatus == "wounded" }
            .forEach { jobs.queueRestIfMissing(it.memberId, waitLeft(it.woundedSinceMs, it.woundedDurationMs, now)) }
        members.filter { it.woundStatus == "grievously_wounded" && it.hohTimerStartMs > 0 }
            .forEach { jobs.queueTreatmentIfMissing(it.memberId, waitLeft(it.hohTimerStartMs, it.hohTimerDurationMs, now)) }
    }

    private suspend fun isLost(workId: String): Boolean = jobs.find(workId)?.isOver != false
}

private fun waitLeft(startedAt: Long, durationMs: Long, now: Long): Long = (startedAt + durationMs - now).coerceAtLeast(0)

/** For a batch that can't say what it would have been. */
internal fun fineBatch(rules: Cooking) =
    Promised(Grade.FINE, xpFrom(rules, Grade.FINE, withCare = true), servingsFrom(rules, withCare = true))
