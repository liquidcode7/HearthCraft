package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

private const val LONG_AFTER = Long.MAX_VALUE / 2

/** The choices in a cask, the tap, the jug, the brewing book and the famous ale. */
class BrewingTest {
    private inline fun <reified T> read(name: String): T = Json { ignoreUnknownKeys = true }.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    )

    private val ale: Ale = read("ale")
    private val pony: Inn = read<List<Inn>>("inns").first()
    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao()
    private val player = PlayerRepository(dao)
    private val brewery = store.brewery(player)
    private val state get() = dao.state!!

    private val paleApple = Mix("apple", "pale", "cool", "orchard")
    private val brownSage = Mix("sage", "brown", "warm", "bakers")
    private val everyMix = ale.flavors.flatMap { f -> ale.malts.flatMap { m -> ale.brews.flatMap { b -> ale.yeasts.filter { it.landId == BREE_LAND && it.sameAs.isEmpty() }.map { Mix(f.id, m.id, b.id, it.id) } } } }

    private fun begin(step: AleStep = AleStep.SELLS_ALE, home: Household = Household(), casks: List<Cask> = emptyList()) {
        dao.state = PlayerState(aleProgress = step.ordinal, barrels = 3, yeastIds = "orchard,honey", casks = casks.saved(), household = home.saved())
    }

    private suspend fun stock(vararg what: Pair<String, Int>) = what.forEach { (id, count) -> store.inventory.addIngredient(id, count) }

    @Test
    fun `a flavored cask takes the flavor too, and nothing goes if they're short`() = runBlocking {
        begin()
        stock("barley" to 12, "apples" to 3)
        assertFalse(brewery.brew(ale, paleApple, now = 1))
        assertEquals("nothing was taken", 12, store.inventory.ingredientQty("barley"))
        stock("apples" to 1)
        assertTrue(brewery.brew(ale, paleApple, now = 1))
        assertEquals(6, store.inventory.ingredientQty("barley"))
        assertEquals(0, store.inventory.ingredientQty("apples"))
        assertEquals(listOf(Cask(paleApple, 1)), state.aleCasks)
    }

    @Test
    fun `only real choices can be brewed`() = runBlocking {
        begin()
        stock("barley" to 60, "apples" to 60)
        assertFalse(brewery.brew(ale, paleApple.copy(maltId = ""), now = 1))
        assertFalse(brewery.brew(ale, paleApple.copy(brewId = "hot"), now = 1))
        assertFalse(brewery.brew(ale, Mix(maltId = "pale", brewId = "cool", yeastId = "bakers"), now = 1))
        assertEquals(60, store.inventory.ingredientQty("barley"))
    }

    @Test
    fun `casks from before there were choices still age, sell and can be kept`() = runBlocking {
        begin()
        dao.state = state.copy(casks = "orchard:1,honey:1")
        assertEquals(listOf(Cask("orchard", 1), Cask("honey", 1)), state.aleCasks)
        assertEquals(listOf(12, 24), ale.agesOf(state.aleCasks.first().mix).map { it.hours })
        assertEquals(45, brewery.sell(ale, Cask("orchard", 1), LONG_AFTER))
        assertTrue(brewery.keep(ale, Cask("honey", 1), LONG_AFTER))
        assertEquals(5, state.aleRounds)
        assertNull("there's no flavor in it, so it isn't for the tap", state.home.tap)
    }

    @Test
    fun `warm takes half the time and stops one grade lower`() {
        for (yeast in ale.yeasts) {
            val cool = ale.agesOf(Mix("apple", "pale", "cool", yeast.id))
            val warm = ale.agesOf(Mix("apple", "pale", "warm", yeast.id))
            assertEquals(yeast.best, cool.last().grade)
            assertEquals(yeast.best.ordinal - 1, warm.last().grade.ordinal)
            cool.forEach { slow -> warm.find { it.grade == slow.grade }?.let { assertEquals(slow.hours, it.hours * 2) } }
        }
        assertEquals("even baker's yeast makes something", listOf(3), ale.agesOf(brownSage).map { it.hours })
    }

    @Test
    fun `brown is stronger and pale does more in all`() {
        for (flavor in ale.flavors) {
            val (pale, brown) = listOf("pale", "brown").map(flavor.onTap::getValue)
            assertTrue(brown.percent > pale.percent && brown.uses < pale.uses)
            assertTrue(pale.percent * pale.uses > brown.percent * brown.uses)
        }
    }

    @Test
    fun `better ale lasts longer on tap, and no cask is empty, even half of one`() {
        for (mix in everyMix) {
            val uses = (listOf(ale.weak) + ale.ages).map { ale.usesOf(mix, it) }
            assertEquals(uses.sorted().distinct(), uses)
            assertTrue(uses.first() / 2 >= 1)
        }
    }

    @Test
    fun `the first keg goes on tap, the rest are kept, and the same ale goes together`() = runBlocking {
        val sage = brownSage.copy(yeastId = "honey", brewId = "cool")
        begin(casks = listOf(Cask(paleApple, 1), Cask(paleApple, 2), Cask(sage, 1)))
        brewery.keep(ale, Cask(paleApple, 1), LONG_AFTER)
        assertEquals(Keg(paleApple, Grade.SUPERB, 12), state.home.tap)
        brewery.keep(ale, Cask(paleApple, 2), LONG_AFTER)
        brewery.keep(ale, Cask(sage, 1), LONG_AFTER)
        assertEquals(24, state.home.tap!!.left)
        assertEquals(listOf(Keg(sage, Grade.PRISTINE, 12)), state.home.kegs)
    }

    @Test
    fun `changing the tap keeps the rest of the old one`() = runBlocking {
        val (apple, sage) = Keg(paleApple, Grade.SUPERB, 7) to Keg(brownSage, Grade.COMMON, 4)
        begin(home = Household(tap = apple, kegs = listOf(sage)))
        brewery.putOnTap(sage)
        assertEquals(sage to listOf(apple), state.home.tap to state.home.kegs)
        brewery.putOnTap(sage)
        assertEquals("it's on already", sage to listOf(apple), state.home.tap to state.home.kegs)
        brewery.putOnTap(apple)
        assertEquals(apple to listOf(sage), state.home.tap to state.home.kegs)
    }

    @Test
    fun `a cask that was judged leaves half for the tap`() = runBlocking {
        val cask = Cask(paleApple, 1)
        begin(AleStep.ENTERED, casks = listOf(cask))
        brewery.judge(ale, cask, LONG_AFTER, Random(1))
        assertEquals(6, state.home.tap!!.left)
        assertEquals(5, state.aleRounds)
    }

    @Test
    fun `apple ale makes a guest pay more, and only a guest uses it up`() = runBlocking {
        val inn = store.inn(player)
        val guest = pony.guests.first()
        val dish = "spiced_mutton_roast"
        suspend fun feed(tap: Keg?): Int {
            begin(home = Household(tap = tap))
            dao.state = state.copy(guestName = guest, guestDishId = dish, money = 0)
            store.inventory.addPreparedFood(dish, Grade.SUPERB.ordinal)
            assertTrue(inn.serveGuest(pony, emptyList(), Serving(dish, Grade.SUPERB.ordinal), ale = ale))
            return state.money
        }
        assertEquals(15, feed(null))
        assertEquals("30% more, rounded", 20, feed(Keg(paleApple, Grade.FINE, 2)))
        assertEquals(1, state.home.tap!!.left)
        assertEquals("sage ale is for the kitchen", 15, feed(Keg(brownSage, Grade.FINE, 2)))
        assertEquals(2, state.home.tap!!.left)
        feed(Keg(paleApple, Grade.FINE, 1))
        assertNull("the last of it", state.home.tap)
        store.inventory.addPreparedFood(dish, Grade.SUPERB.ordinal)
        begin(home = Household(tap = Keg(paleApple, Grade.FINE, 2)))
        inn.serve(pony, Serving(dish, Grade.SUPERB.ordinal), 1)
        assertEquals("the common room doesn't touch it", 2, state.home.tap!!.left)
    }

    @Test
    fun `sage ale makes a careful pot quicker, and does nothing for a quick one`() {
        val rules: Cooking = read("cooking")
        val dish = read<List<Recipe>>("recipes").first { it.recipeClass == FOOD_CLASS }
        fun ms(withCare: Boolean, faster: Int) = potMs(rules, withCare, 0, dish, FireNow(aleFaster = faster), isBig = false)
        assertEquals(ms(true, 0) * 80 / 100, ms(true, 20))
        assertEquals(ms(false, 0), ms(false, 20))
        val home = Household(tap = Keg(brownSage, Grade.FINE, 6))
        assertEquals(20, ale.tapPercent(home, TapPerk.CAREFUL_FASTER))
        assertEquals(5, home.tapUsed(ale, TapPerk.CAREFUL_FASTER).tap!!.left)
        assertEquals(home, home.tapUsed(ale, TapPerk.GUESTS_PAY))
    }

    @Test
    fun `the famous ale is different from game to game, and never needs only the first yeast`() {
        val answers = (1L..400L).map { ale.famousMix(Household(growth = Growth(it))) }.toSet()
        assertEquals(everyMix.filter { it.yeastId != "bakers" }.toSet(), answers)
    }

    @Test
    fun `the famous ale is settled with the first cask, whatever happens later`() = runBlocking {
        begin()
        stock("barley" to 6, "apples" to 4)
        val answer = ale.famousMix(state.home)
        brewery.brew(ale, paleApple, now = 1)
        assertEquals(answer, state.home.famousAle)
        val other = (1L..50L).map { Growth(it) }.first { ale.famousMix(Household(growth = it)) != answer }
        assertEquals(answer, ale.famousMix(state.home.copy(growth = other)))
    }

    @Test
    fun `the jug counts the choices that are right, and only one ale has all four`() {
        val home = Household(famousAle = paleApple)
        assertEquals(4, ale.choicesRight(paleApple, home))
        assertEquals(3, ale.choicesRight(paleApple.copy(yeastId = "bakers"), home))
        assertEquals(0, ale.choicesRight(brownSage, home))
        assertEquals(1, everyMix.count { ale.choicesRight(it, home) == CHOICES_IN_A_MIX })
        assertTrue("it's ready before any ale is", ale.jugHours < everyMix.minOf { ale.agesOf(it).first().hours })
    }

    @Test
    fun `the brewing book has each ale once in each land`() = runBlocking {
        begin()
        stock("barley" to 60, "apples" to 60)
        brewery.brew(ale, paleApple, now = 1)
        brewery.brew(ale, paleApple, now = 2)
        brewery.brew(ale, paleApple.copy(yeastId = "bakers"), now = 3)
        assertEquals(listOf(paleApple, paleApple.copy(yeastId = "bakers")), state.home.aleBook.map { it.mix })
        assertEquals(1 + 2 * HOUR_MS, state.home.aleBook.first().jugAt)
    }

    @Test
    fun `it's found once the jug is tasted, and only then has its name`() {
        val home = Household(famousAle = paleApple).writtenDown(ale, paleApple, now = 0)
        val tasted = 2 * HOUR_MS
        assertFalse(ale.hasFoundFamous(home, tasted - 1))
        assertEquals("Pale apple ale", ale.nameOf(paleApple, home, tasted - 1))
        assertTrue(ale.hasFoundFamous(home, tasted))
        assertEquals(ale.famous.name, ale.nameOf(paleApple, home, tasted))
        assertEquals("Brown sage ale", ale.nameOf(brownSage, home, tasted))
    }

    @Test
    fun `hints come one at a time, are true, and stop once it's found`() {
        val wrong = everyMix.filter { it != paleApple }
        fun homeWith(count: Int) = Household(famousAle = paleApple, aleBook = wrong.take(count).map { Brewed(it, BREE_LAND, 0) })
        assertEquals(listOf(0, 1, 1, 2, 2, 3, 3, 4), (0..7).map { ale.hintsHeard(homeWith(it), LONG_AFTER).size })
        val all = ale.hintsHeard(homeWith(7), LONG_AFTER)
        assertEquals(listOf("apple", "pale", "cool", "orchard").mapIndexed { i, id -> ale.famous.hints[i].says.getValue(id) }, all)
        assertTrue(ale.hintsHeard(homeWith(7).writtenDown(ale, paleApple, 0), LONG_AFTER).isEmpty())
        assertTrue("nobody in the Lone-lands has heard of it", ale.hintsHeard(homeWith(7).copy(landId = LONE_LANDS), LONG_AFTER).isEmpty())
    }

    @Test
    fun `the famous ale has a name and real hints, not notes to ourselves`() {
        val words = ale.famous.hints.flatMap { it.says.values } + ale.famous.name
        assertTrue(words.filter { "[" in it || it.isBlank() }.toString(), words.none { "[" in it || it.isBlank() })
        assertEquals("every hint is different", words.size, words.toSet().size)
    }

    @Test
    fun `there's a hint for every answer`() {
        val said = ale.famous.hints.map { it.says.keys }
        val yeasts = ale.yeasts.filter { it.landId == BREE_LAND && !it.isFromStart && it.sameAs.isEmpty() }.map { it.id }
        assertEquals(listOf(ale.flavors.map { it.id }, ale.malts.map { it.id }, ale.brews.map { it.id }, yeasts).map { it.toSet() }, said)
    }

    @Test
    fun `the Pony's order pays double for the famous ale, and once`() = runBlocking {
        val now = 30L * 24 * HOUR_MS
        val famous = Cask(paleApple, 1)
        val near = Cask(paleApple.copy(maltId = "brown"), 1)
        begin(home = Household(famousAle = paleApple), casks = listOf(famous))
        val double = brewery.fillOrder(ale, famous, now)!!
        assertNull(brewery.fillOrder(ale, famous, now))
        assertEquals(double, state.money)
        begin(home = Household(famousAle = paleApple), casks = listOf(near))
        assertEquals(double, brewery.fillOrder(ale, near, now)!! * 2)
        assertNotEquals(famous.mix, near.mix)
    }

    @Test
    fun `everything the flavors need can be picked in Bree-land`() {
        val land = landsFrom(listOf(javaClass.classLoader!!.getResourceAsStream("data/land.json")!!.bufferedReader().readText())).first()
        for (flavor in ale.flavors) {
            assertTrue(land.places.any { flavor.ingredientId in it.ingredientIds })
            assertEquals(ale.malts.map { it.id }.toSet(), flavor.onTap.keys)
            assertTrue("#" in flavor.does)
        }
    }
}
