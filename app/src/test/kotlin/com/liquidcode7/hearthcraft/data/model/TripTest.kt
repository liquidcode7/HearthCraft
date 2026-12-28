package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.engine.Comfort
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.Outcome
import com.liquidcode7.hearthcraft.engine.Stance
import com.liquidcode7.hearthcraft.engine.atTheFire
import com.liquidcode7.hearthcraft.engine.memberInput
import com.liquidcode7.hearthcraft.engine.partyOrder
import com.liquidcode7.hearthcraft.engine.plate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.stream.IntStream

private const val FIRST = "greycloaks_barrow_mouth"
private const val TRIES = 1_000
private const val LEAF_TRIES = 4_000      // enough to see a difference of about 2 in 100
private const val PLENTY = 100
private val FINE = Grade.FINE.ordinal

/** Several fights with campfires between them, on the game's own data and the same steps the app takes. */
class TripTest {
    private val json = Json { ignoreUnknownKeys = true }
    private inline fun <reified T> read(name: String): T =
        json.decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText())

    private val fights = read<List<Encounter>>("encounters")
    private val barrow = generateSequence(fights.first { it.id == FIRST }) { now -> fights.find { it.id == now.deeper } }.toList()
    private val recipes = read<List<Recipe>>("recipes")
    private val addIns = read<List<AddIn>>("addins")
    private val rules = read<PipeWeed>("pipeweed")
    private val curves = read<List<GrowthCurve>>("growth_curves")
    private val people = read<List<BandMember>>("band_members")
    private fun company(build: String) = partyOrder(chosenMembers(people, "greycloaks", build))

    private val stew = Eaten("spiced_mutton_roast", FINE)
    private val trout = Eaten("buttered_trout", FINE)
    private val everyone = listOf("mira", "cael")
    private fun jarOf(leafId: String, pipefuls: Int) = listOf(LeafJar(0, leafId, pipefuls, 0))
    private fun Household.ready(plates: Map<String, Eaten> = emptyMap(), jars: List<LeafJar> = emptyList(), fit: List<String> = everyone) = prepare(fit, plates, jars, rules, this@TripTest.addIns)
    private fun Household.gone(plates: Map<String, Eaten> = emptyMap()) = setOut(barrow[0], ready(plates))
    private val asTheyWere = everyone.associateWith { Condition() }

    @Test
    fun `the barrow is three fights, and only the first is reached from the map`() {
        assertEquals(3, barrow.size)
        assertTrue(barrow.drop(1).all { it.approach.isEmpty() } && barrow[0].approach.isNotEmpty())
        assertTrue(barrow.none { it.parked } && barrow.map { it.recLevel }.distinct().size == 1)
    }

    @Test
    fun `an ordinary fight isn't a trip`() {
        val wolves = fights.first { it.id == "greycloaks_wolves" }
        val home = Household()
        assertNull(home.setOut(wolves, home.ready()).trip)
    }

    @Test
    fun `a win goes on to the next campfire, and the last win or a loss ends the trip`() {
        val out = Household().gone(mapOf("mira" to stew))
        val hurt = asTheyWere + ("mira" to Condition(0.5f, wounds = 2))
        val atTheFire = out.cameThrough(barrow[0], isWon = true, hurt, wereCold = false)
        assertEquals(barrow[1].id, atTheFire.trip!!.next)
        assertEquals(hurt, atTheFire.trip!!.conditions)
        assertNull(atTheFire.cameThrough(barrow[1], isWon = false, hurt, wereCold = false).trip)
        assertNull(atTheFire.cameThrough(barrow[2], isWon = true, hurt, wereCold = false).trip)
    }

    @Test
    fun `only losing to the cold teaches them about it`() {
        val out = Household().gone()
        assertTrue(BEATEN_BY_COLD in out.cameThrough(barrow[1], isWon = false, asTheyWere, wereCold = true).done)
        assertTrue(BEATEN_BY_COLD !in out.cameThrough(barrow[1], isWon = false, asTheyWere, wereCold = false).done)
        assertTrue(BEATEN_BY_COLD !in out.cameThrough(barrow[1], isWon = true, asTheyWere, wereCold = true).done)
    }

    @Test
    fun `a meal lasts until they eat another, and only the new one is used up`() {
        val out = Household().gone(mapOf("mira" to stew, "cael" to stew))
        val next = out.ready(mapOf("mira" to trout))
        assertEquals(mapOf("mira" to trout, "cael" to stew), next.meals)
        assertEquals(setOf("mira"), next.newMeals)
    }

    @Test
    fun `an extra goes in a new meal, and is still in it at the next fire`() {
        val home = Household(built = setOf(SPICE_SHELF), addIns = mapOf("rosehips" to 1), packed = mapOf("mira" to "rosehips"))
        val out = home.gone(mapOf("mira" to stew))
        assertTrue(out.addIns.isEmpty())
        assertEquals("rosehips", out.ready().meals.getValue("mira").addInId)
        assertTrue(home.ready().newAddIns.isEmpty())
    }

    @Test
    fun `draughts are drunk before they leave, last until they're home, and never outnumber what there is`() {
        val home = Household(draughts = 1, drinking = everyone.toSet())
        assertEquals(setOf("mira"), home.ready().drinking)
        val out = home.gone()
        assertEquals(0, out.draughts)
        assertEquals(setOf("mira"), out.ready().warmed)
        assertTrue(out.copy(draughts = 5, drinking = setOf("cael")).ready().drinking.isEmpty())
    }

    @Test
    fun `nobody smokes a leaf that has run out, and the choice is kept for when there's more`() {
        val home = Household(pipes = everyone.associateWith { "southlinch" })
        assertEquals(setOf("mira"), home.ready(jars = jarOf("southlinch", 1)).pipes.keys)
        assertEquals(everyone.toSet(), home.ready(jars = jarOf("southlinch", 2)).pipes.keys)
        assertTrue(home.ready().pipes.isEmpty())
    }

    @Test
    fun `whoever is out stays at the fire, and so does anyone who wasn't there from the start`() {
        val out = Household().gone().cameThrough(barrow[0], isWon = true, asTheyWere + ("mira" to Condition(0.5f, wounds = 5)), wereCold = false)
        assertEquals(setOf("cael"), out.ready(fit = everyone + "melee_fighter").going)
        assertEquals(setOf("mira", "cael"), out.setOut(barrow[1], out.ready()).trip!!.conditions.keys)
    }

    @Test
    fun `there's a stance for everyone, and only the Fighter makes openings`() {
        val stances = read<List<StanceInfo>>("stances")
        for (person in people.filter { it.bandId == "greycloaks" }) {
            val theirs = stances.of(person.role).map { it.stance }
            assertEquals(if (person.role.lowercase() == "fighter") Stance.entries else listOf(Stance.USUAL, Stance.OTHER), theirs)
        }
    }

    /** One whole trip. Everyone is picked by role. */
    private data class Plan(val meals: Map<String, String>, val stances: List<Map<String, Stance>>, val comfort: Comfort? = null, val isWarm: Boolean = true, val swaps: List<Map<String, String>> = emptyList())

    private val best = Plan(
        meals = mapOf("warden" to "mig", "fighter" to "agi", "keeper" to "wil", "captain" to "wil"),
        stances = listOf(
            mapOf("fighter" to Stance.OPENINGS, "warden" to Stance.OTHER, "captain" to Stance.OTHER),
            mapOf("captain" to Stance.OTHER),
            mapOf("fighter" to Stance.OPENINGS, "keeper" to Stance.OTHER)
        )
    )

    private fun isCleared(plan: Plan, grade: Grade, build: String, seed: Long): Boolean {
        val company = company(build)
        fun idOf(role: String) = company.first { it.role.lowercase() == role }.id
        fun plates(meals: Map<String, String>) = meals.entries.associate { (role, stat) -> idOf(role) to Eaten(recipes.first { it.points.isNotEmpty() && it.boosts == listOf(stat) }.id, grade.ordinal) }
        val leaf = rules.leaves.find { it.comfort != null && it.comfort == plan.comfort }
        var home = Household(
            pipes = if (leaf == null) emptyMap() else company.filter { leaf.comfort!!.suits(it.role.lowercase()) }.associate { it.id to leaf.id },
            draughts = PLENTY, drinking = if (plan.isWarm) company.map { it.id }.toSet() else emptySet()
        )
        for ((number, fight) in barrow.withIndex()) {
            home = home.copy(stances = plan.stances[number].mapKeys { idOf(it.key) })
            val meals = if (number == 0) plan.meals else plan.swaps.getOrNull(number - 1).orEmpty()
            val prepared = home.prepare(company.map { it.id }, plates(meals), leaf?.let { jarOf(it.id, PLENTY) }.orEmpty(), rules, addIns)
            val party = company.filter { it.id in prepared.going }.map { member ->
                val plate = prepared.meals[member.id]?.let { eaten -> recipes.first { it.id == eaten.dishId }.plate(grade) }
                prepared.ready(memberInput(member, curves, 8, plate, enemyCategory = fight.enemyCategory), addIns)
            }
            home = home.setOut(fight, prepared)
            val result = EncounterEngine.resolve(fight.stages.first(), party, seed * 31 + number, recordTicks = false)
            if (result.outcome != Outcome.VICTORY) return false
            home = home.cameThrough(fight, isWon = true, atTheFire(prepared.conditions, result, prepared.pipes.mapValues { it.value.comfort!! }), wereCold = false)
        }
        return true
    }

    private fun cleared(plan: Plan, build: String = "ranged", tries: Int = TRIES) =
        listOf(Grade.FINE, Grade.SUPERB, Grade.PRISTINE).map { grade -> IntStream.rangeClosed(1, tries).parallel().filter { isCleared(plan, grade, build, it.toLong()) }.count().toInt() * 100f / tries }

    @Test
    fun `good food and warmth decide it, and level 8 with Pristine is close to certain`() {
        val ownDamage = best.copy(stances = best.stances.map { stances -> stances.filterValues { it != Stance.OPENINGS } })
        val plans = mapOf("best" to cleared(best), "own damage" to cleared(ownDamage), "cold" to cleared(best.copy(isWarm = false)), "melee" to cleared(best.copy(meals = best.meals + ("fighter" to "mig")), "melee"))
        println("Cleared, Fine Superb Pristine: $plans")
        val (fine, superb, pristine) = plans.getValue("best")
        assertTrue("$plans", pristine >= 93 && superb >= fine + 15 && pristine > superb)
        assertTrue("$plans", plans.getValue("cold").all { it <= 5 })
        assertTrue("$plans", plans.getValue("own damage")[1] <= superb - 10)
    }

    @Test
    fun `a leaf is a small comfort, and never needed`() {
        val none = cleared(best, tries = LEAF_TRIES)
        val won = Comfort.entries.associateWith { cleared(best.copy(comfort = it), tries = LEAF_TRIES) }
        println("Leaves, Fine Superb Pristine: none $none, $won")
        for ((leaf, wins) in won) assertTrue("$leaf $wins against $none", wins[1] - none[1] in -1.5f..7f)
    }

    @Test
    fun `changing meals at the campfires pays off`() {
        // Mutton to last through the fog, then back to hitting hard for the wight. The best of every combination.
        val mutton = mapOf("warden" to "vit", "fighter" to "vit", "keeper" to "vit")
        val swapping = cleared(best.copy(swaps = listOf(mutton, best.meals)))
        val same = cleared(best)
        println("Swapping meals, Fine Superb Pristine: $swapping against $same")
        assertTrue("$swapping against $same", swapping[1] >= same[1] + 5)
    }
}
