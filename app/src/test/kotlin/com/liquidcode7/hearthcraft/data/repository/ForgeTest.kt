package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.*
import kotlin.random.Random
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val TRIES = 2000

/** The forge: paying the smith, working a piece, what comes out, and who wears it. */
class ForgeTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val rules: ForgeRules = json.decodeFromString(read("forge"))
    private val gear: GearRules = json.decodeFromString(read("gear"))
    private val ingredients: List<Ingredient> = json.decodeFromString(read("ingredients"))
    private val armor = gear.pattern("mountain_armor")!!
    private val cloak = gear.pattern("mountain_cloak")!!
    private val supper = Serving("goat_and_chestnut_stew", Grade.SUPERB.ordinal)

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao()
    private val forge = ForgeRepository(store.inventory, PlayerRepository(dao), store.transactions)
    private val home get() = dao.state!!.home

    private suspend fun starting(home: Household = Household(learned = setOf("armor_open", "cloaks_open")), gold: Int = 1000) {
        dao.state = PlayerState(chosenBandId = "greycloaks", money = gold, household = home.copy(landId = RIVENDELL).saved())
        armor.takes.forEach { (id, count) -> store.inventory.addIngredient(id, count) }
        store.inventory.addPreparedFood(supper.recipeId, supper.grade)
    }

    @Test
    fun `every pattern can be made from what's found around Rivendell, in four sets of two`() {
        assertEquals(4, gear.patterns.map { it.set }.distinct().size)
        assertEquals(setOf("mig", "agi", "vit", "wil"), gear.patterns.map { it.stat }.toSet())
        assertTrue(gear.patterns.groupBy { it.set }.values.all { both -> both.map { it.slot }.toSet() == GearSlot.entries.toSet() && both.map { it.stat }.distinct().size == 1 })
        assertTrue(ingredients.map { it.id }.containsAll(gear.patterns.flatMap { it.takes.keys }))
        assertTrue(gear.patterns.all { it.level <= rules.topLevel })
        for (list in listOf(gear.meal, gear.health, gear.steady)) assertEquals("a number for each grade, going up", list.sorted(), list.also { assertEquals(Grade.entries.size, it.size) })
        assertTrue(rules.nextHeat.values.all { it.values.sum() == 100 } && rules.nextHeat.keys == Heat.entries.toSet())
        assertEquals(SmithMove.entries.toSet(), rules.moves.keys)
    }

    @Test
    fun `it's expensive, but a win or two in the troll's cave always goes a good way toward a piece`() {
        val cave = json.decodeFromString<List<Encounter>>(read("encounters")).first { it.id == "greycloaks_old_troll" }
        for (pattern in gear.patterns) assertTrue(pattern.id, pattern.gold in cave.rewardMoneyMax + 1..cave.rewardMoneyMin * 5 / 2)
    }

    @Test
    fun `a piece is paid for once, all of it, or not at all`() = runBlocking {
        starting(gold = armor.gold - 1)
        assertFalse("not enough gold", forge.start(armor, supper, rules, seed = 1))
        assertEquals(armor.takes["dwarf_iron"], store.inventory.ingredientQty("dwarf_iron"))
        starting(Household())
        assertFalse("the smith hasn't asked them in", forge.start(armor, supper, rules, seed = 1))

        starting(gold = 5000)
        assertTrue(forge.start(armor, supper, rules, seed = 1))
        assertEquals(5000 - armor.gold, dao.state!!.money)
        assertEquals("7 moves for a Superb supper", 7, rules.anvil(home.forging!!).movesLeft)
        assertFalse("one at a time", forge.start(armor, supper, rules, seed = 1))
        assertEquals(5000 - armor.gold, dao.state!!.money)
    }

    @Test
    fun `it comes back just as it was, and the last move finishes it once`() = runBlocking {
        starting()
        forge.start(armor, supper, rules, seed = 7)
        assertNull(forge.work(SmithMove.SHAPE, rules))
        val left = rules.anvil(home.forging!!)
        assertEquals("the same after closing the app", left, rules.anvil(json.decodeFromString<Forging>(Json.encodeToString(Forging.serializer(), home.forging!!))))
        assertEquals(6, left.movesLeft)
        repeat(5) { assertNull(forge.work(SmithMove.REFINE, rules)) }
        val made = forge.work(SmithMove.REFINE, rules)
        assertEquals(listOf(made), home.gear)
        assertNull(home.forging)
        assertNull("nothing left to work on", forge.work(SmithMove.REFINE, rules))
        assertEquals(1, home.gear.size)
        assertEquals(rules.xp[made!!.grade], home.smithingXp)
        assertTrue(FIRST_PIECE in home.done && ANVIL_BARE !in home.done)
    }

    @Test
    fun `nothing at all still gives a Crude one`() =
        assertEquals(Grade.CRUDE, rules.gradeOf(Anvil(0f, 100f, Heat.WARM, 0)))

    @Test
    fun `the heat decides what a move is worth, and Steady doubles the next one`() {
        fun after(vararg moves: SmithMove) = rules.anvil(Forging("x", seed = 3, moves = 6, level = 1, done = moves.toList()))
        assertEquals("glowing", rules.shape * rules.bestHeat, after(SmithMove.SHAPE).finished, .01f)
        assertEquals(rules.refine * rules.worstHeat, after(SmithMove.REFINE).quality, .01f)
        val steady = after(SmithMove.STEADY)
        assertTrue(steady.isSteady && !rules.canDo(SmithMove.STEADY, steady, level = 1))
        val once = when (steady.heat) { Heat.GLOWING -> rules.bestHeat; Heat.WARM -> 1f; Heat.COOLING -> rules.worstHeat }
        assertEquals(minOf(100f, rules.shape * once * 2), after(SmithMove.STEADY, SmithMove.SHAPE).finished, .01f)
        assertFalse("Reheat opens later", rules.canDo(SmithMove.REHEAT, steady.copy(heat = Heat.COOLING), level = 1))
        assertTrue(rules.canDo(SmithMove.REHEAT, steady.copy(heat = Heat.COOLING), level = 3))
    }

    /** Looks at the heat and at what's still missing. */
    private fun careful(now: Anvil, level: Int): SmithMove {
        val shapes = (100f - now.finished) / 33f
        return when (now.heat) {
            Heat.WARM -> when {
                !now.isSteady && now.movesLeft > 1 -> if (rules.isKnown(SmithMove.DRAW_OUT, level) && shapes > .3f) SmithMove.DRAW_OUT else SmithMove.STEADY
                shapes >= now.movesLeft - 1 -> SmithMove.SHAPE
                else -> SmithMove.REFINE
            }
            Heat.GLOWING -> if (now.finished < 95f) SmithMove.SHAPE else if (!now.isSteady && now.movesLeft > 1) SmithMove.STEADY else SmithMove.REFINE
            Heat.COOLING -> when {
                shapes < now.movesLeft - .3f -> SmithMove.REFINE
                rules.canDo(SmithMove.REHEAT, now, level) -> SmithMove.REHEAT
                else -> SmithMove.SHAPE
            }
        }
    }

    /** Out of 100, how often it comes out this good or better. */
    private fun oddsOf(grade: Grade, level: Int, moves: Int, pick: (Anvil, Int, Random) -> SmithMove): Int {
        val dice = Random(5)
        return (0 until TRIES).count { seed ->
            var piece = Forging("x", seed.toLong(), moves, level)
            while (!rules.anvil(piece).isDone) piece = piece.copy(done = piece.done + pick(rules.anvil(piece), level, dice))
            rules.gradeOf(rules.anvil(piece)) >= grade
        } * 100 / TRIES
    }

    @Test
    fun `watching the metal beats tapping anything, and both practice and a good supper help`() {
        val watching = { now: Anvil, level: Int, _: Random -> careful(now, level) }
        val tapping = { now: Anvil, level: Int, dice: Random -> SmithMove.entries.filter { rules.canDo(it, now, level) }.random(dice) }
        val beginner = oddsOf(Grade.SUPERB, level = 1, moves = 7, watching)
        println("Superb or better: beginner $beginner, level 3 ${oddsOf(Grade.SUPERB, 3, 7, watching)}, level 10 ${oddsOf(Grade.SUPERB, 10, 7, watching)}, tapping at level 10 ${oddsOf(Grade.SUPERB, 10, 7, tapping)}. Pristine: ${listOf(1, 3, 6, 10).map { oddsOf(Grade.PRISTINE, it, 8, watching) }}. Fine for a beginner: ${oddsOf(Grade.FINE, 1, 7, watching)}, tapping ${oddsOf(Grade.FINE, 1, 7, tapping)}")
        assertTrue("a beginner can do it now and then: $beginner", beginner in 20..50)
        assertTrue(oddsOf(Grade.FINE, level = 1, moves = 7, watching) > 80)
        assertTrue(oddsOf(Grade.FINE, level = 1, moves = 7, tapping) < 30)
        assertTrue(oddsOf(Grade.SUPERB, level = 10, moves = 7, watching) > beginner + 20)
        assertTrue("a poor supper costs them", oddsOf(Grade.SUPERB, level = 1, moves = 5, watching) < 5)
        assertTrue("nobody starts with Pristine", oddsOf(Grade.PRISTINE, level = 1, moves = 7, watching) < 5)
    }

    @Test
    fun `a Superb one means they can make a Fine one at once, for the same price`() = runBlocking {
        val before = Household(learned = setOf("armor_open"), gear = listOf(Gear(0, armor.id, Grade.FINE.ordinal)))
        starting(before)
        assertNull(forge.makeQuickly(armor, supper, rules))
        starting(before.copy(gear = listOf(Gear(0, armor.id, Grade.SUPERB.ordinal))))
        val made = forge.makeQuickly(armor, supper, rules)
        assertNotNull(made)
        assertEquals(Grade.FINE.ordinal, made!!.grade)
        assertEquals(1000 - armor.gold, dao.state!!.money)
    }

    @Test
    fun `better patterns open with practice, and the covered anvil is empty after a few pieces`() {
        val new = Household(learned = setOf("armor_open"))
        assertTrue(rules.isOpen(armor, new))
        assertFalse("cloaks wait for the wool", rules.isOpen(cloak, new))
        assertFalse(rules.isOpen(gear.pattern("forge_armor")!!, new))
        val practiced = (1..rules.anvilBareAfter).fold(new) { now, _ -> now.making(armor.id, Grade.FINE, rules.xp[2], rules) }
        assertTrue(rules.isOpen(gear.pattern("forge_armor")!!, practiced))
        assertTrue(ANVIL_BARE in practiced.done)
        assertEquals(listOf(0, 1, 2, 3), practiced.gear.map { it.id })
    }

    @Test
    fun `everyone wears one of each, and a piece is only ever on one person`() = runBlocking {
        starting(Household(gear = listOf(Gear(0, armor.id, 2), Gear(1, armor.id, 3), Gear(2, cloak.id, 2))))
        forge.wear("borin", 0, gear); forge.wear("borin", 2, gear)
        assertEquals("Mountain", gear.outfitOf(home.wornBy("borin")).set)
        forge.wear("borin", 1, gear)
        assertEquals("the new armor instead of the old", setOf(1, 2), home.wornBy("borin").map { it.id }.toSet())
        forge.wear("mira", 2, gear)
        assertEquals(listOf(1), home.wornBy("borin").map { it.id })
        forge.takeOff("borin", GearSlot.ARMOR, gear)
        assertEquals(Outfit(), gear.outfitOf(home.wornBy("borin")))
    }
}
