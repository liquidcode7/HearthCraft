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

private const val GOBLINS = "greycloaks_goblins"

/** Every upgrade in both lands is bought, found, earned from someone, or opened by a win or by exploring. */
class UpgradesTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val lands = landsFrom(listOf(read("land"), read("lone_lands"), read("trollshaws"), read("rivendell")))
    private val bree = lands.first()
    private val loneLands = lands[1]
    private val house: House = json.decodeFromString(read("house"))
    private val inns: List<Inn> = json.decodeFromString(read("inns"))
    private val builds = house.builds + loneLands.builds

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao()
    private val player = PlayerRepository(dao)
    private val work = HouseRepository(store.inventory, player, store.combat, store.transactions)
    private fun build(id: String) = builds.first { it.id == id }
    private suspend fun pay(id: String): Boolean {
        val land = if (house.builds.any { it.id == id }) bree else loneLands
        return work.build(build(id), land, inns.first { it.landId == land.id }, 1_000L, now = 0)
    }

    @Test
    fun `only the big things still cost gold once someone has opened them`() {
        val free = setOf("spice_shelf", "stable", "smokehouse", "orchard", "inn_table", "inn_smoking_shed", "inn_hazels", "inn_bilberries", "inn_shelf")
        assertEquals(free, builds.filter { it.price == 0 }.map { it.id }.toSet())
        val kept = mapOf("house" to 15, "second_hearth" to 25, "stone_oven" to 150, "still_room" to 80, "long_table" to 50, "map_table" to 40,
            "mantelpiece" to 20, "proper_kitchen" to 400, "mushroom_cellar" to 60, "beehives" to 60, "wagon" to 200, "inn_oven" to 100, "inn_kitchen" to 250, "inn_hives" to 60)
        assertEquals(kept, builds.filter { it.price > 0 }.associate { it.id to it.price })
    }

    @Test
    fun `everything that has to be opened says what to do next, whatever is missing`() {
        for (build in builds) {
            assertTrue(build.id, build.way.isNotEmpty())
            for (need in build.needs - OLD_HOUSE) assertFalse("${build.id} without $need", build.lockedWords(done = build.needs.toSet() - need, isJobDone = true).isEmpty())
            if (build.job != null) assertFalse(build.id, build.lockedWords(build.needs.toSet(), isJobDone = false).isEmpty())
        }
        assertEquals("Butterbur is missing some suppers.", build(PROPER_KITCHEN).lockedWords(setOf(OLD_HOUSE), isJobDone = true))
    }

    @Test
    fun `the same kind of upgrade is on the same page in both lands`() {
        val pairs = mapOf("stone_oven" to "inn_oven", "proper_kitchen" to "inn_kitchen", "smokehouse" to "inn_smoking_shed", "beehives" to "inn_hives",
            "orchard" to "inn_hazels", "mushroom_cellar" to "inn_bilberries", "long_table" to "inn_table", "mantelpiece" to "inn_shelf")
        pairs.forEach { (here, there) -> assertEquals(here, build(here).page, build(there).page) }
        assertEquals(loneLands.builds.map { it.id }.toSet(), pairs.values.toSet())
    }

    @Test
    fun `something free still has to be built, but a still they've been lent is just there`() {
        val home = Household(built = setOf(OLD_HOUSE), helped = setOf("pedlar"))
        assertTrue(build(SPICE_SHELF).isOpen(home.done))
        assertFalse(build(SPICE_SHELF).isTheirs(home))
        assertTrue(loneLands.stills.first().isTheirs(Household(learned = setOf("inn_still_lent"))))
    }

    @Test
    fun `free things need no gold at all`() = runBlocking {
        dao.state = PlayerState(money = 0, household = Household(built = setOf(OLD_HOUSE), helped = setOf("pedlar")).saved())
        assertTrue(pay(SPICE_SHELF))
        assertTrue(pay(STABLE))
        assertFalse("not twice", pay(STABLE))
        assertEquals(0, dao.state!!.money)
    }

    @Test
    fun `the hives are only a matter of gold once the inn is open`() = runBlocking {
        dao.state = PlayerState(money = 60, household = Household(landId = LONE_LANDS).saved())
        assertFalse(pay("inn_hives"))
        dao.state = PlayerState(money = 60, household = Household(landId = LONE_LANDS, wins = mapOf(GOBLINS to 1)).saved())
        assertTrue(pay("inn_hives"))
        assertEquals(0, dao.state!!.money)
    }

    @Test
    fun `the inn's kitchen is the innkeeper's second quest`() = runBlocking {
        fun starting(learned: Set<String>) { dao.state = PlayerState(money = 250, household = Household(landId = LONE_LANDS, wins = mapOf(GOBLINS to 1), learned = learned, superbMeals = mapOf(LONE_LANDS to 3)).saved()) }
        starting(emptySet())
        assertFalse("not before the old cook's supper", pay(INN_KITCHEN))
        starting(setOf(loneLands.bedsNeed))
        assertTrue(pay(INN_KITCHEN))
        assertTrue(build(INN_KITCHEN).quest!!.words.any { it.contains("The key's on that nail. I walk around it.") })
        assertEquals("He held the door a while before he let you by. Her apron is still on the hook.", build(INN_KITCHEN).builtWords)
    }

    private fun old(home: Household, cuttings: String = "") = PlayerState(money = 1000, cuttingIds = cuttings, household = home.saved())

    @Test
    fun `an old save keeps everything that was for sale in it`() = runBlocking {
        val before = Household(built = setOf(OLD_HOUSE), wins = mapOf(GOBLINS to 1), superbMeals = mapOf(LONE_LANDS to 3), learned = setOf("inn_smoking_shed_brought"))
        dao.state = old(before).linedUp()
        for (id in listOf(PROPER_KITCHEN, INN_KITCHEN, "inn_smoking_shed")) assertTrue(id, pay(id))
    }

    @Test
    fun `an old save keeps what it built, and isn't given what it never opened`() {
        val before = Household(built = setOf(OLD_HOUSE, SPICE_SHELF, INN_TABLE), wins = mapOf(GOBLINS to 1), addIns = mapOf("rosehips" to 2))
        val after = old(before).linedUp()
        assertEquals(before.built, after.home.built)
        assertEquals(before.addIns, after.home.addIns)
        assertFalse(build(INN_KITCHEN).isOpen(after.home.done))
        assertFalse(build("inn_smoking_shed").isOpen(after.home.done))
        assertEquals("only once", after, after.linedUp())
    }

    @Test
    fun `a new game never has the kitchen for sale early`() = runBlocking {
        player.init("greycloaks", "ranged")
        player.addMoney(1000)
        assertTrue(pay(OLD_HOUSE))
        dao.state = dao.state!!.linedUp()
        assertFalse(pay(PROPER_KITCHEN))
        player.changeHome { it.copy(helped = setOf("supper_thief")) }
        assertTrue(pay(PROPER_KITCHEN))
    }
}
