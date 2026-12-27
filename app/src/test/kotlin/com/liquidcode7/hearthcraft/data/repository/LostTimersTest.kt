package com.liquidcode7.hearthcraft.data.repository

import androidx.work.WorkRequest
import com.liquidcode7.hearthcraft.data.db.BandMemberState
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.EncounterSession
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.HohCookingSession
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.worker.CookingWorker
import com.liquidcode7.hearthcraft.worker.Promised
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

private const val DISH = "spiced_mutton_roast"
private const val BAND = "company"
private const val NOW = 1_000_000L
private const val STARTED = 400_000L
private const val LONG = 900_000L       // still has 300 seconds to go
private const val SHORT = 100_000L      // was due long ago

/** A power cut can lose a timer's job and keep what it was for. Without a new job, that would wait at 0:00 for good. */
class LostTimersTest {
    private val rules: Cooking = Json.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/cooking.json")!!.bufferedReader().readText()
    )
    private val store = InMemoryStore()
    private val jobs = FakeJobs()
    private val lost = LostTimers(store.sessions, store.transactions, jobs)
    private val job = UUID.randomUUID().toString()

    private class FakeJobs : Jobs {
        var states = emptyMap<String, Job>()
        var queued = emptyList<WorkRequest>()
        var rests = emptyMap<String, Long>()
        var treatments = emptyMap<String, Long>()
        override suspend fun find(workId: String) = states[workId]
        override suspend fun queue(request: WorkRequest) { queued = queued + request }
        override suspend fun cancel(workId: String) {}
        override suspend fun queueRestIfMissing(memberId: String, waitMs: Long) { rests = rests + (memberId to waitMs) }
        override suspend fun queueTreatmentIfMissing(memberId: String, waitMs: Long) { treatments = treatments + (memberId to waitMs) }
    }

    private suspend fun cook(length: Long = SHORT) = store.sessions.startCookingInSlot(CookingSession(0, DISH, STARTED, length, job))
    private val wait get() = jobs.queued.single().workSpec.initialDelay
    private val newJob get() = jobs.queued.single().id.toString()

    @Test
    fun `a batch whose job is lost gets a new one, and only the new one can pay`() = runBlocking {
        cook()
        lost.restartCooking(rules, NOW)
        assertEquals(newJob, store.sessions.activeCookingSlot(0)?.workRequestId)
        assertEquals("it was due already", 0L, wait)
        assertFalse(store.sessions.finishCooking(0, job) { error("the old job paid") })
        assertTrue(store.sessions.finishCooking(0, newJob) {})
    }

    @Test
    fun `a batch that isn't due yet still takes the time it had left`() = runBlocking {
        cook(LONG)
        lost.restartCooking(rules, NOW)
        assertEquals(300_000L, wait)
    }

    @Test
    fun `a batch whose job is waiting or running is left alone`() = runBlocking {
        cook()
        jobs.states = mapOf(job to Job(isOver = false, tags = emptySet()))
        lost.restartCooking(rules, NOW)
        assertTrue(jobs.queued.isEmpty())
        assertEquals(job, store.sessions.activeCookingSlot(0)?.workRequestId)
    }

    @Test
    fun `a batch whose job ran but was never paid comes out as it was going to`() = runBlocking {
        val promised = Promised(Grade.PRISTINE, xp = 37, servings = 3)
        cook()
        jobs.states = mapOf(job to Job(isOver = true, tags = CookingWorker.buildRequest(DISH, 0L, 0, promised).tags))
        lost.restartCooking(rules, NOW)
        assertEquals(promised, CookingWorker.promised(jobs.queued.single().tags))
    }

    @Test
    fun `nothing cooking means nothing to do`() = runBlocking {
        lost.restartCooking(rules, NOW)
        assertTrue(jobs.queued.isEmpty())
    }

    @Test
    fun `a day out gets a new job, unless they're already home`() = runBlocking {
        val outing = GatheringSession(stopsJson = "[]", startedAtMs = STARTED, durationMs = SHORT, workRequestId = job)
        store.sessions.startGathering(outing.copy(pendingResultJson = "{}"))
        lost.restartDayOut(NOW)
        assertTrue("home, with things to unpack", jobs.queued.isEmpty())
        store.sessions.startGathering(outing)
        lost.restartDayOut(NOW)
        assertEquals(newJob, store.sessions.activeGathering()?.workRequestId)
    }

    @Test
    fun `a fight gets a new job`() = runBlocking {
        store.sessions.startEncounter(EncounterSession(BAND, "wolves", STARTED, SHORT, job))
        lost.restartFight(BAND, NOW)
        assertNotEquals(job, newJob)
        assertEquals(newJob, store.sessions.activeEncounter(BAND)?.workRequestId)
    }

    @Test
    fun `a poultice gets a new job`() = runBlocking {
        store.sessions.startHohCooking(HohCookingSession(0, "athelas_poultice", STARTED, SHORT, job))
        lost.restartPoultice(NOW)
        assertEquals(newJob, store.sessions.activeHohCookingSession()?.workRequestId)
    }

    @Test
    fun `anyone resting or being treated has a job to end it`() = runBlocking {
        lost.restartRests(listOf(
            BandMemberState("borin", woundStatus = "wounded", woundedSinceMs = STARTED, woundedDurationMs = LONG),
            BandMemberState("cael", woundStatus = "grievously_wounded", hohTimerStartMs = STARTED, hohTimerDurationMs = SHORT),
            BandMemberState("mira", woundStatus = "grievously_wounded"),
            BandMemberState("aldric")
        ), NOW)
        assertEquals(mapOf("borin" to 300_000L), jobs.rests)
        assertEquals("Mira is still waiting for a remedy", mapOf("cael" to 0L), jobs.treatments)
    }
}
