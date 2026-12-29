package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.worker.EncounterWorker
import java.util.UUID
import javax.inject.Inject

/**
 * Stops a fight and lets it go on. How it ends was settled when they set out, so this only stops the clock.
 *
 * A paused fight has no job, so it waits for as long as the player likes, even with the app closed. It's given an id no
 * job has, so one that was just about to end the fight can't.
 */
class FightPause @Inject constructor(
    private val sessions: SessionRepository,
    private val transactions: Transactions,
    private val jobs: Jobs
) {
    suspend fun pause(bandId: String, now: Long) {
        val oldJob = transactions.run {
            val fight = sessions.activeEncounter(bandId) ?: return@run null
            if (fight.isPaused || now >= fight.startedAtMs + fight.durationMs) return@run null
            sessions.startEncounter(fight.copy(pausedAtMs = now, workRequestId = UUID.randomUUID().toString()))
            fight.workRequestId
        }
        if (oldJob != null) jobs.cancel(oldJob)
    }

    suspend fun goOn(bandId: String, now: Long) = transactions.run {
        val fight = sessions.activeEncounter(bandId)?.takeIf { it.isPaused } ?: return@run
        val fought = fight.pausedAtMs - fight.startedAtMs
        val request = EncounterWorker.buildRequest(fight.encounterId, bandId, fight.durationMs - fought)
        sessions.startEncounter(fight.copy(startedAtMs = now - fought, pausedAtMs = 0, workRequestId = request.id.toString()))
        jobs.queue(request)
    }
}
