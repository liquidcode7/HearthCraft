package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.model.xpFrom
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.chanceOfEach
import com.liquidcode7.hearthcraft.data.model.cookPot
import com.liquidcode7.hearthcraft.data.model.cookMinutes
import com.liquidcode7.hearthcraft.data.model.servingsFrom
import com.liquidcode7.hearthcraft.data.model.practiceFrom
import com.liquidcode7.hearthcraft.data.model.skill
import com.liquidcode7.hearthcraft.data.model.usualBest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Practice and care add up to one number, and that number sets the odds. */
class CookingTest {
    private val rules: Cooking = Json.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/cooking.json")!!.bufferedReader().readText()
    )
    private val toMaster = rules.xpToMaster

    @Test
    fun `practice grows with XP, and stops at the most there is`() {
        assertEquals(0, practiceFrom(rules, xp = 0))
        assertTrue((0..toMaster step rules.carefulXp.min() * 2).zipWithNext().all { (now, next) -> practiceFrom(rules, next) > practiceFrom(rules, now) })
        assertEquals(rules.mostPractice / 2, practiceFrom(rules, xp = toMaster / 2))
        assertEquals(rules.mostPractice, practiceFrom(rules, xp = toMaster))
        assertEquals(rules.mostPractice, practiceFrom(rules, xp = toMaster + 50))
    }

    @Test
    fun `care adds the same amount however practiced the cook is, and takes longer`() {
        for (times in listOf(0, 5, toMaster)) {
            assertEquals(rules.care, skill(rules, times, withCare = true, hasKitchen = false) - skill(rules, times, withCare = false, hasKitchen = false))
        }
    }

    @Test
    fun `the more a dish is made the faster it cooks, and care always takes longer`() {
        for (care in listOf(false, true)) {
            val minutes = (0..toMaster + 20).map { cookMinutes(rules, care, xp = it, allXp = rules.firstXp) }
            assertTrue(minutes.zipWithNext().all { (now, next) -> next <= now })
            assertEquals(if (care) rules.carefulMinutes else rules.quickMinutes, minutes.first())
            assertEquals(if (care) rules.carefulMinutesMastered else rules.quickMinutesMastered, minutes[toMaster])
            assertEquals(minutes[toMaster], minutes.last())
        }
        assertTrue((0..toMaster).all { cookMinutes(rules, true, it, rules.firstXp) > cookMinutes(rules, false, it, rules.firstXp) })
        assertTrue(rules.quickMinutesMastered < rules.quickMinutes && rules.carefulMinutesMastered < rules.carefulMinutes)
    }

    @Test
    fun `there's room left over for the kitchen`() {
        assertTrue(skill(rules, toMaster, withCare = true, hasKitchen = false) < 100)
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
        assertEquals(Grade.SUPERB, usualBest(rules, xp = toMaster, hasKitchen = false))
    }

    @Test
    fun `practice, care and a proper kitchen make a hundred between them`() {
        assertEquals(100, rules.mostPractice + rules.care + rules.kitchen)
        assertEquals(rules.kitchen, skill(rules, 0, withCare = false, hasKitchen = true) - skill(rules, 0, withCare = false, hasKitchen = false))
    }

    @Test
    fun `a new cook's first careful batches are short`() {
        assertEquals(rules.firstCarefulMinutes, cookMinutes(rules, withCare = true, xp = 0, allXp = rules.firstXp - 1))
        assertEquals(rules.carefulMinutes, cookMinutes(rules, withCare = true, xp = 0, allXp = rules.firstXp))
        assertTrue(rules.firstCarefulMinutes in rules.quickMinutes + 1 until rules.carefulMinutes)
    }

    @Test
    fun `better food gives more XP, and even Common is worth cooking with care`() {
        val xp = listOf(Grade.COMMON, Grade.FINE, Grade.SUPERB, Grade.PRISTINE).map { xpFrom(rules, it, withCare = true) }
        assertEquals(xp.sorted().distinct(), xp)
        assertTrue(xp.first() > rules.quickXp)
    }

    @Test
    fun `cooking quickly over and over is never the fastest way to learn`() {
        for (xp in 0 until toMaster step 10) {
            val quick = rules.quickXp.toFloat() / cookMinutes(rules, withCare = false, xp, allXp = rules.firstXp)
            val careful = rules.carefulXp[Grade.FINE.ordinal].toFloat() / cookMinutes(rules, withCare = true, xp, allXp = rules.firstXp)
            assertTrue("at $xp", quick < careful)
        }
    }

    @Test
    fun `care makes more servings, but quick cooking still feeds more in an hour`() {
        val (quick, careful) = listOf(false, true).map { care ->
            servingsFrom(rules, care) to servingsFrom(rules, care).toFloat() / cookMinutes(rules, care, xp = 0, allXp = rules.firstXp)
        }
        assertTrue(careful.first > quick.first)
        assertTrue(quick.second > careful.second)
    }
}
