package com.liquidcode7.hearthcraft.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeterTest {

    private val damage = mapOf("aldric" to 300f, "mira" to 600f, "borin" to 100f, "cael" to 0f)

    @Test
    fun `whoever did the most is on top with a full bar`() {
        val lines = meterLines(damage) { 0f }
        assertEquals(listOf("mira", "aldric", "borin"), lines.map { it.id })
        assertEquals(listOf(1f, 0.5f, 1f / 6f), lines.map { it.barFraction })
    }

    @Test
    fun `everyone's share is out of what the whole company did`() =
        assertEquals(listOf(60, 30, 10), meterLines(damage) { 0f }.map { it.sharePercent })

    @Test
    fun `each line has its own speed`() =
        assertEquals(listOf(6f, 3f, 1f), meterLines(damage) { id -> damage.getValue(id) / 100f }.map { it.perSecond })

    @Test
    fun `nothing done yet means no lines`() = assertTrue(meterLines(mapOf("mira" to 0f)) { 0f }.isEmpty())

    @Test
    fun `big numbers are easy to read`() {
        assertEquals("950", readable(950.9f))
        assertEquals("42,904", readable(42_904f))
    }
}
