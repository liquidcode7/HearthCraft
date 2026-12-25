package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.model.BattleFind
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.possibleFinds
import com.liquidcode7.hearthcraft.data.model.rollFind
import com.liquidcode7.hearthcraft.ui.viewmodel.findLine
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The one thing a band might bring home after a win. */
class BattleFindTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) =
        javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()

    private val fights: List<Encounter> = json.decodeFromString(read("encounters"))
    private val ingredients: List<Ingredient> = json.decodeFromString(read("ingredients"))
    private val marsh = fights.first { it.id == "greycloaks_neekerbreekers" }

    @Test
    fun `about one win in three brings something home`() {
        val random = Random(1)
        val found = (1..9_000).count { rollFind(marsh, emptySet(), random) != null }
        assertTrue("$found in 9,000", found in 2_800..3_200)
    }

    @Test
    fun `a cutting the player can already grow never turns up`() {
        val grown = marsh.cuttings.toSet()
        assertFalse(possibleFinds(marsh, grown).any { it.isCutting })
        repeat(300) { assertFalse(rollFind(marsh, grown, Random(it))?.isCutting == true) }
    }

    @Test
    fun `every fight has something worth finding, even once everything can be grown`() {
        val everything = ingredients.map { it.id }.toSet()
        for (fight in fights) assertTrue(fight.id, possibleFinds(fight, everything).isNotEmpty())
    }

    @Test
    fun `only plants that grow in a garden come home as cuttings`() {
        val growable = ingredients.filter { it.cultivatable }.map { it.id }
        assertTrue(fights.flatMap { it.cuttings }.all { it in growable })
    }

    @Test
    fun `a fight with nothing to find never finds anything`() {
        val bare = marsh.copy(finds = emptyList(), cuttings = emptyList())
        repeat(100) { assertNull(rollFind(bare, emptySet(), Random(it))) }
        assertNull(findLine(bare, emptyList()) { it })
    }

    @Test
    fun `the player is told the chance and what it could be`() {
        val possible = listOf(BattleFind("athelas", isCutting = false), BattleFind("brookcress", isCutting = true))
        assertEquals("1 in 3 chance to bring home athelas or a brookcress cutting", findLine(marsh, possible) { it })
    }

    @Test
    fun `a long list of finds reads like a sentence`() {
        val possible = listOf(BattleFind("athelas", false), BattleFind("pepper", false), BattleFind("athelas", true))
        assertEquals("1 in 3 chance to bring home athelas, pepper or an athelas cutting", findLine(marsh, possible) { it })
    }
}
