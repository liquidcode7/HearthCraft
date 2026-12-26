package com.liquidcode7.hearthcraft.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test

/** Filling the morning, noon and evening from the map. */
class DayPlanTest {
    private val boar = StopPlan("chetwood", "boar")
    private val trout = StopPlan("streams", "trout")
    private val east = StopPlan("east")
    private val free = listOf<StopPlan?>(null, null, null)

    @Test
    fun `three taps make a day in three different places`() {
        val day = listOf(boar, trout, east).fold(free) { day, stop -> planFor(stop, partsFor(stop, day), day) }
        assertEquals(listOf(boar, trout, east), day)
    }

    @Test
    fun `one place can have half the day or all of it`() {
        assertEquals(listOf(boar, boar, null), planFor(boar, setOf(0, 1), free))
        assertEquals(listOf(boar, boar, boar), planFor(boar, setOf(0, 1, 2), listOf(trout, null, east)))
    }

    @Test
    fun `opening a place again shows the parts it has, and it can be moved`() {
        val day = listOf(boar, trout, null)
        assertEquals(setOf(1), partsFor(trout, day))
        assertEquals(listOf(boar, null, trout), planFor(trout, setOf(2), day))
    }

    @Test
    fun `two things from one place can share a day`() {
        val mushrooms = StopPlan("chetwood", "mushrooms")
        assertEquals(listOf(boar, mushrooms, null), planFor(mushrooms, setOf(1), listOf(boar, null, null)))
    }

    @Test
    fun `nothing is offered when the day is full, so nothing is replaced by accident`() {
        assertEquals(emptySet<Int>(), partsFor(StopPlan("hedgerows", "sage"), listOf(boar, trout, east)))
    }

    @Test
    fun `exploring can't be given more trips than there are things to find`() {
        assertEquals(setOf(2), togglePart(2, setOf(0), most = 1))
        assertEquals(setOf(0, 2), togglePart(2, setOf(0), most = 2))
        assertEquals(emptySet<Int>(), togglePart(0, setOf(0), most = 1))
    }
}
