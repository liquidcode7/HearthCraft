package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.canBeCarriedBy
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import com.liquidcode7.hearthcraft.data.model.relicsLeft
import com.liquidcode7.hearthcraft.data.model.rollRelics
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.data.model.relicCarriedBy
import com.liquidcode7.hearthcraft.data.model.relicsOf
import com.liquidcode7.hearthcraft.data.model.relics
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.LONGEST_RELIC_NAME
import com.liquidcode7.hearthcraft.data.model.called
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.inWords
import com.liquidcode7.hearthcraft.data.model.naming
import com.liquidcode7.hearthcraft.data.model.saved
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RelicsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name")!!.bufferedReader().readText()
    private val everyRelic: List<Relic> = json.decodeFromString(read("relics.json"))
    private val all = everyRelic.filter { it.foundIn == WIGHT }
    private val elven = everyRelic.filter { it.foundIn == OLD_TROLL }
    private val fights: List<Encounter> = json.decodeFromString(read("encounters.json"))

    private val dao = FakePlayerStateDao().apply { state = PlayerState() }
    private val player = PlayerRepository(dao)
    private val won get() = dao.state!!.relics

    private val people: List<BandMember> = json.decodeFromString(read("band_members.json"))
    private fun company(build: String) = chosenMembers(people, "greycloaks", build)
    private fun usersOf(relic: String, build: String) =
        company(build).filter { person -> all.single { it.id == relic }.canBeCarriedBy(person.role, person.fighterBuild) }.map { it.id }.toSet()
    private fun left(vararg won: String, build: String = "ranged") = relicsLeft(all, WIGHT, won.toSet(), company(build)).map { it.id }.toSet()

    @Test
    fun `the relics come from the Barrow-wight, and they bite him`() {
        val wight = fights.single { it.id == WIGHT }
        assertEquals(5, all.size)
        all.forEach { assertEquals(WIGHT, it.foundIn); assertEquals(wight.enemyCategory, it.bane) }
    }

    @Test
    fun `everyone has a relic they can use, and nobody can use someone else's`() {
        assertEquals(setOf("aldric"), usersOf("barrow_blade", "ranged"))
        assertEquals(setOf("borin_ironmantle"), usersOf("barrow_blade_warden", "ranged"))
        assertEquals(setOf("melee_fighter"), usersOf("barrow_blade_fighter", "melee"))
        assertEquals(setOf("mira"), usersOf("barrow_bow", "ranged"))
        assertEquals(setOf("cael"), usersOf("barrow_runes", "ranged"))
    }

    @Test
    fun `any they're missing could turn up, and never one they have`() {
        assertEquals(setOf("barrow_blade", "barrow_blade_warden", "barrow_bow", "barrow_runes"), left())
        assertEquals(setOf("barrow_blade", "barrow_runes"), left("barrow_bow", "barrow_blade_warden"))
        assertEquals(emptySet<String>(), left("barrow_blade", "barrow_blade_warden", "barrow_bow", "barrow_runes"))
        assertTrue(relicsLeft(all, "greycloaks_wolves", emptySet(), company("ranged")).isEmpty())
    }

    @Test
    fun `a company with no archer is never given the bow`() {
        assertEquals(setOf("barrow_blade", "barrow_blade_warden", "barrow_blade_fighter", "barrow_runes"), left(build = "melee"))
    }

    @Test
    fun `each one left has a 1 in 3 chance, and a win brings home two at most`() {
        val random = Random(1)
        val four = relicsLeft(all, WIGHT, emptySet(), company("ranged"))
        val alone = (1..9_000).count { rollRelics(four.take(1), random).isNotEmpty() }
        assertEquals(3_000f, alone.toFloat(), 150f)
        val wins = (1..9_000).map { rollRelics(four, random) }
        assertEquals(setOf(0, 1, 2), wins.map { it.size }.toSet())
        assertTrue(wins.all { it.distinct() == it })
        val each = four.map { relic -> wins.count { relic in it } }
        assertTrue("nobody's is favored $each", each.max() - each.min() < 250)
        assertTrue(rollRelics(emptyList()).isEmpty())
    }

    @Test
    fun `finding all four takes some wins, but not too many`() {
        val random = Random(2)
        val wins = List(3_000) {
            generateSequence(setOf<String>()) { won -> if (won.size == 4) null else won + rollRelics(relicsLeft(all, WIGHT, won, company("ranged")), random).map { it.id } }.count() - 1
        }
        println("Wins to find every relic: ${wins.average()} on average, 9 in 10 done by ${wins.sorted()[2_700]}. A given one: 3 or so")
        assertTrue("${wins.average()}", wins.average() in 4.0..8.0)
    }

    @Test
    fun `with everything won, all four of them carry one`() = runBlocking {
        for (build in listOf("ranged", "melee"))
            assertEquals(build, 4, company(build).mapNotNull { relicCarriedBy(it, all, all.map { relic -> relic.id }.toSet()) }.distinct().size)
        player.addRelic("barrow_blade")
        player.addRelic("barrow_blade")
        assertEquals("being paid twice changes nothing", setOf("barrow_blade"), won)
        assertEquals(listOf("aldric"), company("ranged").filter { relicCarriedBy(it, all, won) != null }.map { it.id })
    }

    @Test
    fun `a relic keeps the name it's given, and gets its old one back when that's cleared`() {
        val bow = all.single { it.id == "barrow_bow" }
        val named = Household().naming(bow.id, "  Star \n of  the North ")
        assertEquals("Star of the North", bow.called(named.relicNames).name)
        assertEquals("Star of the North", bow.inWords(named.relicNames))
        assertEquals("the save remembers it", named, PlayerState(household = named.saved()).home)
        val cleared = named.naming(bow.id, "   ")
        assertEquals("Barrow bow", bow.called(cleared.relicNames).name)
        assertEquals("the Barrow bow", bow.inWords(cleared.relicNames))
        assertEquals(LONGEST_RELIC_NAME, Household().naming(bow.id, "x".repeat(200)).relicNames.getValue(bow.id).length)
        assertEquals("only that one", "Barrow runes", all.single { it.id == "barrow_runes" }.called(named.relicNames).name)
    }

    @Test
    fun `every relic has something to say when it's found, and until then`() {
        assertTrue(all.all { it.found.isNotEmpty() && it.lookFor.isNotEmpty() })
    }

    @Test
    fun `a relic left at home isn't carried, and only theirs is left`() {
        val everything = all.map { it.id }.toSet()
        assertEquals(listOf("borin_ironmantle", "cael", "mira"), company("ranged").filter { relicCarriedBy(it, all, everything, plainWeapons = setOf("aldric")) != null }.map { it.id }.sorted())
    }

    @Test
    fun `an older save keeps its relics, whoever carried them and even if nobody did`() {
        assertEquals(setOf("barrow_blade", "barrow_bow"), PlayerState(relicBearers = "barrow_blade:,barrow_bow:mira").relics)
    }

    private companion object { const val WIGHT = "greycloaks_barrow_chamber"; const val OLD_TROLL = "greycloaks_old_troll" }

    @Test
    fun `the old troll's hoard has one for each of them, and they're for goblins`() {
        assertEquals(5, elven.size)
        assertEquals(everyRelic.size, all.size + elven.size)
        elven.forEach { assertEquals("orc", it.bane); assertEquals(3, it.oneIn); assertEquals("goblins", it.foe) }
        assertEquals(fights.single { it.id == "greycloaks_goblin_bands" }.enemyCategory, elven.first().bane)
        for (build in listOf("ranged", "melee")) assertEquals(4, company(build).count { person -> elven.any { it.canBeCarriedBy(person.role, person.fighterBuild) } })
    }

    @Test
    fun `someone with two relics carries the one they were given last, until the player picks`() = runBlocking {
        val everything = everyRelic.map { it.id }.toSet()
        val aldric = company("ranged").first { it.id == "aldric" }
        val elvenBlade = elven.first { it.canBeCarriedBy(aldric.role, aldric.fighterBuild) }
        dao.state = PlayerState(relicBearers = everything.joinToString(","))
        val store = com.liquidcode7.hearthcraft.data.repository.InMemoryStore()
        val work = com.liquidcode7.hearthcraft.data.repository.HouseRepository(store.inventory, player, store.combat, store.transactions)
        fun carried() = dao.state!!.home.let { relicCarriedBy(aldric, everyRelic, won, it.plainWeapons, it.carrying)?.id }
        assertEquals("an old save carries on as it was", "barrow_blade", carried())
        work.unveil(elvenBlade.id, "Glimmer", aldric.id)
        assertEquals(elvenBlade.id, carried())
        work.pickWeapon(aldric.id, "barrow_blade")
        assertEquals("barrow_blade", carried())
        work.pickWeapon(aldric.id, null)
        assertEquals(null, carried())
        work.pickWeapon(aldric.id, elvenBlade.id)
        assertEquals(elvenBlade.id, carried())
        assertEquals(listOf("barrow_blade", elvenBlade.id), relicsOf(aldric, everyRelic, won).map { it.id })
    }
}
