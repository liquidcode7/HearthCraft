package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.Ale
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.Fetch
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.LitLamp
import com.liquidcode7.hearthcraft.data.model.Supper
import com.liquidcode7.hearthcraft.ui.viewmodel.AleDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.LampDetail
import com.liquidcode7.hearthcraft.ui.viewmodel.SlateDetail
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val NOW = 1_000_000L

/** The one line each thing at the inn gets. */
class InnLinesTest {
    private val ale: Ale = Json { ignoreUnknownKeys = true }.decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/ale.json")!!.bufferedReader().readText())
    private fun ale(step: AleStep, orderFrom: Long = 0) = AleDetail(step, ale, emptyList(), 1, emptyList(), null, emptyMap(), 0, 0, orderFrom, "The Pony", false, Household())
    private fun slate(readyAt: Long) = slateLine(SlateDetail(Supper("trout", 20, 40, readyAt), "Buttered Trout", ""), NOW)

    @Test
    fun `tonight's supper is clean, then counts down, then is ready`() {
        assertEquals("", slateLine(SlateDetail(null, "", ""), NOW).status)
        assertEquals("1:00", slate(NOW + 60_000).status)
        assertFalse(slate(NOW + 1).isReady)
        assertTrue(slate(NOW).isReady && "40 gold" in slate(NOW).under)
    }

    @Test
    fun `whoever went for pipe-weed, and the lamp, are ready the moment their time is up`() {
        assertFalse(fetchLine(null, NOW).isReady || fetchLine(Fetch(emptyList(), NOW + 1), NOW).isReady)
        assertTrue(fetchLine(Fetch(emptyList(), NOW), NOW).isReady)
        fun lamp(readyAt: Long) = lampLine(LampDetail(LitLamp("trout", 0, "", readyAt, ""), "Buttered Trout", "", emptyList(), true), NOW)
        assertFalse(lamp(NOW + 1).isReady)
        assertTrue(lamp(NOW).isReady)
    }

    @Test
    fun `ale isn't mentioned until there's a competition, and an order without a cask isn't ready`() {
        assertNull(aleLine(ale(AleStep.NO_COMPETITION), NOW))
        assertTrue(aleLine(ale(AleStep.COMPETITION), NOW)!!.isReady)
        assertFalse(aleLine(ale(AleStep.SELLS_ALE), NOW)!!.isReady)
        assertEquals("It wants its next cask in 1:00.", aleLine(ale(AleStep.SELLS_ALE, NOW + 60_000), NOW)!!.under)
    }
}
