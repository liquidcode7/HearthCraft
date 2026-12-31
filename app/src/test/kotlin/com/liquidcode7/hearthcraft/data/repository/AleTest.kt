package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Ale
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.Brewery
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.INN_OVEN
import com.liquidcode7.hearthcraft.data.model.LONE_LANDS
import com.liquidcode7.hearthcraft.data.model.aleStepHere
import com.liquidcode7.hearthcraft.data.model.brewery
import com.liquidcode7.hearthcraft.data.model.Cask
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.Mix
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.ageOf
import com.liquidcode7.hearthcraft.data.model.aleCasks
import com.liquidcode7.hearthcraft.data.model.aleStep
import com.liquidcode7.hearthcraft.data.model.landsFrom
import com.liquidcode7.hearthcraft.data.model.lookAtHome
import com.liquidcode7.hearthcraft.data.model.lookForYeast
import com.liquidcode7.hearthcraft.data.model.saved
import com.liquidcode7.hearthcraft.data.model.yeastsOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

private const val LONG_AFTER = Long.MAX_VALUE / 2
private const val TODAY = 20_000L
private val PLAIN = Mix(brewId = "cool", yeastId = "bakers")

class AleTest {
    private inline fun <reified T> read(name: String): T = Json { ignoreUnknownKeys = true }.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    )

    private val ale: Ale = read("ale")
    private val lands = landsFrom(listOf("land", "lone_lands").map { javaClass.classLoader!!.getResourceAsStream("data/$it.json")!!.bufferedReader().readText() })
    private val land: Land = lands.first()
    private val loneLands: Land = lands.last()
    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao()
    private val player = PlayerRepository(dao)
    private val brewery = store.brewery(player)

    private fun begin(step: AleStep, barrels: Int = 1, yeasts: String = "", casks: List<Cask> = emptyList(), money: Int = 0, rounds: Int = 0) {
        dao.state = PlayerState(aleProgress = step.ordinal, barrels = barrels, yeastIds = yeasts, casks = casks.saved(), money = money, aleRounds = rounds)
    }

    private val state get() = dao.state!!

    @Test
    fun `the competition is only on once there's a second hearth, and they enter once`() = runBlocking {
        dao.state = PlayerState()
        assertFalse(brewery.enter())
        dao.state = PlayerState(hasSecondFire = true)
        assertTrue(brewery.enter())
        assertFalse(brewery.enter())
        assertEquals(AleStep.ENTERED, state.aleStep)
    }

    @Test
    fun `there's no brewing without the recipe, the barley and an empty barrel`() = runBlocking {
        begin(AleStep.COMPETITION)
        store.inventory.addIngredient(ale.ingredientId, ale.quantity * 3 - 1)
        assertFalse(brewery.brew(ale, PLAIN, now = 1))
        begin(AleStep.ENTERED, barrels = 3)
        assertTrue(brewery.brew(ale, PLAIN, now = 1))
        assertTrue(brewery.brew(ale, PLAIN, now = 1))
        assertFalse("not enough barley", brewery.brew(ale, PLAIN, now = 1))
        store.inventory.addIngredient(ale.ingredientId, ale.quantity * 2)
        assertTrue(brewery.brew(ale, PLAIN, now = 1))
        assertFalse("no empty barrel", brewery.brew(ale, PLAIN, now = 1))
        assertEquals(ale.quantity * 2 - 1, store.inventory.ingredientQty(ale.ingredientId))
        assertEquals(3, state.aleCasks.size)
    }

    @Test
    fun `they brew with the yeast they pick, and only one they've found`() = runBlocking {
        store.inventory.addIngredient(ale.ingredientId, ale.quantity * 2)
        begin(AleStep.ENTERED, barrels = 2)
        assertFalse(brewery.brew(ale, PLAIN.copy(yeastId = "orchard"), now = 1))
        begin(AleStep.ENTERED, barrels = 2, yeasts = "orchard")
        assertTrue(brewery.brew(ale, PLAIN.copy(yeastId = "orchard"), now = 1))
        assertTrue(brewery.brew(ale, PLAIN, now = 1))
        assertEquals(listOf("orchard", "bakers"), state.aleCasks.map { it.yeastId })
    }

    @Test
    fun `the yeast sets how good it can get, and time gets it there`() {
        for (yeast in ale.yeasts) {
            val cask = Cask(yeast.id, filledAt = 1)
            assertNull(ale.ageOf(cask, now = ale.ages.first().hours * HOUR_MS))
            for (age in ale.ages.filter { it.grade <= yeast.best }) assertEquals(age, ale.ageOf(cask, now = 1 + age.hours * HOUR_MS))
            assertEquals(yeast.best, ale.ageOf(cask, LONG_AFTER)!!.grade)
        }
    }

    @Test
    fun `the best ale is ready in a day and a half`() = assertEquals(listOf(12, 24, 36), ale.ages.map { it.hours })

    @Test
    fun `better ale always wins more often and sells for more`() {
        ale.ages.zipWithNext().forEach { (worse, better) ->
            assertTrue(better.winChance > worse.winChance && better.gold > worse.gold && better.hours > worse.hours)
            assertTrue("waiting is never worse for each hour", better.gold / better.hours.toFloat() > worse.gold / worse.hours.toFloat())
        }
    }

    @Test
    fun `a cask wins as often as the screen says`() = runBlocking {
        for (yeast in ale.yeasts) {
            val cask = Cask(yeast.id, 1)
            val wins = (1..4000).count {
                begin(AleStep.ENTERED, casks = listOf(cask))
                brewery.judge(ale, cask, LONG_AFTER, Random(it))!!.hasWon
            }
            assertEquals(ale.ageOf(cask, LONG_AFTER)!!.winChance.toFloat(), wins / 40f, 3f)
        }
    }

    @Test
    fun `win or lose, the cask goes once and leaves some rounds, and only winning pays`() = runBlocking {
        val cask = Cask("orchard", 1)
        val seen = mutableSetOf<Boolean>()
        for (seed in 1..20) {
            begin(AleStep.ENTERED, casks = listOf(cask))
            val hasWon = brewery.judge(ale, cask, LONG_AFTER, Random(seed))!!.hasWon
            seen += hasWon
            assertNull(brewery.judge(ale, cask, LONG_AFTER, Random(seed)))
            assertEquals(if (hasWon) AleStep.SELLS_ALE else AleStep.ENTERED, state.aleStep)
            assertEquals(if (hasWon) ale.prize else 0, state.money)
            assertEquals(ale.roundsInACask, state.aleRounds)
            assertTrue(state.aleCasks.isEmpty())
        }
        assertEquals(setOf(true, false), seen)
    }

    @Test
    fun `the Pony only buys the winner's ale, and pays once`() = runBlocking {
        val cask = Cask("honey", 1)
        begin(AleStep.ENTERED, casks = listOf(cask))
        assertNull(brewery.sell(ale, cask, LONG_AFTER))
        begin(AleStep.SELLS_ALE, casks = listOf(cask, Cask("bakers", 1)))
        assertNull("not fit to drink", brewery.sell(ale, cask, now = 2))
        assertEquals(ale.ages.last().gold, brewery.sell(ale, cask, LONG_AFTER))
        assertNull(brewery.sell(ale, cask, LONG_AFTER))
        assertFalse(brewery.keep(ale, cask, LONG_AFTER))
        assertEquals(ale.ages.last().gold, state.money)
        assertEquals(listOf(Cask("bakers", 1)), state.aleCasks)
    }

    @Test
    fun `a cask they keep gives rounds and no gold`() = runBlocking {
        val cask = Cask("bakers", 1)
        begin(AleStep.SELLS_ALE, casks = listOf(cask))
        assertTrue(brewery.keep(ale, cask, LONG_AFTER))
        assertFalse(brewery.keep(ale, cask, LONG_AFTER))
        assertEquals(ale.roundsInACask, state.aleRounds)
        assertEquals(0, state.money)
    }

    @Test
    fun `more barrels come after winning, each at its own price, and there are three at most`() = runBlocking {
        begin(AleStep.ENTERED, money = 1000)
        assertFalse(brewery.buyBarrel(ale))
        begin(AleStep.SELLS_ALE, money = ale.barrelPrices.sum())
        assertTrue(brewery.buyBarrel(ale))
        assertEquals(ale.barrelPrices[1], state.money)
        assertTrue(brewery.buyBarrel(ale))
        assertEquals(0, state.money)
        player.addMoney(1000)
        assertFalse(brewery.buyBarrel(ale))
        assertEquals(3, state.barrels)
    }

    private fun report(outcome: String, xp: Int = 25) = CombatReport(
        "company", "wolves", "Wolves", outcome, 10, 10, "", 0, 0, 0f, 0L, xpGranted = xp
    )

    @Test
    fun `a round is shared once after a win, and never without ale`() = runBlocking {
        var given = 0
        suspend fun share() = brewery.shareRound(ale, "company") { given += it }
        begin(AleStep.SELLS_ALE)
        store.report = report("VICTORY")
        assertFalse(share())
        begin(AleStep.SELLS_ALE, rounds = 2)
        store.report = report("DEFEAT", xp = 0)
        assertFalse(share())
        store.report = report("VICTORY")
        assertTrue(share())
        assertFalse(share())
        assertEquals("a tenth of 25, rounded up", 3, given)
        assertEquals(28, store.report!!.xpGranted)
        assertEquals(1, state.aleRounds)
    }

    private val apples = listOf(Stop("hedgerows", "apples"))
    private val chetwood = listOf(Stop("chetwood", "boar"))

    private fun findsIn(stops: List<Stop>, yeasts: String = "", step: AleStep = AleStep.ENTERED, lookedOn: Long = 0): Map<String?, Int> {
        begin(step, yeasts = yeasts)
        dao.state = state.copy(yeastLookedOn = lookedOn)
        return (1..5000).map { ale.lookForYeast(state, stops, land, TODAY, Random(it)).found?.id }.groupingBy { it }.eachCount()
    }

    @Test
    fun `yeast turns up as often as ale json says, orchard first and then honey`() {
        assertEquals(30f, findsIn(apples).getValue("orchard") / 50f, 3f)
        assertEquals(20f, findsIn(chetwood, yeasts = "orchard").getValue("honey") / 50f, 3f)
        assertEquals("a bit of everything has apples in it", setOf("orchard", null), findsIn(listOf(Stop("hedgerows"))).keys)
        assertEquals("no honey before orchard", setOf(null), findsIn(chetwood).keys)
        assertEquals("nothing left to find", setOf(null), findsIn(apples + chetwood, yeasts = "orchard,honey").keys)
    }

    @Test
    fun `nobody finds yeast in the wrong place, before they brew, or twice a day`() {
        assertEquals(setOf(null), findsIn(listOf(Stop("hedgerows", "sage"), Stop("south"), Stop("streams", "trout"))).keys)
        assertEquals(setOf(null), findsIn(apples, step = AleStep.COMPETITION).keys)
        assertEquals(setOf(null), findsIn(apples, lookedOn = TODAY).keys)
    }

    @Test
    fun `a day's look is used up, and finding one lets them look for the next`() = runBlocking {
        begin(AleStep.ENTERED)
        assertTrue(ale.lookForYeast(state, apples, land, TODAY).didLook)
        assertFalse(ale.lookForYeast(state, chetwood, land, TODAY).didLook)
        player.lookedForYeast(null, TODAY)
        assertEquals(TODAY, state.yeastLookedOn)
        player.lookedForYeast("orchard", TODAY)
        assertEquals(listOf("bakers", "orchard"), ale.yeastsOf(state).map { it.id })
        assertTrue(ale.lookForYeast(state, chetwood, land, TODAY).didLook)
    }

    @Test
    fun `apples from their own orchard can have yeast on them too, once a day`() = runBlocking {
        fun found(pickedId: String, yeasts: String = "") = (1..5000).count {
            begin(AleStep.ENTERED, yeasts = yeasts)
            ale.lookAtHome(state, pickedId, TODAY, Random(it)).found != null
        }
        assertEquals(30f, found("apples") / 50f, 3f)
        assertEquals("not in the mushroom cellar", 0, found("mushrooms"))
        assertEquals("honey is only in the Chetwood", 0, found("apples", yeasts = "orchard"))

        begin(AleStep.ENTERED)
        val (lucky, unlucky) = listOf(true, false).map { isFound -> (1..100).first { (ale.lookAtHome(state, "apples", TODAY, Random(it)).found != null) == isFound } }
        assertNull(brewery.lookAtHome(ale, "apples", TODAY, Random(unlucky)))
        assertNull("they've looked today", brewery.lookAtHome(ale, "apples", TODAY, Random(lucky)))
        assertEquals("orchard", brewery.lookAtHome(ale, "apples", TODAY + 1, Random(lucky))?.id)
        assertEquals(listOf("bakers", "orchard"), ale.yeastsOf(state).map { it.id })
    }

    @Test
    fun `every place and ingredient the yeasts name is real`() {
        for (yeast in ale.yeasts.filter { it.findChance > 0 }) {
            val places = lands.first { it.id == yeast.landId }.places
            assertTrue(yeast.placeId.isEmpty() || places.any { it.id == yeast.placeId })
            assertTrue(yeast.pickingId.isEmpty() || places.any { yeast.pickingId in it.ingredientIds })
            assertTrue(yeast.found.isNotEmpty() && yeast.hint.isNotEmpty())
        }
        assertNotNull(ale.yeasts.find { it.findChance == 0 })
    }

    private fun atTheInn(home: Household = Household(), change: (PlayerState) -> PlayerState = { it }) {
        dao.state = change(PlayerState(household = home.copy(landId = LONE_LANDS).saved()))
    }

    @Test
    fun `the Forsaken Inn's competition is its own, and starts with the oven`() = runBlocking {
        store.inventory.addIngredient(ale.ingredientId, ale.quantity * 2)
        atTheInn { it.copy(aleProgress = AleStep.SELLS_ALE.ordinal, barrels = 3, yeastIds = "orchard,honey", money = 1000, casks = "honey:1") }
        assertEquals("winning in Bree doesn't count", AleStep.NO_COMPETITION, state.aleStepHere)
        assertFalse(brewery.enter())
        player.changeHome { it.copy(built = setOf(INN_OVEN)) }
        assertTrue(brewery.enter())
        assertNull("the cask in Bree isn't here", brewery.judge(ale, Cask("honey", 1), LONG_AFTER))
        assertFalse("Bree's yeast is no use here", brewery.brew(ale, PLAIN.copy(yeastId = "honey"), now = 1))
        assertTrue(brewery.brew(ale, PLAIN, now = 1))
        assertFalse("one barrel to begin with", brewery.brew(ale, PLAIN, now = 1))
        val cask = state.brewery.casks.single()
        assertFalse(brewery.buyBarrel(ale))
        val winning = (1..100).first { Random(it).nextInt(100) < ale.ageOf(cask, LONG_AFTER)!!.winChance }
        assertTrue(brewery.judge(ale, cask, LONG_AFTER, Random(winning))!!.hasWon)
        assertTrue(brewery.buyBarrel(ale))
        assertEquals(AleStep.SELLS_ALE, state.aleStepHere)
        assertEquals(2, state.brewery.barrels)

        player.changeHome { it.copy(landId = BREE_LAND) }
        assertEquals("Bree's ale is just as they left it", Brewery(AleStep.SELLS_ALE.ordinal, barrels = 3, casks = listOf(Cask("honey", 1))), state.brewery)
    }

    @Test
    fun `an order filled in one place leaves the other waiting`() = runBlocking {
        val cask = Cask("bakers", 1)
        val now = 30L * 24 * HOUR_MS
        atTheInn(Household(breweries = mapOf(LONE_LANDS to Brewery(AleStep.SELLS_ALE.ordinal, casks = listOf(cask))))) { it.copy(aleProgress = AleStep.SELLS_ALE.ordinal, casks = "bakers:1") }
        assertNotNull(brewery.fillOrder(ale, cask, now))
        assertNull(brewery.fillOrder(ale, cask, now))
        player.changeHome { it.copy(landId = BREE_LAND) }
        assertNotNull(brewery.fillOrder(ale, cask, now))
    }

    @Test
    fun `the test button ages the ale at both inns, wherever they are`() = runBlocking {
        atTheInn(Household(aleOrderFrom = 99, breweries = mapOf(LONE_LANDS to Brewery(barrels = 2, casks = listOf(Cask("juniper", 50)), orderFrom = 99)))) { it.copy(casks = "honey:50") }
        player.changeEveryBrewery { ale -> ale.copy(casks = ale.casks.map { it.copy(filledAt = 1) }, orderFrom = 0) }
        assertEquals(Brewery(barrels = 2, casks = listOf(Cask("juniper", 1))), state.brewery)
        player.changeHome { it.copy(landId = BREE_LAND) }
        assertEquals(Brewery(casks = listOf(Cask("honey", 1))), state.brewery)
    }

    @Test
    fun `the Lone-lands have yeast of their own, on bilberries and then on juniper`() {
        fun next(vararg found: String): String? {
            atTheInn(Household(breweries = mapOf(LONE_LANDS to Brewery(AleStep.ENTERED.ordinal)))) { it.copy(yeastIds = found.joinToString(",")) }
            val everywhere = loneLands.places.flatMap { place -> place.ingredientIds.map { Stop(place.id, it) } }
            return (1..200).firstNotNullOfOrNull { ale.lookForYeast(state, everywhere, loneLands, TODAY, Random(it)).found?.id }
        }
        assertEquals("bilberry", next("orchard", "honey"))
        assertEquals("juniper", next("bilberry"))
        assertNull(next("bilberry", "juniper"))
        assertEquals(listOf("bakers", "bilberry", "juniper"), ale.yeastsOf(state).map { it.id })
    }

    @Test
    fun `the Pony's order pays more, and it doesn't want another for a few days`() = runBlocking {
        val days = ale.orderDays * 24 * HOUR_MS
        val first = Cask(ale.yeasts.first().id, filledAt = 0)
        val second = first.copy(filledAt = 1)
        val now = 30 * 24 * HOUR_MS
        begin(AleStep.SELLS_ALE, casks = listOf(first, second))
        val gold = brewery.fillOrder(ale, first, now)
        assertTrue(gold!! > ale.ageOf(first, now)!!.gold)
        assertEquals(gold, state.money)
        assertNull(brewery.fillOrder(ale, second, now + days - 1))
        assertEquals(1, state.aleCasks.size)
        assertEquals(gold, brewery.fillOrder(ale, second, now + days))
    }
}
