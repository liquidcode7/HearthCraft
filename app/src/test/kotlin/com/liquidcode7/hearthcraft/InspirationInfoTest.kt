package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.model.InspirationInfo
import com.liquidcode7.hearthcraft.data.model.inspirationName
import com.liquidcode7.hearthcraft.data.model.inspirationsOf
import com.liquidcode7.hearthcraft.engine.Inspiration
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What each person's page says they can do in a Dark Hour. */
class InspirationInfoTest {
    private val all: List<InspirationInfo> = Json.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/inspirations.json")!!.bufferedReader().readText()
    )

    @Test
    fun `everything the fight can do has a name and a description`() {
        assertEquals(Inspiration.entries.map { it.id }.toSet(), all.map { it.id }.toSet())
        assertTrue(all.all { it.name.isNotBlank() && it.text.isNotBlank() })
    }

    @Test
    fun `everyone has one, and the Keeper has two`() {
        fun names(role: String, build: String = "ranged") = inspirationsOf(all, role, build).map { it.name }
        assertEquals(listOf("Red Dawn"), names("Captain"))
        assertEquals(1, names("warden").size)
        assertEquals(2, names("keeper").size)
        assertEquals(listOf("Black Arrow"), names("fighter"))
        assertEquals(listOf("Bullroarer's Five-Iron"), names("fighter", "melee"))
    }

    @Test
    fun `the melee Fighter's goes by its own name`() {
        assertEquals("Black Arrow", inspirationName(all, "black_arrow", "ranged"))
        assertEquals("Bullroarer's Five-Iron", inspirationName(all, "black_arrow", "melee"))
    }
}
