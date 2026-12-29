package com.liquidcode7.hearthcraft.data.repository

import androidx.work.WorkRequest
import com.liquidcode7.hearthcraft.data.db.EncounterSession
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

private const val BAND = "company"
private const val STARTED = 100_000L
private const val LENGTH = 60_000L

class FightPauseTest {
    private val store = InMemoryStore()
    private val jobs = object : Jobs {
        var queued = emptyList<WorkRequest>()
        var cancelled = emptyList<String>()
        override suspend fun find(workId: String): Job? = null
        override suspend fun queue(request: WorkRequest) { queued = queued + request }
        override suspend fun cancel(workId: String) { cancelled = cancelled + workId }
        override suspend fun queueRestIfMissing(memberId: String, waitMs: Long) {}
        override suspend fun queueTreatmentIfMissing(memberId: String, waitMs: Long) {}
    }
    private val pause = FightPause(store.sessions, store.transactions, jobs)
    private val job = UUID.randomUUID().toString()
    private suspend fun fight() = store.sessions.activeEncounter(BAND)!!
    private suspend fun start() = store.sessions.startEncounter(EncounterSession(BAND, "wolves", STARTED, LENGTH, job))

    @Test
    fun `a paused fight can't end, even by the job that was about to end it`() = runBlocking {
        start()
        pause.pause(BAND, STARTED + 20_000)
        assertEquals(listOf(job), jobs.cancelled)
        assertFalse(store.sessions.finishEncounter(BAND, job) { error("it paid") })
        LostTimers(store.sessions, store.transactions, jobs).restartFight(BAND, STARTED + 999_000)
        assertTrue("opening the app again doesn't start it", jobs.queued.isEmpty() && fight().isPaused)
    }

    @Test
    fun `it goes on from where it was, however long it waited, and pays once`() = runBlocking {
        start()
        pause.pause(BAND, STARTED + 20_000)
        pause.goOn(BAND, 5_000_000)
        assertEquals(40_000L, jobs.queued.single().workSpec.initialDelay)
        assertEquals("20 seconds in", 5_000_000L - 20_000, fight().startedAtMs)
        assertFalse(fight().isPaused)
        val newJob = jobs.queued.single().id.toString()
        assertTrue(store.sessions.finishEncounter(BAND, newJob) {})
        assertFalse(store.sessions.finishEncounter(BAND, newJob) { error("it paid twice") })
    }

    @Test
    fun `tapping twice does nothing more, and a fight that's over can't be paused`() = runBlocking {
        start()
        pause.pause(BAND, STARTED + LENGTH)
        assertFalse(fight().isPaused)
        pause.goOn(BAND, STARTED + 1)
        assertTrue(jobs.queued.isEmpty())
        pause.pause(BAND, STARTED + 20_000)
        pause.pause(BAND, STARTED + 30_000)
        assertEquals(STARTED + 20_000, fight().pausedAtMs)
        pause.goOn(BAND, STARTED + 40_000)
        pause.goOn(BAND, STARTED + 50_000)
        assertEquals(1, jobs.queued.size)
    }
}
