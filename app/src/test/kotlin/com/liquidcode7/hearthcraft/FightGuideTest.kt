package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.GuideEntry
import com.liquidcode7.hearthcraft.ui.screen.typeName
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the player is told about how fights work. */
class FightGuideTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(file: String) = javaClass.classLoader!!.getResourceAsStream("data/$file")!!.bufferedReader().readText()

    @Test
    fun `every entry in the guide has a name and a description`() {
        val guide: List<GuideEntry> = json.decodeFromString(read("fight_guide.json"))
        assertTrue(guide.isNotEmpty())
        assertTrue(guide.all { it.name.isNotBlank() && it.text.isNotBlank() })
    }

    @Test
    fun `the guide explains every type of fight`() {
        val guide: List<GuideEntry> = json.decodeFromString(read("fight_guide.json"))
        FightType.entries.forEach { type -> assertTrue("$type", guide.any { it.name == typeName(type) }) }
    }

    @Test
    fun `the guide explains armor, now that something wears it`() {
        val fights: List<Encounter> = json.decodeFromString<List<Encounter>>(read("encounters.json")).filterNot { it.parked }
        val guide: List<GuideEntry> = json.decodeFromString(read("fight_guide.json"))
        assertTrue(fights.any { fight -> fight.stages.any { it.physMitPct > 0f } })
        assertTrue(guide.any { it.name == "Armor" })
    }

    @Test
    fun `every fight says why they have to go`() {
        val fights: List<Encounter> = json.decodeFromString(read("encounters.json"))
        assertTrue(fights.all { it.flavorIntro.isNotBlank() })
    }

    @Test
    fun `every enemy that charges says so on the fight screen`() {
        val fights: List<Encounter> = json.decodeFromString(read("encounters.json"))
        val charging = fights.filter { fight -> fight.stages.any { it.charge > 0f } }
        assertTrue(charging.isNotEmpty())
        assertTrue(charging.all { it.chargeLine.isNotBlank() })
    }
}
