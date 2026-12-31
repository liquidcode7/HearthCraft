package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.landsFrom
import com.liquidcode7.hearthcraft.data.model.MapPoint
import com.liquidcode7.hearthcraft.data.model.isOpenTo
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** What's on the Missions map, and what can be opened. */
class MissionSpotsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val lands = landsFrom(listOf(read("land"), read("lone_lands"), read("trollshaws"), read("rivendell")))
    private val fights = json.decodeFromString<List<Encounter>>(read("encounters")).filterNot { it.parked }

    private fun detail(fight: Encounter, bandLevel: Int) = EncounterDetail(
        encounterId = fight.id, name = fight.name, difficulty = fight.difficulty, recLevel = fight.recLevel, story = "", flavorLine = fight.flavorLine,
        rewardMoneyMin = 0, rewardMoneyMax = 0, rewardMultiplier = 1, findLine = null, relicLine = null, stage = fight.stages.first(),
        approach = fight.approach, region = fight.region, needs = fight.needs, isDeeper = fights.any { it.deeper == fight.id }, enemyCategory = null, chargeLine = "", overrunLine = "", isUnlocked = fight.isOpenTo(bandLevel), landId = fight.landId, at = MapPoint(fight.x, fight.y)
    )
    private val onMap = fights.filter { it.landId == BREE_LAND }.map { it.id } - fights.map { it.deeper }.toSet()
    private fun spots(bandLevel: Int, land: Land = lands.first(), done: Set<String> = emptySet()) = missionSpots(land, fights.map { detail(it, bandLevel) }, done)

    @Test
    fun `the Forsaken Inn opens its door once the goblins are beaten, and Weathertop doesn't`() {
        fun closed(vararg done: String) = spots(bandLevel = 1, land = lands[1], done = done.toSet()).filterIsInstance<ClosedSpot>()
        fun open(vararg done: String) = closed(*done).filter { it.isOpen }.map { it.id }
        fun gifts(vararg done: String) = closed(*done).filter { it.hasGift }.map { it.id }
        assertEquals(emptyList<String>(), open())
        assertEquals("there's something at the door first", listOf("forsaken_inn"), gifts())
        assertEquals(emptyList<String>(), gifts("inn_still_lent"))
        assertEquals(listOf("forsaken_inn"), open("greycloaks_goblins"))
    }

    @Test
    fun `there's only a fight at Weathertop once the light shows, and it takes the old watchtower's place`() {
        fun there(vararg done: String) = spots(bandLevel = 18, land = lands[1], done = done.toSet()).filter { "weathertop" in it.id }
        assertTrue(there().single() is ClosedSpot)
        assertTrue(there("greycloaks_rhudaur_men").single() is ClosedSpot)
        assertEquals(false, (there("hope_brewed").single() as FightSpot).isLocked)
    }

    @Test
    fun `every fight is on the map from the start, and locked until the company is ready`() {
        fun open(bandLevel: Int) = spots(bandLevel).filterNot { it.isLocked }.map { it.id }
        assertEquals(onMap, spots(bandLevel = 1).map { it.id })
        assertEquals(listOf("greycloaks_neekerbreekers"), open(bandLevel = 1))
        assertEquals(onMap, open(bandLevel = 10))
    }

    @Test
    fun `a map only shows the fights in its own land`() {
        val east = spots(bandLevel = 10, lands[1])
        assertEquals(listOf("greycloaks_goblins"), east.filter { it is FightSpot && !it.isLocked }.map { it.id })
        assertTrue(east.none { it.id in onMap })
    }

    @Test
    fun `every fight has its own spot, clear of the others`() = lands.forEach { land ->
        val spots = spots(bandLevel = 1, land)
        assertTrue(spots.all { it.x in 0.05f..0.95f && it.y in 0.05f..0.95f })
        for (a in spots) for (b in spots) if (a.id < b.id) {
            assertTrue("${a.id} and ${b.id}", maxOf(abs(a.x - b.x), abs(a.y - b.y)) > 0.1f)
        }
    }
}
