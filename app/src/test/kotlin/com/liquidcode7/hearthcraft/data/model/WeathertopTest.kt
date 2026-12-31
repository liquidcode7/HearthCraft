package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.Outcome
import com.liquidcode7.hearthcraft.engine.atTheFire
import com.liquidcode7.hearthcraft.engine.memberInput
import com.liquidcode7.hearthcraft.engine.partyOrder
import com.liquidcode7.hearthcraft.engine.plate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.stream.IntStream

private const val TRIES = 1_000
private const val LEVEL = 18
private const val PLENTY = 4

/** Both fights at Weathertop with the campfire between them, on the game's own data and the same steps the app takes. */
class WeathertopTest {
    private val json = Json { ignoreUnknownKeys = true }
    private inline fun <reified T> read(name: String): T =
        json.decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText())

    private val fights = read<List<Encounter>>("encounters")
    private val hill = fights.first { it.id == "greycloaks_weathertop" }
    private val chase = fights.first { it.id == hill.deeper }
    private val recipes = read<List<Recipe>>("recipes")
    private val addIns = read<List<AddIn>>("addins")
    private val rules = read<PipeWeed>("pipeweed")
    private val draughts = read<List<Draught>>("draughts")
    private val trees = read<SkillTrees>("skills")
    private val curves = read<List<GrowthCurve>>("growth_curves")
    private val start = read<List<TestStart>>("test_starts").first { it.id == "weathertop" }
    private val company = partyOrder(chosenMembers(read<List<BandMember>>("band_members"), "greycloaks", "ranged"))
    private val idOf = company.associate { it.role.lowercase() to it.id }

    private val relics = read<List<Relic>>("relics")
    private val red = setOf("harder_hits", "lucky", "lucky_twice", "finish_it", "opening", "slowed", "worn_down", "take_heart")

    /** What they take to each fight. At the fire, Mira takes red and everyone but Borin and Mira eats for Will. */
    private data class Plan(
        val skills: Map<String, Set<String>>, val meals: Map<String, String>, val drink: String, val atTheFire: Map<String, Set<String>>,
        val fireMeals: Map<String, String> = mapOf("warden" to "grouse_and_burdock", "fighter" to "hare_and_bilberries", "keeper" to "hazelnut_dumplings", "captain" to "hazelnut_dumplings"),
        val relicsFor: Set<String> = setOf("warden", "fighter", "keeper", "captain")
    )
    private val best = Plan(start.skills, start.meals, start.drink, mapOf("fighter" to red))

    private fun plates(meals: Map<String, String>, grade: Grade) = meals.entries.associate { (role, dish) -> idOf.getValue(role) to Eaten(dish, grade.ordinal) }

    /** How many of the two fights they won. */
    private fun won(plan: Plan, grade: Grade, seed: Long): Int {
        var home = Household(brewed = mapOf(plan.drink to PLENTY)).equippedFor(start.copy(skills = plan.skills, drink = plan.drink), idOf)
        for ((number, fight) in listOf(hill, chase).withIndex()) {
            if (number == 1) home = home.copy(skills = home.skills + plan.atTheFire.mapKeys { idOf.getValue(it.key) })
            val prepared = home.prepare(company.map { it.id }, plates(if (number == 0) plan.meals else plan.fireMeals, grade), emptyList(), rules, addIns, draughts, hasFireNext = number == 0)
            val party = company.filter { it.id in prepared.going }.map { member ->
                val plate = prepared.meals[member.id]?.let { eaten -> recipes.first { it.id == eaten.dishId }.plate(grade) }
                prepared.ready(memberInput(member, curves, LEVEL, plate, enemyCategory = fight.enemyCategory, relic = relicCarriedBy(member, relics, if (member.role.lowercase() in plan.relicsFor) relics.map { it.id }.toSet() else emptySet())), addIns, trees, draughts)
            }
            home = home.setOut(fight, prepared)
            val result = EncounterEngine.resolve(fight.stages.first(), party, seed * 31 + number, recordTicks = false)
            if (result.outcome != Outcome.VICTORY) return number
            home = home.cameThrough(fight, isWon = true, atTheFire(prepared.conditions, result), wereCold = false)
        }
        return 2
    }

    private fun winsBoth(plan: Plan, grade: Grade): Float =
        IntStream.rangeClosed(1, TRIES).parallel().filter { won(plan, grade, it.toLong()) == 2 }.count() * 100f / TRIES

    @Test
    fun `perfect preparation nearly always wins, and better food helps`() {
        val rates = listOf(Grade.FINE, Grade.SUPERB, Grade.PRISTINE).map { winsBoth(best, it) }
        println("Weathertop, both fights, Fine Superb Pristine: $rates")
        assertTrue("$rates", rates[0] in 45f..70f && rates[1] in 72f..90f && rates[2] in 88f..99f)
    }

    @Test
    fun `without the draught it's hopeless`() {
        val without = winsBoth(best.copy(drink = "warming_draught"), Grade.PRISTINE)
        assertTrue("$without", without < 2f)
    }

    @Test
    fun `careless skills nearly always lose`() {
        // All damage, which is the easy mistake when the enemy can't be beaten.
        val allRed = trees.trees.associate { tree -> tree.role to (tree.colors[0].let { listOf(it.first) + it.left + listOfNotNull(it.last) } + tree.colors[1].let { listOf(it.first) + it.left + listOfNotNull(it.last) }).map { it.id }.toSet() }
        val rate = winsBoth(best.copy(skills = allRed, atTheFire = emptyMap()), Grade.SUPERB)
        println("Weathertop, red and green for everyone, Superb: $rate")
        // Was 5. Dread that moves starts the fight calmer, so a careless company gets a little further
        // and wins about 6 in 100. Wes agreed the new limit (31 December 2026).
        assertTrue("$rate", rate < 8f)
    }

    @Test
    fun `the second fight needs the campfire, and can't be won with plain weapons`() {
        val best = winsBoth(best, Grade.SUPERB)
        val asTheyWere = winsBoth(this.best.copy(atTheFire = emptyMap()), Grade.SUPERB)
        val noRelics = winsBoth(this.best.copy(relicsFor = emptySet()), Grade.SUPERB)
        // Plain weapons barely touch the Riders (Wes, 29 December 2026).
        val justMira = winsBoth(this.best.copy(relicsFor = setOf("fighter")), Grade.SUPERB)
        val allButMira = winsBoth(this.best.copy(relicsFor = this.best.relicsFor - "fighter"), Grade.SUPERB)
        println("Weathertop, Superb: $best, same skills $asTheyWere, no relics $noRelics, only Mira's $justMira, all but Mira's $allButMira")
        assertTrue(asTheyWere < best - 8f && noRelics < 2f && justMira < best - 8f)
        assertTrue("hers does the most, because she does most of the damage: $allButMira", allButMira < 15f)
    }

    @Test
    fun `the second fight comes after a campfire, and only the first is reached from the map`() {
        assertTrue(chase.deeper.isEmpty() && chase.approach.isEmpty() && hill.approach.isNotEmpty())
        val out = Household().let { it.setOut(hill, it.prepare(company.map { m -> m.id }, emptyMap(), emptyList(), rules, addIns, draughts, hasFireNext = true)) }
        assertEquals(chase.id, out.cameThrough(hill, isWon = true, company.associate { it.id to Condition() }, wereCold = false).trip!!.next)
    }

    @Test
    fun `the start's setup is one a player could have picked`() {
        for ((role, chosen) in start.skills) {
            val tree = trees.of(role)!!
            assertEquals(role, trees.pointsAt(LEVEL), chosen.size)
            assertEquals(role, chosen, tree.skills.filter { it.id in chosen }.fold(emptySet<String>()) { now, skill -> tree.tapped(skill.id, now, chosen.size) })
        }
        assertTrue(draughts.any { it.id == start.drink } && recipes.map { it.id }.containsAll(start.meals.values))
    }

    @Test
    fun `watching it fits in one saved row, with everything that's on them`() {
        val party = company.map { member ->
            memberInput(member, curves, LEVEL, null, relic = relicCarriedBy(member, relics, relics.map { it.id }.toSet()), enemyCategory = hill.enemyCategory)
                .copy(skills = trees.of(member.role)!!.effectsOf(start.skills.getValue(member.role.lowercase())), hope = 0.67f)
        }
        // Android can't read a database row bigger than about 2 MB.
        for (fight in listOf(hill, chase)) {
            val stage = fight.stages.first().let { it.copy(guest = it.guest?.copy(health = 1_000_000f)) }
            val ticks = EncounterEngine.resolve(stage, party, 1L).snapshots
            val bytes = Json.encodeToString(ticks).length / ticks.size * stage.durationSec
            println("Weathertop, one saved fight: $bytes bytes")
            assertTrue("$bytes", bytes < 1_500_000)
        }
    }

    private val captain = trees.of("captain")!!

    @Test
    fun `the second choice takes the first one's place, for the same point`() {
        val chosen = setOf("lifted", "avenged", "inspiring")
        assertEquals(setOf("lifted", "called_back", "inspiring"), captain.tapped("called_back", chosen, points = 3))
        assertEquals("and back", chosen, captain.tapped("avenged", setOf("lifted", "called_back", "inspiring"), points = 3))
    }

    @Test
    fun `it works like the first in every other way`() {
        assertEquals("fills the way to it", setOf("lifted", "called_back"), captain.tapped("called_back", emptySet(), points = 8))
        assertEquals("what comes after it stands on it", setOf("lifted"), captain.tapped("called_back", setOf("lifted", "called_back", "inspiring"), points = 8))
        assertEquals("and keeps it", setOf("lifted", "called_back", "inspiring"), captain.tapped("inspiring", setOf("lifted", "called_back"), points = 8))
        assertEquals("the other side lets go of it", setOf("lifted", "hesitant"), captain.tapped("hesitant", setOf("lifted", "called_back"), points = 8))
        assertEquals("not enough points", setOf("lifted"), captain.tapped("called_back", setOf("lifted"), points = 1))
    }
}
