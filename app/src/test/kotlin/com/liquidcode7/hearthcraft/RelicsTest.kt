package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.data.model.relicCarriedBy
import com.liquidcode7.hearthcraft.data.model.relicToWin
import com.liquidcode7.hearthcraft.data.model.relics
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RelicsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name")!!.bufferedReader().readText()
    private val all: List<Relic> = json.decodeFromString(read("relics.json"))
    private val fights: List<Encounter> = json.decodeFromString(read("encounters.json"))

    private val dao = FakePlayerStateDao().apply { state = PlayerState() }
    private val player = PlayerRepository(dao)
    private val won get() = dao.state!!.relics

    @Test
    fun `the Barrow-blade comes from the Barrow-wight, and it bites him`() {
        val blade = all.single { it.id == "barrow_blade" }
        val wight = fights.single { it.id == blade.foundIn }
        assertTrue(wight.name.contains("Wight"))
        assertEquals(wight.enemyCategory, blade.bane)
    }

    @Test
    fun `only the first win brings it home`() {
        assertEquals("barrow_blade", relicToWin(all, "greycloaks_barrow_wight", emptySet())?.id)
        assertNull(relicToWin(all, "greycloaks_barrow_wight", setOf("barrow_blade")))
        assertNull(relicToWin(all, "greycloaks_wolves", emptySet()))
    }

    @Test
    fun `nobody carries it until the player chooses, and then only one person does`() = runBlocking {
        assertTrue(won.isEmpty())
        player.addRelic("barrow_blade")
        assertEquals(mapOf("barrow_blade" to ""), won)
        player.giveRelic("barrow_blade", "mira")
        player.giveRelic("barrow_blade", "aldric")
        assertNull(relicCarriedBy("mira", all, won))
        assertEquals("barrow_blade", relicCarriedBy("aldric", all, won)?.id)
    }

    @Test
    fun `being paid twice doesn't take it off whoever carries it`() = runBlocking {
        player.addRelic("barrow_blade")
        player.giveRelic("barrow_blade", "mira")
        player.addRelic("barrow_blade")
        assertEquals(mapOf("barrow_blade" to "mira"), won)
    }

    @Test
    fun `nobody can carry what hasn't been won`() = runBlocking {
        player.giveRelic("barrow_blade", "mira")
        assertTrue(won.isEmpty())
    }
}
