package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.MapPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where Home's mini map says the player is. Each stop here is 100 long, and the first 30 is the walk. */
class WhereaboutsTest {
    private val home = MapPoint(0f, 0f)
    private val wood = RouteStop("The Chetwood", MapPoint(1f, 0f))
    private val streams = RouteStop("Streams near Staddle", MapPoint(1f, 1f))
    private fun at(now: Long, vararg stops: RouteStop) =
        whereabouts(DayRoute(stops.toList(), startedAtMs = 1000, durationMs = stops.size * 100L, isBack = false), home, 1000 + now)

    @Test
    fun `the day starts at home, walking to the first place`() {
        assertEquals(Whereabouts(home, null, "The Chetwood", 30), at(0, wood, streams))
        val halfway = at(15, wood, streams)
        assertEquals(0.5f, halfway.at.x, 0.01f)
        assertEquals(15, halfway.msToNext)
    }

    @Test
    fun `at a place, it counts down to reaching the next one`() {
        assertEquals(Whereabouts(wood.at, "The Chetwood", "Streams near Staddle", 80), at(50, wood, streams))
        assertTrue(at(110, wood, streams).isWalking)
        assertEquals("Streams near Staddle", at(130, wood, streams).placeName)
    }

    @Test
    fun `the last place counts down to home, and the walk ends there on time`() {
        val last = at(150, wood, streams)
        assertNull(last.nextName)
        assertEquals(50, last.msToNext)
        assertTrue(at(190, wood, streams).isWalking)
        assertEquals(home, at(200, wood, streams).at)
    }

    @Test
    fun `staying in one place doesn't walk there again`() {
        assertEquals(Whereabouts(wood.at, "The Chetwood", "Streams near Staddle", 120), at(110, wood, wood, streams))
        assertEquals(Whereabouts(wood.at, "The Chetwood", null, 90), at(110, wood, wood))
    }

    @Test
    fun `the clock running past the end leaves them at home`() {
        assertEquals(Whereabouts(home, null, null, 0), at(5000, wood))
    }
}
