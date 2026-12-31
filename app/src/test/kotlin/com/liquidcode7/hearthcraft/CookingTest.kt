package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.model.xpFrom
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.chanceOfEach
import com.liquidcode7.hearthcraft.data.model.cookPot
import com.liquidcode7.hearthcraft.data.model.cookMinutes
import com.liquidcode7.hearthcraft.data.model.servingsFrom
import com.liquidcode7.hearthcraft.data.model.LevelProgress
import com.liquidcode7.hearthcraft.data.model.cookingLevel
import com.liquidcode7.hearthcraft.data.model.isTopLevel
import com.liquidcode7.hearthcraft.data.model.skillFromLevel
import com.liquidcode7.hearthcraft.data.model.skill
import com.liquidcode7.hearthcraft.data.model.usualBest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The cooking level and care add up to one number, and that number sets the odds. */
class CookingTest {
    private val rules: Cooking = Json.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/cooking.json")!!.bufferedReader().readText()
    )
    private val toTop = (0..100_000).first { isTopLevel(rules, it) }                                       // as far as Bree-land goes
    private val toTheEnd = (0..100_000).first { cookingLevel(rules, it).level == rules.topLevel }          // as far as the Trollshaws go
    private val loneLands = rules.levelsPerLand     // the level its dishes start from

    @Test
    fun `every level takes more XP than the last, and each land starts again from an easy one`() {
        val reachedAt = (1..rules.topLevel).map { level -> (0..toTheEnd).first { cookingLevel(rules, it).level == level } }
        val needed = reachedAt.zipWithNext { now, next -> next - now }
        val inBree = needed.take(rules.levelsPerLand - 1)
        val later = needed.drop(rules.levelsPerLand - 1).chunked(rules.levelsPerLand)
        assertEquals("the Lone-lands and the Trollshaws", 2, later.size)
        for (land in later + listOf(inBree)) {
            assertEquals(rules.firstLevelXp, land.first())
            assertEquals(land.sorted().distinct(), land)
        }
        for (land in later) assertEquals("about as long as Bree-land took", 1f, land.sum().toFloat() / inBree.sum(), 0.3f)
        assertEquals(rules.topLevel, cookingLevel(rules, toTheEnd * 10).level)
    }

    @Test
    fun `new food starts hard again, a little harder than Bree food did on the first day`() {
        val arriving = skill(rules, toTop, withCare = true, hasKitchen = false, fromLevel = loneLands)
        assertTrue(arriving < skill(rules, 0, withCare = true, hasKitchen = false))
        assertEquals(100, skill(rules, toTheEnd, withCare = true, hasKitchen = true, fromLevel = loneLands))
        assertEquals("and Bree food doesn't get any easier", skill(rules, toTop, true, true), skill(rules, toTheEnd, true, true))
        assertEquals("it takes a new cook's time too", rules.carefulMinutes, cookMinutes(rules, withCare = true, xp = toTop, fromLevel = loneLands))
        assertEquals(rules.carefulMinutesAtTop, cookMinutes(rules, withCare = true, xp = toTheEnd, fromLevel = loneLands))
    }

    @Test
    fun `Bree food has nothing left to teach past level 10, and Lone-lands food does`() {
        assertTrue(isTopLevel(rules, toTop))
        assertFalse(isTopLevel(rules, toTop, fromLevel = loneLands))
        assertTrue(isTopLevel(rules, toTheEnd, fromLevel = loneLands))
    }

    @Test
    fun `the bar fills to the next level and starts again, and stays full at the top`() {
        assertEquals(LevelProgress(1, 0, rules.firstLevelXp), cookingLevel(rules, 0))
        assertEquals(LevelProgress(1, rules.firstLevelXp - 1, rules.firstLevelXp), cookingLevel(rules, rules.firstLevelXp - 1))
        assertEquals(2 to 0, cookingLevel(rules, rules.firstLevelXp).let { it.level to it.earned })
        assertEquals(1f, cookingLevel(rules, toTheEnd).fraction, 0f)
    }

    @Test
    fun `each level adds the same to every pot`() {
        assertEquals(rules.perLevel, skillFromLevel(rules, xp = 0))
        assertEquals(rules.perLevel * 2, skillFromLevel(rules, rules.firstLevelXp))
        assertEquals(rules.perLevel * rules.levelsPerLand, skillFromLevel(rules, toTop))
    }

    @Test
    fun `care adds the same amount however good the cook is`() {
        for (xp in listOf(0, 500, toTop)) {
            assertEquals(rules.care, skill(rules, xp, withCare = true, hasKitchen = false) - skill(rules, xp, withCare = false, hasKitchen = false))
        }
    }

    @Test
    fun `a better cook is quicker, and care always takes longer`() {
        for (care in listOf(false, true)) {
            val minutes = (0..toTop + 20).map { cookMinutes(rules, care, it) }
            assertTrue(minutes.zipWithNext().all { (now, next) -> next <= now })
            assertEquals(if (care) rules.carefulMinutesAtTop else rules.quickMinutesAtTop, minutes.last())
        }
        assertEquals(rules.quickMinutes, cookMinutes(rules, withCare = false, xp = 0))
        assertTrue((0..toTop).all { cookMinutes(rules, true, it) > cookMinutes(rules, false, it) })
    }

    @Test
    fun `there's room left over for the kitchen`() {
        assertTrue(skill(rules, toTop, withCare = true, hasKitchen = false) < 100)
    }

    @Test
    fun `the odds of every quality always add up to 100`() {
        for (number in 0..100) {
            val odds = chanceOfEach(rules, number)
            assertEquals("at $number", 100, odds.values.sum())
            assertTrue("at $number", odds.values.all { it >= 0 })
        }
    }

    @Test
    fun `a higher number never makes good food less likely`() {
        fun atLeast(number: Int, grade: Grade) = chanceOfEach(rules, number).filterKeys { it >= grade }.values.sum()
        for (grade in listOf(Grade.FINE, Grade.SUPERB, Grade.PRISTINE)) {
            (0..100).zipWithNext { now, next -> assertTrue("$grade at $next", atLeast(next, grade) >= atLeast(now, grade)) }
            assertTrue("$grade", atLeast(100, grade) > atLeast(0, grade))
        }
    }

    @Test
    fun `nobody ever cooks anything Crude`() {
        for (number in 0..100) assertTrue(Grade.CRUDE !in chanceOfEach(rules, number))
    }

    @Test
    fun `pots come out as often as the screen says they will`() {
        val random = Random(1)
        val pots = 20_000
        val cooked = (1..pots).groupingBy { cookPot(rules, 80, random) }.eachCount()
        chanceOfEach(rules, 80).forEach { (grade, chance) ->
            assertEquals("$grade", chance.toFloat(), 100f * (cooked[grade] ?: 0) / pots, 1.5f)
        }
    }

    @Test
    fun `the usual best is what a careful cook makes at least half the time`() {
        assertEquals(Grade.FINE, usualBest(rules, xp = 0, hasKitchen = false))
        assertEquals(Grade.SUPERB, usualBest(rules, xp = toTop, hasKitchen = false))
    }

    @Test
    fun `the top level, care and a proper kitchen make a hundred between them`() {
        assertEquals(100, rules.perLevel * rules.levelsPerLand + rules.care + rules.kitchen)
        assertEquals(rules.kitchen, skill(rules, 0, withCare = false, hasKitchen = true) - skill(rules, 0, withCare = false, hasKitchen = false))
    }

    @Test
    fun `a careful batch takes half an hour at the start, and never longer than the one before it`() {
        assertEquals(30, cookMinutes(rules, withCare = true, xp = 0))
        val minutes = (0..toTop).map { cookMinutes(rules, withCare = true, xp = it) }
        assertTrue(minutes.zipWithNext().all { (now, next) -> next <= now })
        assertEquals(20, minutes.last())
    }

    @Test
    fun `better food gives more XP, and even Common is worth cooking with care`() {
        val xp = listOf(Grade.COMMON, Grade.FINE, Grade.SUPERB, Grade.PRISTINE).map { xpFrom(rules, it, withCare = true) }
        assertEquals(xp.sorted().distinct(), xp)
        assertTrue(xp.first() > rules.quickXp)
    }

    @Test
    fun `cooking quickly over and over is never the fastest way to learn`() {
        for (xp in 0 until toTop step 10) {
            val quick = rules.quickXp.toFloat() / cookMinutes(rules, withCare = false, xp)
            val careful = rules.carefulXp[Grade.FINE.ordinal].toFloat() / cookMinutes(rules, withCare = true, xp)
            assertTrue("at $xp", quick < careful)
        }
    }

    @Test
    fun `care makes more servings, but quick cooking still feeds more in an hour`() {
        val (quick, careful) = listOf(false, true).map { care ->
            servingsFrom(rules, care) to servingsFrom(rules, care).toFloat() / cookMinutes(rules, care, xp = 0)
        }
        assertTrue(careful.first > quick.first)
        assertTrue(quick.second > careful.second)
    }
}
