package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

private const val STEW = "spiced_mutton_roast"
private const val WAIT = 1_000L
private const val MINUTE = 60_000L
private const val DAY = 9L
private val FINE = Grade.FINE.ordinal

/** What each cooking skill does, on the game's own data. */
class CookSkillsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val rules: Cooking = json.decodeFromString(read("cooking"))
    private val house: House = json.decodeFromString(read("house"))
    private val errands: List<Errand> = json.decodeFromString(read("errands"))
    private val addIns: List<AddIn> = json.decodeFromString(read("addins"))
    private val pony: Inn = json.decodeFromString<List<Inn>>(read("inns")).first()
    private val stew = json.decodeFromString<List<Recipe>>(read("recipes")).first { it.id == STEW }
    private val atTop = cookingXpForLevel(rules, 20)

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao()
    private val player = PlayerRepository(dao)
    private val work = HouseRepository(store.inventory, player, store.combat, store.transactions)
    private val home get() = dao.state!!.home
    private fun starting(home: Household) { dao.state = PlayerState(household = home.saved()) }
    private fun perks(vararg amounts: Pair<Perk, Int>) = Perks(mapOf(*amounts))
    private fun addIn(id: String) = addIns.first { it.id == id }

    private fun minutes(fire: FireNow, withCare: Boolean = true, isBig: Boolean = false, xp: Int = 0) =
        potMs(rules, withCare, xp, stew, fire, isBig) / MINUTE.toFloat()

    @Test
    fun `without a skill a pot takes what it always has`() {
        assertEquals(30f, minutes(FireNow()), 0f)
        assertEquals(30f, minutes(FireNow(lastDish = "pie", isBusy = true)), 0f)
        assertEquals(5f, minutes(FireNow(), withCare = false), 0f)
    }

    @Test
    fun `banked coals and a busy hearth help careful pots, and a change helps any`() {
        val coals = perks(Perk.CAREFUL_FASTER to 10)
        val busy = perks(Perk.BUSY_FASTER to 10)
        val change = perks(Perk.CHANGE_FASTER to 10)
        assertEquals(27f, minutes(FireNow(coals)), 0f)
        assertEquals(5f, minutes(FireNow(coals), withCare = false), 0f)
        assertEquals(30f, minutes(FireNow(busy)), 0f)
        assertEquals(27f, minutes(FireNow(busy, isBusy = true)), 0f)
        assertEquals(5f, minutes(FireNow(busy, isBusy = true), withCare = false), 0f)
        assertEquals(27f, minutes(FireNow(change, lastDish = "pie")), 0f)
        assertEquals(4.5f, minutes(FireNow(change, lastDish = "pie"), withCare = false), 0f)
        assertEquals("the same again", 30f, minutes(FireNow(change, lastDish = STEW)), 0f)
        assertEquals("a new fire has nothing to follow", 30f, minutes(FireNow(change)), 0f)
    }

    @Test
    fun `everything in Fire takes the best cook's pot from 20 minutes to 14`() {
        val all = FireNow(perks(Perk.CAREFUL_FASTER to 10, Perk.CHANGE_FASTER to 10, Perk.BUSY_FASTER to 10), lastDish = "pie", isBusy = true)
        val lateDish = stew.copy(fromLevel = 10)
        assertEquals(14f, potMs(rules, true, atTop, lateDish, all, isBig = false) / MINUTE.toFloat(), 0f)
    }

    @Test
    fun `a double batch takes twice as long, then one and a half times`() {
        assertEquals(60f, minutes(FireNow(perks(Perk.BIG_POT to 200)), isBig = true), 0f)
        assertEquals(45f, minutes(FireNow(perks(Perk.BIG_POT to 150)), isBig = true), 0f)
        assertEquals("without the skill there isn't one", 30f, minutes(FireNow(), isBig = true), 0f)
    }

    @Test
    fun `a double batch makes twice as much, and one for the road is only for careful pots`() {
        val always = perks(Perk.EXTRA_MEAL to 100)
        assertEquals(3, servingsNow(rules, true, pots = 1, Perks(), Random(1)))
        assertEquals(6, servingsNow(rules, true, pots = 2, Perks(), Random(1)))
        assertEquals(4, servingsNow(rules, true, pots = 1, always, Random(1)))
        assertEquals("one more, however big the pot", 7, servingsNow(rules, true, pots = 2, always, Random(1)))
        assertEquals(2, servingsNow(rules, false, pots = 1, always, Random(1)))
        val often = (1..5000).count { servingsNow(rules, true, 1, perks(Perk.EXTRA_MEAL to 20), Random(it)) == 4 }
        assertEquals(1000f, often.toFloat(), 120f)
    }

    @Test
    fun `a double batch uses two of each extra, and never without two`() {
        val picked = listOf(addIn("rosehips"), addIn("dark_honey"))
        val shelf = Household(built = setOf(SPICE_SHELF), addIns = mapOf("rosehips" to 2, "dark_honey" to 1))
        assertTrue(shelf.hasForThePot(picked, pots = 1))
        assertFalse(shelf.hasForThePot(picked, pots = 2))
        val more = shelf.copy(addIns = mapOf("rosehips" to 2, "dark_honey" to 3))
        assertEquals(mapOf("dark_honey" to 1), more.takenForThePot(picked, pots = 2).addIns)
    }

    @Test
    fun `a light hand keeps some of the extras, one at a time`() {
        val picked = listOf(addIn("rosehips"), addIn("dark_honey"))
        assertEquals(emptyList<AddIn>(), extrasKept(picked, pots = 2, Perks(), Random(1)))
        assertEquals(4, extrasKept(picked, pots = 2, perks(Perk.EXTRA_KEPT to 100), Random(1)).size)
        val kept = (1..5000).sumOf { extrasKept(picked, 1, perks(Perk.EXTRA_KEPT to 20), Random(it)).size }
        assertEquals(2000f, kept.toFloat(), 180f)
        val shelf = Household(built = setOf(SPICE_SHELF), addIns = mapOf("rosehips" to 1, "dark_honey" to 1))
        assertEquals(mapOf("rosehips" to 1), shelf.takenForThePot(picked, kept = listOf(addIn("rosehips"))).addIns)
    }

    @Test
    fun `an extra and something fresh teach more, but only in a careful pot`() {
        val both = perks(Perk.TASTE_XP to 6, Perk.FRESH_XP to 3)
        assertEquals(9, xpFromSkills(both, withCare = true, hasExtra = true, isFresh = true))
        assertEquals(6, xpFromSkills(both, withCare = true, hasExtra = true, isFresh = false))
        assertEquals(3, xpFromSkills(both, withCare = true, hasExtra = false, isFresh = true))
        assertEquals(0, xpFromSkills(both, withCare = false, hasExtra = true, isFresh = true))
        assertEquals(0, xpFromSkills(Perks(), withCare = true, hasExtra = true, isFresh = true))
    }

    @Test
    fun `what was harvested today is fresh, and yesterday's isn't`() {
        val leek = stew.ingredients.first().id
        val today = Household().picking("taters", DAY - 1).picking(leek, DAY)
        assertEquals(setOf(leek), today.pickedOn(DAY))
        assertTrue(stew.isFresh(today, DAY))
        assertFalse(stew.isFresh(today, DAY + 1))
        assertFalse(stew.isFresh(Household().picking("nothing_like_it", DAY), DAY))
    }

    @Test
    fun `the hungry guest pays more, teaches something, and may leave something`() = runBlocking {
        dao.state = PlayerState(guestName = "A dwarf", guestDishId = STEW, household = Household(built = setOf(SPICE_SHELF)).saved())
        store.inventory.addPreparedFood(STEW, FINE)
        val generous = pony.with(perks(Perk.GUEST_GOLD to 5))
        assertTrue(InnRepository(store.inventory, player, store.transactions).serveGuest(generous, errands, Serving(STEW, FINE), GuestThanks(xp = 10, addInId = "rosehips")))
        assertEquals(pony.gold[FINE] * 5, dao.state!!.money)
        assertEquals(10, dao.state!!.cookingXp)
        assertEquals(mapOf("rosehips" to 1), home.addIns)
    }

    @Test
    fun `what a guest leaves is something that turns up around there, and needs a shelf`() {
        val land: Land = json.decodeFromString(read("land"))
        val always = land.with(perks(Perk.GUEST_GIFT to 100, Perk.GUEST_XP to 5))
        val shelf = Household(built = setOf(SPICE_SHELF))
        val left = (1..200).map { always.thanksFrom(shelf, rules, xp = 0, stew, Random(it)) }
        assertEquals(land.addInsHere.toSet(), left.map { it.addInId }.toSet())
        assertEquals(setOf(5), left.map { it.xp }.toSet())
        assertEquals("nowhere to put it", null, always.thanksFrom(Household(), rules, xp = 0, stew, Random(1)).addInId)
        assertEquals("nothing more to learn from Bree's food", 0, always.thanksFrom(shelf, rules, xp = atTop, stew, Random(1)).xp)
        assertEquals(GuestThanks(), land.thanksFrom(shelf, rules, xp = 0, stew, Random(1)))
        val often = (1..5000).count { land.with(perks(Perk.GUEST_GIFT to 25)).thanksFrom(shelf, rules, 0, stew, Random(it)).addInId != null }
        assertEquals(1250f, often.toFloat(), 130f)
    }

    @Test
    fun `slow smoke makes more in the smokehouse, and nothing else`() = runBlocking {
        val slow = perks(Perk.SMOKED to 5)
        val smokehouse = house.builds.first { it.makes?.verb == "Smoke" }
        val changed = house.builds.filter { it.with(slow) != it }
        assertEquals(listOf(smokehouse), changed)
        starting(Household(built = setOf(smokehouse.id)))
        store.inventory.addIngredient("boar", 1)
        assertTrue(work.start(smokehouse, WAIT, now = 0))
        assertTrue(work.collect(smokehouse.with(slow), WAIT, now = WAIT))
        assertEquals(mapOf("smoked_bacon" to 5), home.addIns)
    }

    private suspend fun plate(meals: Int, most: Int, extras: String = "", shelf: Int = 1): Int {
        starting(Household(built = setOf(SPICE_SHELF), addIns = mapOf("rosehips" to shelf)))
        repeat(meals) { store.inventory.addPreparedFood(STEW, FINE, extras) }
        return work.addAtThePlate(addIn("rosehips"), Serving(STEW, FINE, extras), most)
    }

    @Test
    fun `one extra goes on a plain meal, or two`() = runBlocking {
        assertEquals(1, plate(meals = 3, most = 1))
        assertTrue(store.inventory.takeServings(listOf(Serving(STEW, FINE, "rosehips"), Serving(STEW, FINE), Serving(STEW, FINE))))
        assertEquals(emptyMap<String, Int>(), home.addIns)
        assertEquals(2, plate(meals = 3, most = 2))
        assertTrue(store.inventory.takeServings(listOf(Serving(STEW, FINE, "rosehips"), Serving(STEW, FINE, "rosehips"), Serving(STEW, FINE))))
    }

    @Test
    fun `nothing goes on a meal that isn't plain, isn't there, or without the extra`() = runBlocking {
        assertEquals(0, plate(meals = 1, most = 1, extras = "dark_honey"))
        assertEquals("still on the shelf", mapOf("rosehips" to 1), home.addIns)
        assertEquals(0, plate(meals = 0, most = 2))
        assertEquals(0, plate(meals = 1, most = 1, shelf = 0))
        assertTrue(store.inventory.takeServings(listOf(Serving(STEW, FINE))))
        assertEquals("the skill isn't there", 0, plate(meals = 1, most = 0))
    }
}
