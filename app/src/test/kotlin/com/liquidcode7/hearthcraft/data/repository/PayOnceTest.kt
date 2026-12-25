package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.EncounterSession
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.HohCookingSession
import com.liquidcode7.hearthcraft.data.model.HarvestItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DISH = "goodmans_stew"
private const val BAND = "company"
private const val JOB = "job-1"
private const val OTHER_JOB = "job-2"
private const val HARVEST = """[{"ingredientId":"taters","name":"Taters","quantity":5,"rarity":"common"}]"""

/**
 * Android runs a background job again if the app dies before the job reports back.
 * However many times a job runs, the player gets paid exactly once.
 */
class PayOnceTest {
    private val store = InMemoryStore()

    private suspend fun payADish() = store.inventory.addPreparedFood(DISH)
    private suspend fun dishes() = store.inventory.preparedFoodQty(DISH)
    private suspend fun payThenDie() { payADish(); error("the app died") }

    private suspend fun startCooking() =
        store.sessions.startCookingInSlot(CookingSession(0, DISH, 0L, 1L, JOB))
    private suspend fun startFight() =
        store.sessions.startEncounter(EncounterSession(BAND, "wolves", 0f, 0L, 1L, JOB))
    private suspend fun startForage() =
        store.sessions.startGathering(GatheringSession(placeId = "chetwood", weather = "frost", startedAtMs = 0L, durationMs = 1L, workRequestId = JOB))
    private suspend fun plantBed() =
        store.growing.plantSlot("garden_0", "garden", "taters", 0L, 1L, JOB)

    @Test
    fun `cooking pays once when its job runs twice`() = runBlocking {
        startCooking()
        assertTrue(store.sessions.finishCooking(0, JOB) { payADish() })
        assertFalse(store.sessions.finishCooking(0, JOB) { payADish() })
        assertEquals(1, dishes())
    }

    @Test
    fun `cooking pays once when the app dies halfway through paying`() = runBlocking {
        startCooking()
        runCatching { store.sessions.finishCooking(0, JOB) { payThenDie() } }
        assertNotNull("still cooking, so the job can try again", store.sessions.activeCookingSlot(0))
        store.sessions.finishCooking(0, JOB) { payADish() }
        assertEquals(1, dishes())
    }

    @Test
    fun `an old cooking job can't finish the dish now in its slot`() = runBlocking {
        startCooking()
        assertFalse(store.sessions.finishCooking(0, OTHER_JOB) { payADish() })
        assertEquals(0, dishes())
        assertNotNull(store.sessions.activeCookingSlot(0))
    }

    @Test
    fun `a healing dish pays once when its job runs twice`() = runBlocking {
        store.sessions.startHohCooking(HohCookingSession(0, DISH, 0L, 1L, JOB))
        store.sessions.finishHohCooking(JOB) { payADish() }
        store.sessions.finishHohCooking(JOB) { payADish() }
        assertEquals(1, dishes())
    }

    @Test
    fun `a fight pays once when its job runs twice`() = runBlocking {
        startFight()
        store.sessions.finishEncounter(BAND, JOB) { payADish() }
        store.sessions.finishEncounter(BAND, JOB) { payADish() }
        assertEquals(1, dishes())
        assertNull(store.sessions.activeEncounter(BAND))
    }

    @Test
    fun `a fight pays once when the app dies halfway through paying`() = runBlocking {
        startFight()
        runCatching { store.sessions.finishEncounter(BAND, JOB) { payThenDie() } }
        store.sessions.finishEncounter(BAND, JOB) { payADish() }
        assertEquals(1, dishes())
    }

    @Test
    fun `a fight that never showed as active pays nothing`() = runBlocking {
        assertFalse(store.sessions.finishEncounter(BAND, JOB) { payADish() })
        assertEquals(0, dishes())
    }

    @Test
    fun `foraging rewards once when its job runs twice`() = runBlocking {
        startForage()
        store.sessions.finishForage(JOB, HARVEST) { payADish() }
        store.sessions.finishForage(JOB, HARVEST) { payADish() }
        assertEquals(1, dishes())
        assertEquals(HARVEST, store.sessions.activeGathering()?.pendingResultJson)
    }

    @Test
    fun `a garden bed rewards once when its job runs twice`() = runBlocking {
        plantBed()
        store.growing.finishGrowing("garden_0", JOB, HARVEST) { payADish() }
        store.growing.finishGrowing("garden_0", JOB, HARVEST) { payADish() }
        assertEquals(1, dishes())
        assertEquals(HARVEST, store.growing.getSlot("garden_0")?.pendingResultJson)
    }

    @Test
    fun `a forage haul isn't lost when the app dies while collecting it`() = runBlocking {
        startForage()
        store.sessions.finishForage(JOB, HARVEST) {}
        runCatching { store.sessions.collectForage { payThenDie() } }
        val collected = store.sessions.collectForage { payADish() }
        assertEquals(listOf(HarvestItem("taters", "Taters", 5, "common")), collected)
        assertEquals(1, dishes())
    }

    @Test
    fun `a harvest isn't lost when the app dies while collecting it`() = runBlocking {
        plantBed()
        store.growing.finishGrowing("garden_0", JOB, HARVEST) {}
        runCatching { store.growing.collectAndClearSlot("garden_0") { payThenDie() } }
        val collected = store.growing.collectAndClearSlot("garden_0") { payADish() }
        assertEquals(1, collected.size)
        assertEquals(1, dishes())
    }
}
