package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val STEW = "spiced_mutton_roast"
private const val MUSTARD = "hot_mustard"
private const val PEPPER = "heartflame_pepper"

/** Bill Ferny takes a supper that was made far too hot. */
class SupperThiefTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val errands: List<Errand> = json.decodeFromString(read("errands"))
    private val bree = landsFrom(listOf(read("land"))).first()
    private val pony = json.decodeFromString<List<Inn>>(read("inns")).first()
    private val thief = errands.first { it.id == "supper_thief" }

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao()
    private val asking = ErrandRepository(store.inventory, PlayerRepository(dao), store.transactions)
    private val home get() = dao.state!!.home
    private val plate = Serving(STEW, 1)
    private fun starting(addIns: Map<String, Int> = emptyMap()) {
        dao.state = PlayerState(household = Household(helped = setOf(SUPPER_SLATE), addIns = addIns).askedNow(errands, pony.visitsToTrust).saved())
    }
    private suspend fun finish() = asking.finish(thief, errands, bree, pony.visitsToTrust)

    @Test
    fun `Butterbur asks once the slate is theirs`() {
        assertFalse(thief.id in Household().askedNow(errands, 3).asked)
        starting()
        assertTrue(thief.id in home.asked)
    }

    @Test
    fun `an old save hears about it as soon as the game opens, once`() = runBlocking {
        dao.state = PlayerState(household = Household(helped = setOf(SUPPER_SLATE)).saved())
        val house = HouseRepository(store.inventory, PlayerRepository(dao), store.combat, store.transactions)
        house.lineUp(errands, pony.visitsToTrust)
        assertEquals(1, home.asked.count { it == thief.id })
        val asked = home
        house.lineUp(errands, pony.visitsToTrust)
        assertEquals(asked, home)
    }

    @Test
    fun `nobody is promised a kitchen they've already built`() {
        assertEquals(thief.reward, thief.rewardFor(Household()))
        assertEquals("", thief.rewardFor(Household(built = setOf(PROPER_KITCHEN))))
        assertTrue(errands.filter { it != thief }.all { it.rewardFor(Household(built = setOf(PROPER_KITCHEN))) == it.reward })
    }

    @Test
    fun `either kind of heat will do, and one meal`() = runBlocking {
        starting(mapOf(MUSTARD to 1))
        assertFalse("no meal", asking.leaveHot(thief, plate, MUSTARD))
        store.inventory.addPreparedFood(STEW, 1)
        assertFalse("no pepper", asking.leaveHot(thief, plate, PEPPER))
        assertFalse("that isn't hot", asking.leaveHot(thief, plate, "rosehips"))
        assertFalse(finish())
        assertTrue(asking.leaveHot(thief, plate, MUSTARD))
        assertTrue(home.addIns.isEmpty() && store.inventory.preparedFoodQty(STEW) == 0)

        starting()
        store.inventory.addPreparedFood(STEW, 1)
        store.inventory.addIngredient(PEPPER, 2)
        assertTrue(asking.leaveHot(thief, plate, PEPPER))
        assertEquals(1, store.inventory.ingredientQty(PEPPER))
        store.inventory.addPreparedFood(STEW, 1)
        assertFalse("there's one on the sill already", asking.leaveHot(thief, plate, PEPPER))
    }

    @Test
    fun `a plain meal can't be handed over in its place`() = runBlocking {
        starting(mapOf(MUSTARD to 1))
        store.inventory.addPreparedFood(STEW, 1)
        assertFalse(asking.giveMeal(thief, plate))
    }

    @Test
    fun `by morning it's gone, and Butterbur wants a proper kitchen`() = runBlocking {
        starting(mapOf(MUSTARD to 1))
        store.inventory.addPreparedFood(STEW, 1)
        asking.leaveHot(thief, plate, MUSTARD)
        assertTrue(finish())
        assertTrue(thief.id in home.done)
        assertTrue(thief.done.contains("He drank the horse trough, Mr. Butterbur. Bob had to fill it again."))
        assertTrue("Bill Ferny says there was nothing wrong with the supper he never took." in pony.newsNow(home.done))
        val sore = "Bill Ferny has a sore nose and won't say why. There was an apple in his hedge."
        assertFalse(sore in pony.newsNow(home.done))
        assertTrue(sore in pony.newsNow(home.done + "four_hobbits"))
    }

    @Test
    fun `the pedlar brings mustard only to someone who's stuck`() {
        starting()
        assertEquals(MUSTARD, stuckWithout(errands, home) { 0 })
        assertNull("they have pepper", stuckWithout(errands, home) { if (it == PEPPER) 1 else 0 })
        starting(mapOf(MUSTARD to 1))
        assertNull(stuckWithout(errands, home) { 0 })
        dao.state = PlayerState(household = Household().saved())
        assertNull("nobody has asked", stuckWithout(errands, home) { 0 })
        dao.state = PlayerState(household = Household(asked = listOf(thief.id), given = mapOf(thief.id to listOf(STEW))).saved())
        assertNull("it's on the sill already", stuckWithout(errands, home) { 0 })
    }
}
