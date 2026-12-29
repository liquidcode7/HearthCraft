package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.Grimoire
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class GrimoireDataTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `grimoires json has only the healing book`() {
        val raw = javaClass.classLoader!!.getResourceAsStream("data/grimoires.json")!!
            .bufferedReader().readText()
        val grimoires: List<Grimoire> = json.decodeFromString(raw)
        assertEquals(listOf("hoh_t1"), grimoires.map { it.id })
    }

    @Test
    fun `grimoire ids follow class_tTier convention`() {
        val raw = javaClass.classLoader!!.getResourceAsStream("data/grimoires.json")!!
            .bufferedReader().readText()
        val grimoires: List<Grimoire> = json.decodeFromString(raw)
        grimoires.forEach { g ->
            assertEquals("${g.grimoireClass}_t${g.tier}", g.id)
        }
    }

    private fun fight(id: String): Encounter {
        val raw = javaClass.classLoader!!.getResourceAsStream("data/encounters.json")!!
            .bufferedReader().readText()
        return json.decodeFromString<List<Encounter>>(raw).first { it.id == id }
    }

    @Test
    fun `wolf master has correct recLevel and grimoireDrops`() {
        val wolfMaster = fight("greycloaks_wolf_master")
        assertEquals(7, wolfMaster.recLevel)
        assertEquals(listOf("hoh_t1"), wolfMaster.grimoireDrops)
    }

    @Test
    fun `rhudaur men has correct recLevel`() = assertEquals(13, fight("greycloaks_rhudaur_men").recLevel)
}
