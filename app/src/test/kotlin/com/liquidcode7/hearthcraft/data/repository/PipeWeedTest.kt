package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.PipeWeed
import com.liquidcode7.hearthcraft.data.model.Smoker
import com.liquidcode7.hearthcraft.data.model.ageOf
import com.liquidcode7.hearthcraft.data.model.nextAge
import com.liquidcode7.hearthcraft.data.model.pipesForTheCook
import com.liquidcode7.hearthcraft.data.model.leaf
import com.liquidcode7.hearthcraft.data.model.pipefulsOf
import com.liquidcode7.hearthcraft.engine.Comfort
import com.liquidcode7.hearthcraft.data.model.saved
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val TOBY = "old_toby"
private const val SOUTHLINCH = "southlinch"

class PipeWeedTest {
    private val rules: PipeWeed = Json.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/pipeweed.json")!!.bufferedReader().readText()
    )
    private val ripe = rules.hoursToGrow * HOUR_MS
    private val dao = FakePlayerStateDao().apply { state = PlayerState(household = Household(leaves = setOf(TOBY, SOUTHLINCH)).saved()) }
    private val weed = InMemoryStore().pipeWeed(PlayerRepository(dao))

    private suspend fun jars() = weed.observeJars().first()
    private suspend fun beds() = weed.observeBeds().first()
    private suspend fun growAndPick(leaf: String, bed: Int = 0, now: Long = 0) {
        assertTrue(weed.plant(rules, bed, leaf, now))
        assertTrue(weed.harvest(rules, bed, now + ripe))
    }

    @Test
    fun `a leaf they haven't found can't be planted`() = runBlocking {
        weed.digFirstBed()
        dao.state = PlayerState(household = Household(leaves = setOf(SOUTHLINCH)).saved())
        assertFalse(weed.plant(rules, 0, TOBY, now = 0))
        assertTrue(weed.plant(rules, 0, SOUTHLINCH, now = 0))
    }

    @Test
    fun `a leaf planted with fast timers on is ready sooner`() = runBlocking {
        weed.digFirstBed()
        assertTrue(weed.plant(rules, 0, TOBY, now = 0) { timerMs(it, isFast = true) })
        assertFalse(weed.harvest(rules, 0, now = ripe / 60 - 1))
        assertTrue(weed.harvest(rules, 0, now = ripe / 60))
    }

    @Test
    fun `a ripe bed fills one jar, once, and leaves the bed bare`() = runBlocking {
        weed.digFirstBed()
        weed.plant(rules, 0, TOBY, now = 0)
        assertFalse(weed.harvest(rules, 0, now = ripe - 1))
        assertTrue(weed.harvest(rules, 0, now = ripe))
        assertFalse(weed.harvest(rules, 0, now = ripe * 5))
        assertEquals(listOf(LeafJar(0, TOBY, rules.harvest, filledAt = ripe)), jars())
        assertNull(beds().single().leafId)
    }

    @Test
    fun `with every jar full, a ripe bed waits for one to be emptied`() = runBlocking {
        weed.digFirstBed()
        repeat(rules.jars) { growAndPick(TOBY) }
        weed.plant(rules, 0, SOUTHLINCH, now = 0)
        assertFalse(weed.harvest(rules, 0, now = ripe))
        weed.emptyJar(0)
        assertTrue(weed.harvest(rules, 0, now = ripe))
        assertEquals(SOUTHLINCH, jars().first { it.id == 0 }.leafId)
    }

    @Test
    fun `planting doesn't dig up what's growing`() = runBlocking {
        weed.digFirstBed()
        weed.plant(rules, 0, TOBY, now = 0)
        assertFalse(weed.plant(rules, 0, SOUTHLINCH, now = 5))
        assertEquals(TOBY, beds().single().leafId)
    }

    @Test
    fun `smoking takes what's asked or nothing, and the last pipeful empties the jar`() = runBlocking {
        weed.digFirstBed()
        growAndPick(SOUTHLINCH)
        assertFalse(weed.smoke(0, rules.harvest + 1))
        assertTrue(weed.smoke(0, rules.harvest - 1))
        assertEquals(1, jars().single().pipefuls)
        assertTrue(weed.smoke(0, 1))
        assertTrue(jars().isEmpty())
        assertFalse(weed.smoke(0, 1))
    }

    @Test
    fun `the longer it's in the jar, the stronger it is, up to a point`() {
        rules.ages.zipWithNext().forEach { (younger, older) ->
            assertTrue(older.hours > younger.hours && older.extraXp > younger.extraXp)
            assertEquals(younger, rules.ageOf(0, older.hours * HOUR_MS - 1))
            assertEquals(older, rules.nextAge(0, older.hours * HOUR_MS - 1))
            assertEquals(older, rules.ageOf(0, older.hours * HOUR_MS))
        }
        assertEquals(rules.ages.last(), rules.ageOf(0, Long.MAX_VALUE))
        assertNull(rules.nextAge(0, Long.MAX_VALUE))
    }

    @Test
    fun `a clock set back doesn't break a jar`() {
        assertEquals(rules.ages.first(), rules.ageOf(filledAt = 1_000_000, now = 0))
    }

    @Test
    fun `the cook has a leaf of their own, and the company one for every comfort`() {
        val jars = listOf(LeafJar(0, TOBY, 3, 0), LeafJar(1, SOUTHLINCH, 8, 0))
        assertEquals(listOf(0), rules.pipesForTheCook(jars, now = 0).map { it.jarId })
        val (cook, company) = rules.leaves.partition { it.smokedBy == Smoker.COOK }
        assertEquals(listOf(TOBY), cook.map { it.id })
        assertEquals(Comfort.entries.toSet(), company.map { it.comfort }.toSet())
        assertTrue(company.all { it.text.isNotEmpty() } && company.size == Comfort.entries.size)
    }

    @Test
    fun `a pipe each takes a pipeful each, from the oldest jar first, or nothing at all`() = runBlocking {
        weed.digFirstBed()
        growAndPick(SOUTHLINCH, now = 0)
        growAndPick(SOUTHLINCH, now = ripe)
        val leaf = rules.leaf(SOUTHLINCH)!!
        assertFalse(weed.smokeEach(List(rules.harvest * 2 + 1) { leaf }))
        assertFalse(weed.smokeEach(listOf(rules.leaf(TOBY)!!)))
        assertEquals(rules.harvest * 2, pipefulsOf(SOUTHLINCH, jars()))
        assertTrue(weed.smokeEach(List(rules.harvest + 1) { leaf }))
        assertEquals(listOf(1 to rules.harvest - 1), jars().map { it.id to it.pipefuls })
        assertTrue(weed.smokeEach(emptyList()))
    }

    @Test
    fun `the second bed costs gold, and there's no third`() = runBlocking {
        weed.digFirstBed()
        assertFalse(weed.buyBed(rules))
        dao.state = dao.state!!.copy(money = 10_000)
        assertTrue(weed.buyBed(rules))
        assertFalse(weed.buyBed(rules))
        assertEquals(10_000 - rules.bedPrices.sum(), dao.state!!.money)
        assertEquals(2, beds().size)
    }
}
