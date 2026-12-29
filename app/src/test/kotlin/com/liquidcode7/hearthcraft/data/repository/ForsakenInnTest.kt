package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.Supper
import com.liquidcode7.hearthcraft.data.model.InnState
import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Errand
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.data.model.LONE_LANDS
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.SUPPER_SLATE
import com.liquidcode7.hearthcraft.data.model.at
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.isOpen
import com.liquidcode7.hearthcraft.data.model.landsFrom
import com.liquidcode7.hearthcraft.data.model.saved
import com.liquidcode7.hearthcraft.ui.viewmodel.Notice
import com.liquidcode7.hearthcraft.ui.viewmodel.innNotice
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val GOBLINS = "greycloaks_goblins"
private const val HARE = "hare_and_bilberries"
private const val TROUT = "buttered_trout"
private const val WAIT = 1_000L
private val FINE = Grade.FINE.ordinal

/** In the Lone-lands, the Forsaken Inn does what the Pony does in Bree, and neither gets in the other's way. */
class ForsakenInnTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val inns: List<Inn> = json.decodeFromString(read("inns"))
    private val pony = inns.first()
    private val forsaken = inns.last()
    private val lands = landsFrom(listOf(read("land"), read("lone_lands")))
    private val loneLands = lands.last()
    private val recipes: List<Recipe> = json.decodeFromString(read("recipes"))
    private val errands: List<Errand> = json.decodeFromString(read("errands"))

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao().apply {
        state = PlayerState(
            discoveredRecipeIds = recipes.joinToString(",") { it.id }, guestName = pony.guests.first(), guestDishId = TROUT,
            household = Household(landId = LONE_LANDS, helped = setOf(SUPPER_SLATE)).saved()
        )
    }
    private val guests = InnRepository(store.inventory, PlayerRepository(dao), store.transactions)
    private val state get() = dao.state!!

    @Test
    fun `every land has one inn`() {
        assertEquals(lands.map { it.id }, inns.map { it.landId })
        assertTrue(inns.all { it.gold.size == Grade.entries.size && it.note.isNotEmpty() && it.short.length <= 10 })
    }

    @Test
    fun `the door opens when the goblins are beaten, and the Pony's is never shut`() {
        assertFalse(forsaken.isOpen(loneLands, emptySet()))
        assertTrue(forsaken.isOpen(loneLands, setOf(GOBLINS)))
        assertTrue(pony.isOpen(lands.first(), emptySet()))
    }

    @Test
    fun `someone at the Forsaken Inn wants Lone-lands food, and whoever is at the Pony keeps waiting`() = runBlocking {
        guests.welcomeGuest(forsaken, recipes)
        val guest = state.at(forsaken).guest!!
        assertTrue(guest.name in forsaken.guests)
        assertEquals(LONE_LANDS, recipes.first { it.id == guest.dishId }.landId)
        assertEquals(pony.guests.first() to TROUT, state.guestName to state.guestDishId)

        store.inventory.addPreparedFood(guest.dishId, FINE)
        assertTrue(guests.serveGuest(forsaken, errands, Serving(guest.dishId, FINE)))
        assertEquals(forsaken.gold[FINE] * forsaken.guestGoldTimes, state.money)
        assertNull(state.at(forsaken).guest)
        assertEquals(pony.guests.first(), state.guestName)
        guests.welcomeGuest(forsaken, recipes)
        assertFalse("not the same dish twice", state.at(forsaken).guest!!.dishId == guest.dishId)
    }

    @Test
    fun `each inn has its own supper, and each pays once`() = runBlocking {
        repeat(2) { store.inventory.addPreparedFood(HARE, FINE) }
        assertTrue(guests.startSupper(pony, Serving(HARE, FINE), 1, WAIT, now = 0))
        assertTrue(guests.startSupper(forsaken, Serving(HARE, FINE), 1, WAIT, now = 0))
        assertEquals(state.home.supper!!.gold, guests.collectSupper(pony, now = WAIT))
        assertTrue(state.at(forsaken).supper != null)
        assertTrue(guests.collectSupper(forsaken, now = WAIT) != null)
        assertNull(guests.collectSupper(forsaken, now = WAIT))
    }

    @Test
    fun `fast timers hurry a supper at the Forsaken Inn too`() {
        val home = Household(inns = mapOf(forsaken.id to InnState(supper = Supper(HARE, 1, 3, readyAt = WAIT))))
        assertEquals(WAIT / 10, home.hurried(now = 0) { it / 10 }.inns.getValue(forsaken.id).supper!!.readyAt)
    }

    @Test
    fun `Home's button says what's going on there`() {
        fun notice(home: Household, guest: Notice = Notice("Guest waiting")) = innNotice(guest, PlayerState(household = home.saved()), forsaken, loneLands, now = 0)
        assertEquals("there's something at the door", Notice("The door is barred", needsYou = true), notice(Household(landId = LONE_LANDS)))
        assertEquals(Notice("The door is barred"), notice(Household(landId = LONE_LANDS, learned = setOf("inn_still_lent"))))
        assertEquals(Notice("Guest waiting"), notice(Household(landId = LONE_LANDS, wins = mapOf(GOBLINS to 1))))
    }
}
