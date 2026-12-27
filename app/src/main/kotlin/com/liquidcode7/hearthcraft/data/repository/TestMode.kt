package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.servingsFrom
import com.liquidcode7.hearthcraft.data.model.xpFrom
import com.liquidcode7.hearthcraft.worker.Promised
import com.liquidcode7.hearthcraft.worker.enqueueAndWait
import androidx.work.WorkRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.liquidcode7.hearthcraft.worker.EncounterWorker
import com.liquidcode7.hearthcraft.worker.GatheringWorker
import com.liquidcode7.hearthcraft.worker.CookingWorker
import java.util.UUID
import android.content.Context
import androidx.work.WorkManager
import androidx.work.await
import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.dao.GardenBedDao
import com.liquidcode7.hearthcraft.data.db.dao.PipeWeedDao
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.worker.recoveryWorkName
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

private const val TIMES_FASTER = 60             // an hour takes a minute
private const val SHORTEST_MS = 1_000L
private const val LONG_AGO_MS = 30 * 24 * HOUR_MS   // older than anything in the game ages for

/** For trying things out without the wait. It's off until the player turns it on, and it isn't part of the save. */
@Singleton
class TestMode @Inject constructor(
    @ApplicationContext private val context: Context,
    private val garden: GardenBedDao,
    private val pipeWeed: PipeWeedDao,
    private val player: PlayerRepository,
    private val band: BandRepository,
    private val sessions: SessionRepository,
    private val gameData: GameDataRepository,
    private val transactions: Transactions
) {
    private val settings = context.getSharedPreferences("test_mode", Context.MODE_PRIVATE)
    private val _isFast = MutableStateFlow(settings.getBoolean("fast_timers", false))
    val isFast: StateFlow<Boolean> = _isFast.asStateFlow()

    fun setFast(isOn: Boolean) {
        settings.edit().putBoolean("fast_timers", isOn).apply()
        _isFast.value = isOn
    }

    private val work get() = WorkManager.getInstance(context)

    /** How long a timer starting now should run. One that's already going keeps its own time. */
    fun timer(normalMs: Long): Long = timerMs(normalMs, isFast.value)

    /**
     * Ends every wait: batches, the day out, the fight, beds, jars, the cask, and rests.
     * A running job is brought forward, so it still pays out once and the same as it would have.
     */
    suspend fun finishWaiting(now: Long = System.currentTimeMillis()) {
        val resting = band.observeMemberStates().first().filter { it.woundStatus == "wounded" }.map { it.memberId }
        resting.forEach { work.cancelUniqueWork(recoveryWorkName(it)).await() }
        transactions.run {
            garden.getAll().forEach { garden.upsert(it.ripe(now)) }
            pipeWeed.beds().forEach { pipeWeed.saveBed(it.ripe(now)) }
            pipeWeed.jars().forEach { pipeWeed.saveJar(it.aged(now)) }
            if ((player.get()?.caskFilledAt ?: 0) > 0) player.setCask(now - LONG_AGO_MS)
            resting.forEach { band.healWound(it) }
        }
        finishCooking(now)
        finishDayOut(now)
        finishFight(now)
    }

    /** Changes nothing if the job has already run. */
    private suspend fun bringForward(job: WorkRequest) {
        withContext(Dispatchers.IO) { work.updateWork(job).get() }
    }

    private suspend fun finishCooking(now: Long) {
        for (slot in 0..1) {
            val batch = sessions.activeCookingSlot(slot) ?: continue
            val id = UUID.fromString(batch.workRequestId)
            val waiting = work.getWorkInfoByIdFlow(id).first()?.takeUnless { it.state.isFinished }
            val promised = waiting?.let { CookingWorker.promised(it.tags) }
            if (promised == null) {
                replaceBatch(batch, now)
                continue
            }
            transactions.run {
                if (sessions.activeCookingSlot(slot) == batch) sessions.startCookingInSlot(batch.copy(startedAtMs = now - batch.durationMs))
            }
            bringForward(CookingWorker.buildRequest(batch.recipeId, durationMs = 0, slot, promised, id))
        }
    }

    /**
     * For a batch whose job is lost, or started before 0.36 and can't say what it would have been. It comes out Fine.
     * The batch belongs to the new job from here on, so the old one can't pay for it as well.
     */
    private suspend fun replaceBatch(batch: CookingSession, now: Long) {
        val rules = gameData.cooking
        val fine = Promised(Grade.FINE, xpFrom(rules, Grade.FINE, withCare = true), servingsFrom(rules, withCare = true))
        val job = CookingWorker.buildRequest(batch.recipeId, durationMs = 0, batch.id, fine)
        transactions.run {
            if (sessions.activeCookingSlot(batch.id) != batch) return@run
            sessions.startCookingInSlot(batch.copy(startedAtMs = now - batch.durationMs, workRequestId = job.id.toString()))
            work.enqueueAndWait(job)
        }
        work.cancelWorkById(UUID.fromString(batch.workRequestId)).await()
    }

    private suspend fun finishDayOut(now: Long) {
        val outing = sessions.activeGathering()?.takeIf { it.pendingResultJson == null } ?: return
        transactions.run {
            if (sessions.activeGathering() == outing) sessions.startGathering(outing.copy(startedAtMs = now - outing.durationMs))
        }
        bringForward(GatheringWorker.buildRequest(durationMs = 0, UUID.fromString(outing.workRequestId)))
    }

    private suspend fun finishFight(now: Long) {
        val fight = sessions.activeEncounter(player.get()?.chosenBandId ?: return) ?: return
        transactions.run {
            if (sessions.activeEncounter(fight.bandId) == fight) sessions.startEncounter(fight.copy(startedAtMs = now - fight.durationMs))
        }
        bringForward(EncounterWorker.buildRequest(fight.encounterId, fight.bandId, durationMs = 0, UUID.fromString(fight.workRequestId)))
    }
}

internal fun timerMs(normalMs: Long, isFast: Boolean): Long =
    if (isFast) (normalMs / TIMES_FASTER).coerceIn(minOf(SHORTEST_MS, normalMs), normalMs) else normalMs

internal fun GardenBed.ripe(now: Long): GardenBed = if (ingredientId == null) this else copy(readyAt = minOf(readyAt, now))
internal fun LeafBed.ripe(now: Long): LeafBed = if (leafId == null) this else copy(readyAt = minOf(readyAt, now))
internal fun LeafJar.aged(now: Long): LeafJar = copy(filledAt = minOf(filledAt, now - LONG_AGO_MS))
