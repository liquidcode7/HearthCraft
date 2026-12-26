package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.GuideEntry
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the player is told about how fights work. */
class FightGuideTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(file: String) = javaClass.classLoader!!.getResourceAsStream("data/$file")!!.bufferedReader().readText()

    @Test
    fun `every entry in the Journal has a name and a description`() {
        val guide: List<GuideEntry> = json.decodeFromString(read("fight_guide.json"))
        assertTrue(guide.isNotEmpty())
        assertTrue(guide.all { it.name.isNotBlank() && it.text.isNotBlank() })
    }

    @Test
    fun `every enemy that charges says so on the fight screen`() {
        val fights: List<Encounter> = json.decodeFromString(read("encounters.json"))
        val charging = fights.filter { fight -> fight.stages.any { it.charge > 0f } }
        assertTrue(charging.isNotEmpty())
        assertTrue(charging.all { it.chargeLine.isNotBlank() })
    }
}
