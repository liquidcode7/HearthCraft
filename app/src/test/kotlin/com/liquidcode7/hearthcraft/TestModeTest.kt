package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.repository.xpToNextLevelFrom
import com.liquidcode7.hearthcraft.data.model.levelForCombatXp
import com.liquidcode7.hearthcraft.worker.Promised
import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.repository.aged
import com.liquidcode7.hearthcraft.data.repository.hurried
import com.liquidcode7.hearthcraft.data.repository.ripe
import com.liquidcode7.hearthcraft.data.model.Fetch
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.Journey
import com.liquidcode7.hearthcraft.data.model.Supper
import com.liquidcode7.hearthcraft.data.repository.startedAtFor
import com.liquidcode7.hearthcraft.data.repository.dayNumber
import com.liquidcode7.hearthcraft.data.repository.timerMs
import com.liquidcode7.hearthcraft.worker.CookingWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val NOW = 1_800_000_000_000L

class TestModeTest {
    @Test
    fun `an hour takes a minute when timers are fast, and an hour when they aren't`() {
        assertEquals(HOUR_MS / 60, timerMs(HOUR_MS, isFast = true))
        assertEquals(HOUR_MS, timerMs(HOUR_MS, isFast = false))
    }

    @Test
    fun `a fast timer still runs for a second, and is never longer than the real one`() {
        assertEquals(1_000L, timerMs(3_000L, isFast = true))
        assertEquals(500L, timerMs(500L, isFast = true))
    }

    @Test
    fun `finishing ripens what's growing and leaves bare beds alone`() {
        assertEquals(NOW, GardenBed(0, "sage", readyAt = NOW + HOUR_MS).ripe(NOW).readyAt)
        assertEquals("already ripe", NOW - 5, GardenBed(0, "sage", readyAt = NOW - 5).ripe(NOW).readyAt)
        assertEquals(GardenBed(1), GardenBed(1).ripe(NOW))
        assertEquals(NOW, LeafBed(0, "old_toby", readyAt = NOW + HOUR_MS).ripe(NOW).readyAt)
        assertEquals(LeafBed(1), LeafBed(1).ripe(NOW))
    }

    @Test
    fun `finishing makes pipe-weed as old as it gets and keeps every pipeful`() {
        val jar = LeafJar(0, "old_toby", pipefuls = 3, filledAt = NOW)
        val aged = jar.aged(NOW)
        assertTrue(NOW - aged.filledAt >= 72 * HOUR_MS)
        assertEquals(jar, aged.copy(filledAt = NOW))
    }

    @Test
    fun `a batch finished early comes out the same as it would have`() {
        val batch = CookingWorker.buildRequest("mushroom_supper", HOUR_MS, slot = 1, Promised(Grade.SUPERB, xp = 60, servings = 3))
        assertEquals(Promised(Grade.SUPERB, 60, 3), CookingWorker.promised(batch.tags))
        val early = CookingWorker.buildRequest("mushroom_supper", 0, slot = 1, Promised(Grade.SUPERB, xp = 60, servings = 3), id = batch.id)
        assertEquals("the same job, so it can't pay twice", batch.id, early.id)
        assertEquals(batch.workSpec.input, early.workSpec.input)
    }

    @Test
    fun `a batch from before this is left to finish by itself`() = assertNull(CookingWorker.promised(setOf("CookingWorker")))

    @Test
    fun `turning on fast timers hurries them along the Road, unless they've arrived`() {
        val fast = { left: Long -> timerMs(left, isFast = true) }
        val onTheWay = Household(journey = Journey(leftAt = NOW - HOUR_MS, arrivesAt = NOW + HOUR_MS))
        assertEquals(NOW + 60_000L, onTheWay.hurried(NOW, fast).journey!!.arrivesAt)
        assertEquals(onTheWay.journey, onTheWay.hurried(NOW + 2 * HOUR_MS, fast).journey)
    }

    @Test
    fun `turning on fast timers shortens what's left of something already going, and only that`() {
        val fast = { left: Long -> timerMs(left, isFast = true) }
        val halfway = startedAtFor(startedAt = NOW - HOUR_MS, durationMs = 2 * HOUR_MS, now = NOW, newWait = fast)
        assertEquals("an hour was left, so now it's a minute", NOW + 60_000L, halfway + 2 * HOUR_MS)
        val overdue = startedAtFor(startedAt = NOW - 3 * HOUR_MS, durationMs = HOUR_MS, now = NOW, newWait = fast)
        assertEquals("one that's done stays done", NOW, overdue + HOUR_MS)
    }

    @Test
    fun `turning on fast timers hurries what's growing, what the house is making, and supper`() {
        val fast = { left: Long -> timerMs(left, isFast = true) }
        val inAnHour = NOW + HOUR_MS
        val inAMinute = NOW + 60_000L
        assertEquals(inAMinute, GardenBed(0, "sage", readyAt = inAnHour).hurried(NOW, fast).readyAt)
        assertEquals("already ripe", NOW - 5, GardenBed(0, "sage", readyAt = NOW - 5).hurried(NOW, fast).readyAt)
        assertEquals(GardenBed(1), GardenBed(1).hurried(NOW, fast))
        assertEquals(inAMinute, LeafBed(0, "old_toby", readyAt = inAnHour).hurried(NOW, fast).readyAt)
        assertEquals(LeafBed(1), LeafBed(1).hurried(NOW, fast))
        assertEquals(inAMinute, Household(fetching = Fetch(listOf("old_toby"), backAt = inAnHour)).hurried(NOW, fast).fetching!!.backAt)
        val home = Household(readyAt = mapOf("orchard" to inAnHour), supper = Supper("mushroom_supper", 3, 10, readyAt = inAnHour)).hurried(NOW, fast)
        assertEquals(mapOf("orchard" to inAMinute), home.readyAt)
        assertEquals(inAMinute, home.supper?.readyAt)
    }

    @Test
    fun `training is always exactly one level`() {
        for (xp in listOf(0, 1, 29, 100, 500)) {
            val before = levelForCombatXp(xp)
            assertEquals(before + 1, levelForCombatXp(xp + xpToNextLevelFrom(xp)))
            assertEquals(before, levelForCombatXp(xp + xpToNextLevelFrom(xp) - 1))
        }
    }

    @Test
    fun `with fast timers a day is 24 minutes, so they can look for yeast again`() {
        val now = 1_800_000_000_000L
        val fastDay = 24 * 60_000L
        assertEquals(dayNumber(now, isFast = true) + 1, dayNumber(now + fastDay, isFast = true))
        assertEquals(dayNumber(now, isFast = false) + 1, dayNumber(now + 24 * HOUR_MS, isFast = false))
    }
}
