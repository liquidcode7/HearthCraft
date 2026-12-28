package com.liquidcode7.hearthcraft.barrows

import com.liquidcode7.hearthcraft.data.db.EncounterTicks
import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.GrowthCurve
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.EncounterResult
import com.liquidcode7.hearthcraft.engine.Leaf
import com.liquidcode7.hearthcraft.engine.Outcome
import com.liquidcode7.hearthcraft.engine.Plate
import com.liquidcode7.hearthcraft.engine.memberInput
import com.liquidcode7.hearthcraft.engine.partyOrder
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.stream.IntStream

private const val TRIES = 1_000
private const val LEAF_TRIES = 4_000      // enough to see a difference of about 2 in 100

/** A whole trip through the barrows. */
class TripTest {
    private val json = Json { ignoreUnknownKeys = true }
    private inline fun <reified T> read(path: String): T = json.decodeFromString(File("src/$path").readText())

    private val dishes = dishesFrom(read<List<Recipe>>("main/assets/data/recipes.json"))
    private val barrows = read<List<Encounter>>("barrows/assets/data/barrows.json")
    private val curves = read<List<GrowthCurve>>("main/assets/data/growth_curves.json")
    private fun company(build: String) = partyOrder(chosenMembers(read<List<BandMember>>("main/assets/data/band_members.json"), "greycloaks", build))
    private fun dish(stat: String) = dishes.first { it.boosts == listOf(stat) }

    private val home = Trip(mapOf("borin" to Condition(), "mira" to Condition()))
    private fun won(wounds: Int, health: Float) =
        EncounterResult(Outcome.VICTORY, mapOf("borin" to wounds, "mira" to 0), 0, 0, 0f, 100, healthLeft = mapOf("borin" to health, "mira" to 1f))

    @Test
    fun `draughts are settled before they leave, and a new meal replaces the old one`() {
        val left = home.feed("borin", dish("vit")).warm("borin", true).after(won(0, 1f))
        assertEquals(dish("vit"), left.meals["borin"])
        assertEquals(setOf("borin"), left.warmed)
        assertEquals(mapOf("borin" to dish("mig")), left.feed("borin", dish("mig")).meals)
        assertEquals(left, left.warm("borin", false))
    }

    @Test
    fun `leaves and stances stay until they're changed`() {
        val next = home.smoke("mira", Leaf.HOPE).fight("mira", Stance.OPENINGS).after(won(0, 1f))
        assertEquals(mapOf("mira" to Leaf.HOPE), next.leaves)
        assertEquals(Stance.OPENINGS, next.stanceOf("mira"))
        assertEquals(emptyMap<String, Leaf>(), next.smoke("mira", null).leaves)
    }

    @Test
    fun `a good rest helps at the next campfire`() {
        assertEquals(0.55f, home.smoke("borin", Leaf.GOOD_REST).after(won(0, 0f)).conditions.getValue("borin").health, 0.001f)
    }

    @Test
    fun `wounds go with them to the next barrow, and five keep them out of it`() {
        val hurt = home.after(won(wounds = 2, health = 0f))
        assertEquals(1, hurt.barrow)
        assertEquals(Condition(0.5f, wounds = 2), hurt.conditions["borin"])
        assertEquals(listOf("mira"), home.after(won(wounds = 5, health = 0f)).going)
    }

    @Test
    fun `the report only counts lost damage when there's something to kill`() {
        val fought = Fought(
            won(0, 1f).copy(damageLostToCold = 5_000f, healingLostToCold = 700f, damageLostToSteel = 3_000f),
            EncounterTicks("", "", 0, 0f, ""), startedAtMs = 0, lengthMs = 0
        )
        fun report(number: Int) = reportLines(barrows[number], fought, caelId = "cael") { it }
        assertEquals(listOf("The cold cost them 700 healing."), report(1))
        assertEquals(listOf("The cold cost them 5,000 damage and 700 healing.", "Steel does little to the dead. It cost them 3,000 damage."), report(2))
    }

    /** One whole trip. Everyone is picked by role. */
    private data class Plan(val meals: Map<String, String>, val stances: List<Map<String, Stance>>, val leaf: Leaf? = null, val isWarm: Boolean = true, val swaps: List<Map<String, String>> = emptyList())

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
        var trip = Trip(company.associate { it.id to Condition() })
        for ((role, stat) in plan.meals) trip = trip.feed(idOf(role), dish(stat))
        // The same leaf for everyone it suits, all the way.
        if (plan.leaf != null) for (member in company) if (plan.leaf.suits(member.role.lowercase())) trip = trip.smoke(member.id, plan.leaf)
        if (plan.isWarm) for (member in company) trip = trip.warm(member.id, true)
        for ((number, barrow) in barrows.withIndex()) {
            if (number > 0) plan.swaps.getOrNull(number - 1)?.forEach { (role, stat) -> trip = trip.feed(idOf(role), dish(stat)) }
            trip = trip.copy(stances = plan.stances[number].mapKeys { idOf(it.key) })
            val party = company.filter { it.id in trip.going }.map { member ->
                val plate = trip.meals[member.id]?.let { Plate(it.boosts, it.points, grade) }
                trip.ready(memberInput(member, curves, 8, plate, enemyCategory = barrow.enemyCategory))
            }
            val result = EncounterEngine.resolve(barrow.stages.first(), party, seed * 31 + number, recordTicks = false, rules = trip.rules)
            if (result.outcome != Outcome.VICTORY) return false
            trip = trip.after(result)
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
        val won = Leaf.entries.associateWith { cleared(best.copy(leaf = it), tries = LEAF_TRIES) }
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
