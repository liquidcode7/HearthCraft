package com.liquidcode7.hearthcraft.data.repository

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
    private val transactions: Transactions
) {
    private val settings = context.getSharedPreferences("test_mode", Context.MODE_PRIVATE)
    private val _isFast = MutableStateFlow(settings.getBoolean("fast_timers", false))
    val isFast: StateFlow<Boolean> = _isFast.asStateFlow()

    fun setFast(isOn: Boolean) {
        settings.edit().putBoolean("fast_timers", isOn).apply()
        _isFast.value = isOn
    }

    /** How long a timer starting now should run. One that's already going keeps its own time. */
    fun timer(normalMs: Long): Long = timerMs(normalMs, isFast.value)

    /** Ripens every bed, ages the jars and the cask all the way, and gets everyone who's resting up. */
    suspend fun finishWaiting(now: Long = System.currentTimeMillis()) {
        val resting = band.observeMemberStates().first().filter { it.woundStatus == "wounded" }.map { it.memberId }
        resting.forEach { WorkManager.getInstance(context).cancelUniqueWork(recoveryWorkName(it)).await() }
        transactions.run {
            garden.getAll().forEach { garden.upsert(it.ripe(now)) }
            pipeWeed.beds().forEach { pipeWeed.saveBed(it.ripe(now)) }
            pipeWeed.jars().forEach { pipeWeed.saveJar(it.aged(now)) }
            if ((player.get()?.caskFilledAt ?: 0) > 0) player.setCask(now - LONG_AGO_MS)
            resting.forEach { band.healWound(it) }
        }
    }
}

internal fun timerMs(normalMs: Long, isFast: Boolean): Long =
    if (isFast) (normalMs / TIMES_FASTER).coerceIn(minOf(SHORTEST_MS, normalMs), normalMs) else normalMs

internal fun GardenBed.ripe(now: Long): GardenBed = if (ingredientId == null) this else copy(readyAt = minOf(readyAt, now))
internal fun LeafBed.ripe(now: Long): LeafBed = if (leafId == null) this else copy(readyAt = minOf(readyAt, now))
internal fun LeafJar.aged(now: Long): LeafJar = copy(filledAt = minOf(filledAt, now - LONG_AGO_MS))
