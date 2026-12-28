package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.canBeCarriedBy
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import com.liquidcode7.hearthcraft.data.model.firstBearer
import com.liquidcode7.hearthcraft.data.model.nextRelic
import com.liquidcode7.hearthcraft.data.model.rollRelic
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.data.model.relicCarriedBy
import com.liquidcode7.hearthcraft.data.model.relics
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.random.Random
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

    private val people: List<BandMember> = json.decodeFromString(read("band_members.json"))
    private fun company(build: String) = chosenMembers(people, "greycloaks", build)
    private fun usersOf(relic: String, build: String) =
        company(build).filter { person -> all.single { it.id == relic }.canBeCarriedBy(person.role, person.fighterBuild) }.map { it.id }.toSet()
    private fun next(vararg won: String, build: String = "ranged") = nextRelic(all, WIGHT, won.toSet(), company(build))?.id

    @Test
    fun `the relics come from the Barrow-wight, and they bite him`() {
        val wight = fights.single { it.id == WIGHT }
        assertEquals(3, all.size)
        all.forEach { assertEquals(WIGHT, it.foundIn); assertEquals(wight.enemyCategory, it.bane) }
    }

    @Test
    fun `everyone has a relic they can use, and nobody can use someone else's`() {
        assertEquals(setOf("aldric", "borin_ironmantle"), usersOf("barrow_blade", "ranged"))
        assertEquals(setOf("aldric", "borin_ironmantle", "melee_fighter"), usersOf("barrow_blade", "melee"))
        assertEquals(setOf("mira"), usersOf("barrow_bow", "ranged"))
        assertEquals(setOf("cael"), usersOf("barrow_runes", "ranged"))
    }

    @Test
    fun `they come one at a time, and never twice`() {
        assertEquals("barrow_blade", next())
        assertEquals("barrow_bow", next("barrow_blade"))
        assertEquals("barrow_runes", next("barrow_blade", "barrow_bow"))
        assertNull(next("barrow_blade", "barrow_bow", "barrow_runes"))
        assertNull(nextRelic(all, "greycloaks_wolves", emptySet(), company("ranged")))
    }

    @Test
    fun `a company with no archer is never given the bow`() {
        assertEquals("barrow_runes", next("barrow_blade", build = "melee"))
        assertNull(next("barrow_blade", "barrow_runes", build = "melee"))
    }

    @Test
    fun `most wins bring none home`() {
        val blade = all.first()
        val random = Random(1)
        val found = (1..8_000).count { rollRelic(blade, random) != null }
        assertEquals(8_000f / blade.oneIn, found.toFloat(), 150f)
        assertTrue(blade.oneIn > fights.single { it.id == WIGHT }.findOneIn)
        assertNull(rollRelic(null))
    }

    @Test
    fun `whoever is the only one who can use it carries it at once, and otherwise the player chooses`() {
        fun first(relic: String) = firstBearer(all.single { it.id == relic }, company("ranged"))
        assertEquals("mira", first("barrow_bow"))
        assertEquals("cael", first("barrow_runes"))
        assertEquals("", first("barrow_blade"))
    }

    @Test
    fun `only one person carries it, and being paid twice doesn't take it off them`() = runBlocking {
        player.giveRelic("barrow_blade", "aldric")
        assertTrue("it hasn't been won yet", won.isEmpty())
        player.addRelic("barrow_blade", "")
        player.giveRelic("barrow_blade", "borin_ironmantle")
        player.giveRelic("barrow_blade", "aldric")
        player.addRelic("barrow_blade", "")
        assertEquals(mapOf("barrow_blade" to "aldric"), won)
        assertEquals(listOf("aldric"), company("ranged").filter { relicCarriedBy(it, all, won) != null }.map { it.id })
    }

    @Test
    fun `a blade saved with someone who can't use it does nothing for them`() {
        assertNull(relicCarriedBy(people.single { it.id == "mira" }, all, mapOf("barrow_blade" to "mira")))
    }

    private companion object { const val WIGHT = "greycloaks_barrow_chamber" }
}
