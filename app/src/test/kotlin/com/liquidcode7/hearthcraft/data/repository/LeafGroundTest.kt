package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.MINUTE_MS
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.LONE_LANDS
import com.liquidcode7.hearthcraft.data.model.PipeWeed
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.ashFrom
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.isMended
import com.liquidcode7.hearthcraft.data.model.landsFrom
import com.liquidcode7.hearthcraft.data.model.saved
import com.liquidcode7.hearthcraft.data.model.soilFrom
import com.liquidcode7.hearthcraft.data.model.withSoil
import com.liquidcode7.hearthcraft.ui.viewmodel.patchDetail
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val LEAF = "southlinch"

/** Pipe-weed is from the West. Out in the Lone-lands it only grows once a hobbit has had help with the soil. */
class LeafGroundTest {
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val lands = landsFrom(listOf(read("land"), read("lone_lands")))
    private val loneLands = lands.last()
    private val ground = loneLands.leafGround!!
    private val rules: PipeWeed = Json.decodeFromString(read("pipeweed"))
    private val walk = rules.fetching.hours * HOUR_MS
    private val everywhere = loneLands.places.map { Stop(it.id) }

    private val dao = FakePlayerStateDao().apply { state = PlayerState(money = 1_000, household = Household(landId = LONE_LANDS, leaves = setOf(LEAF)).saved()) }
    private val player = PlayerRepository(dao)
    private val weed = InMemoryStore().pipeWeed(player)
    private val home get() = dao.state!!.home
    private suspend fun bedsIn(landId: String) = weed.observeBeds().first().filter { it.landId == landId }
    private suspend fun send(now: Long = 0) = weed.sendForLeaf(rules, listOf(LEAF, LEAF), loneLands, now)

    private suspend fun mend() {
        weed.askAbout(ground)
        player.changeHome { it.withSoil(ground.soilFrom(everywhere, it)) }
        repeat(3) { player.changeHome { it.withSoil(ground.ashFrom(it)) } }
        ground.soil.forEach { weed.digIn(ground, it.id, LONE_LANDS) }
        assertTrue(ground.isMended(home))
    }

    @Test
    fun `Bree's ground is good already, and everything the patch needs can be had here`() {
        assertNull(lands.first().leafGround)
        assertEquals(3, ground.soil.size)
        val places = ground.soil.map { it.placeId }.filter { it.isNotEmpty() }
        assertTrue(loneLands.places.map { it.id }.containsAll(places))
        assertTrue("they have to be found first", places.none { it in loneLands.startingPlaces })
    }

    @Test
    fun `nothing turns up until they've said yes, and nobody asks before they've found a leaf`() = runBlocking {
        assertTrue(ground.soilFrom(everywhere, home).isEmpty() && ground.ashFrom(home).isEmpty())
        player.changeHome { it.copy(leaves = emptySet()) }
        assertFalse(weed.askAbout(ground))
        player.changeHome { it.copy(leaves = setOf(LEAF)) }
        assertTrue(weed.askAbout(ground))
        assertFalse("once is enough", weed.askAbout(ground))
    }

    @Test
    fun `one stop in the right place always brings it home, and only once`() = runBlocking {
        weed.askAbout(ground)
        assertTrue(ground.soilFrom(listOf(Stop("thorn_thickets"), Stop("lone_east")), home).isEmpty())
        assertEquals(listOf("leaf_mould"), ground.soilFrom(listOf(Stop("hazel_copse"), Stop("hazel_copse")), home).map { it.id })
        player.changeHome { it.withSoil(ground.soilFrom(everywhere, it)) }
        assertEquals(mapOf("leaf_mould" to 1, "black_silt" to 1), home.soil)
        assertTrue(ground.soilFrom(everywhere, home).isEmpty())
    }

    @Test
    fun `the ash takes three batches`() = runBlocking {
        weed.askAbout(ground)
        repeat(2) { player.changeHome { it.withSoil(ground.ashFrom(it)) } }
        assertFalse(weed.digIn(ground, "wood_ash", LONE_LANDS))
        repeat(5) { player.changeHome { it.withSoil(ground.ashFrom(it)) } }
        assertEquals(3, home.soil["wood_ash"])
        assertTrue(weed.digIn(ground, "wood_ash", LONE_LANDS))
        assertFalse("it only goes in once", weed.digIn(ground, "wood_ash", LONE_LANDS))
        assertFalse(ground.isMended(home))
    }

    @Test
    fun `once the ground is mended, the next walk brings seedlings and there's a bed for good`() = runBlocking {
        weed.digFirstBed()
        mend()
        assertTrue(send())
        assertTrue("not until they're back", bedsIn(LONE_LANDS).isEmpty())
        assertTrue(weed.takeLeaf(rules, now = walk))
        val bed = bedsIn(LONE_LANDS).single()
        assertTrue("it doesn't take the place of the one in Bree", bedsIn(BREE_LAND).single().id != bed.id)
        assertTrue("any leaf they've found grows there", weed.plant(rules, bed.id, LEAF, now = 0))
        assertTrue(weed.harvest(rules, bed.id, now = rules.minutesToGrow * MINUTE_MS))
        assertEquals("a harvest leaves it where it was", listOf(bed), bedsIn(LONE_LANDS))
        assertTrue(send(now = walk))
        assertTrue(weed.takeLeaf(rules, now = walk * 2))
        assertEquals("only the one", 1, bedsIn(LONE_LANDS).size)
    }

    @Test
    fun `the patch shows what it still needs, how it's coming along, and then it's a bed`() = runBlocking {
        fun shown() = runBlocking { patchDetail(loneLands, home, weed.observeBeds().first()) }
        assertFalse(shown()!!.isAsked)
        assertNull(patchDetail(lands.first(), home, emptyList()))
        weed.askAbout(ground)
        assertEquals(listOf(ground.bare), shown()!!.looks)
        assertEquals(listOf("", "", "0 of 3"), shown()!!.soil.map { it.soFar })
        player.changeHome { it.withSoil(ground.soilFrom(listOf(Stop("red_marsh")), it)) }
        assertEquals(listOf("black_silt"), shown()!!.soil.filter { it.canDigIn }.map { it.id })
        weed.digIn(ground, "black_silt", LONE_LANDS)
        assertEquals(listOf(ground.soil[1].after), shown()!!.looks)
        assertEquals(listOf("leaf_mould", "wood_ash"), shown()!!.soil.map { it.id })
        mend()
        assertTrue(shown()!!.isMended)
        send()
        weed.takeLeaf(rules, now = walk)
        assertNull(shown())
    }

    @Test
    fun `a walk from before the ground was ready brings no seedlings`() = runBlocking {
        assertTrue(send())
        mend()
        assertTrue(weed.takeLeaf(rules, now = walk))
        assertTrue(bedsIn(LONE_LANDS).isEmpty())
    }

    @Test
    fun `the seedlings don't wait for an empty jar`() = runBlocking {
        weed.digFirstBed()
        mend()
        assertTrue(send())
        repeat(rules.jars) { weed.plant(rules, 0, LEAF, now = 0); weed.harvest(rules, 0, now = rules.minutesToGrow * MINUTE_MS) }
        assertTrue(weed.takeLeaf(rules, now = walk))
        assertEquals(1, bedsIn(LONE_LANDS).size)
        assertEquals("the jars still wait", listOf(LEAF, LEAF), home.fetching!!.leaves)
        assertFalse(weed.takeLeaf(rules, now = walk))
    }

    @Test
    fun `the walk only picks from the beds in Bree, and the second bed there still costs the same`() = runBlocking {
        weed.digFirstBed()
        mend()
        send()
        weed.takeLeaf(rules, now = walk)
        val bed = bedsIn(LONE_LANDS).single().id
        weed.plant(rules, bed, LEAF, now = 0)
        val before = dao.state!!.money
        assertTrue(send(now = walk * 2))
        assertEquals(before - rules.fetching.gold - 2 * rules.fetching.goldToBuy, dao.state!!.money)
        assertEquals(LEAF, bedsIn(LONE_LANDS).single().leafId)
        assertTrue(weed.buyBed(rules))
        assertFalse(weed.buyBed(rules))
        assertEquals(listOf(2, 1), listOf(bedsIn(BREE_LAND).size, bedsIn(LONE_LANDS).size))
    }
}
