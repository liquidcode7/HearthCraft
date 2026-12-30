package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.engine.Comfort
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.Outcome
import com.liquidcode7.hearthcraft.engine.SkillEffect
import com.liquidcode7.hearthcraft.engine.atTheFire
import com.liquidcode7.hearthcraft.engine.memberInput
import com.liquidcode7.hearthcraft.engine.partyOrder
import com.liquidcode7.hearthcraft.engine.plate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random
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
    private val addIns = read<List<AddIn>>("addins") + read<List<AddIn>>("mixes")
    private val rules = read<PipeWeed>("pipeweed")
    private val draughts = read<List<Draught>>("draughts")
    private val trees = read<SkillTrees>("skills")
    private val curves = read<List<GrowthCurve>>("growth_curves")
    private val people = read<List<BandMember>>("band_members")
    private fun company(build: String) = partyOrder(chosenMembers(people, "greycloaks", build))

    private val stew = Eaten("spiced_mutton_roast", FINE)
    private val trout = Eaten("buttered_trout", FINE)
    private val everyone = listOf("mira", "cael")
    private fun jarOf(leafId: String, pipefuls: Int) = listOf(LeafJar(0, leafId, pipefuls, 0))
    private fun Household.ready(plates: Map<String, Eaten> = emptyMap(), jars: List<LeafJar> = emptyList(), fit: List<String> = everyone) = prepare(fit, plates, jars, rules, this@TripTest.addIns, this@TripTest.draughts, hasFireNext = true)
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
    fun `a fight teaches its lesson once, win or lose, and only after the fight it follows from`() {
        val rhudaur = fights.first { it.id == "greycloaks_rhudaur_men" }
        val lesson = rhudaur.lesson!!
        val ready = Household(wins = mapOf(lesson.after to 1))
        assertNull(rhudaur.lessonFor(Household().done))
        assertEquals(lesson, rhudaur.lessonFor(ready.done))
        for (isWon in listOf(true, false)) {
            val after = ready.cameThrough(rhudaur, isWon, asTheyWere, wereCold = false)
            assertTrue(lesson.id in after.done)
            assertNull("only the first time", rhudaur.lessonFor(after.done))
        }
        assertTrue(lesson.id !in Household().cameThrough(rhudaur, isWon = true, asTheyWere, wereCold = false).done)
    }

    @Test
    fun `a meal lasts until they eat another, and only the new one is used up`() {
        val out = Household().gone(mapOf("mira" to stew, "cael" to stew))
        val next = out.ready(mapOf("mira" to trout))
        assertEquals(mapOf("mira" to trout, "cael" to stew), next.meals)
        assertEquals(setOf("mira"), next.newMeals)
    }

    @Test
    fun `what's in a meal is still in it at the next fire, and only counts as eaten once`() {
        val fed = mapOf("mira" to stew.copy(addInId = "rosehips"))
        assertEquals(setOf("mira"), Household().ready(fed).newExtras.keys)
        val out = Household().gone(fed)
        assertEquals("rosehips", out.ready().meals.getValue("mira").addInId)
        assertTrue(out.ready().newExtras.isEmpty())
        assertEquals("their favorite", setOf("mira"), out.favorites)
    }

    @Test
    fun `draughts are drunk before they leave, last until they're home, and never outnumber what there is`() {
        val home = Household(brewed = mapOf(WARMING_DRAUGHT to 1), drinks = everyone.associateWith { WARMING_DRAUGHT })
        assertEquals(setOf("mira"), home.ready().newDrinks.keys)
        val out = home.gone()
        assertTrue(out.brewed.isEmpty())
        assertEquals(mapOf("mira" to WARMING_DRAUGHT), out.ready().drunk)
        assertTrue(out.copy(brewed = mapOf(WARMING_DRAUGHT to 5), drinks = mapOf("cael" to WARMING_DRAUGHT)).ready().newDrinks.isEmpty())
    }

    @Test
    fun `anyone can have a focus draught, and it helps only their steel`() {
        val home = Household(brewed = mapOf("sloe_draught" to 3), drinks = everyone.associateWith { "sloe_draught" })
        val prepared = home.ready()
        assertEquals(everyone.toSet(), prepared.newDrinks.keys)
        assertEquals(mapOf("sloe_draught" to 3 - everyone.size), home.gone().brewed)
        val (mira, cael) = everyone.map { id -> prepared.ready(memberInput(people.first { it.id == id }, curves, level = 10, plate = null), addIns, trees, draughts) }
        assertTrue(mira.draughtPotency > 0f && mira.warmth == 0f)
        assertEquals(mira.draughtPotency, cael.draughtPotency)
    }

    @Test
    fun `the bad blood draught gives them bad blood and starts them poisoned, and nothing else does`() {
        fun drank(draught: String) = Household(brewed = mapOf(draught to 1), drinks = mapOf("mira" to draught)).ready()
            .ready(memberInput(people.first { it.id == "mira" }, curves, level = 13, plate = null), addIns, trees, draughts)
        assertTrue(drank("bad_blood_draught").hasBadBlood)
        assertTrue(drank("bad_blood_draught").startPoison > 0f)
        assertTrue(drank("bad_blood_draught").woundPoison > 0f)
        assertFalse(drank("sloe_draught").hasBadBlood)
        assertEquals(0f, drank("sloe_draught").startPoison)
        assertEquals(0f, drank("sloe_draught").woundPoison)
    }

    @Test
    fun `warming draughts from an old save are still there, even for someone who's out`() {
        val old = """{"draughts":3,"drinking":["cael"],"trip":{"next":"$FIRST","conditions":{},"warmed":["mira"]}}"""
        val home = PlayerState(household = old).home
        assertEquals(mapOf(WARMING_DRAUGHT to 3), home.brewed)
        assertEquals(mapOf("mira" to WARMING_DRAUGHT), home.trip!!.drunk)
        assertEquals("only counted once", home, PlayerState(household = home.saved()).home)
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
    fun `everyone has six skills in each color, two to a side and one after both, and no two of theirs share an id`() {
        assertEquals(listOf("warden", "fighter", "keeper", "captain"), trees.trees.map { it.role })
        for (tree in trees.trees) {
            assertEquals(SkillHue.entries, tree.colors.map { it.color })
            assertTrue(tree.role, tree.colors.all { it.left.size == 2 && it.right.size == 2 && it.last != null })
            assertEquals(tree.role, 18, tree.colors.flatMap { it.places }.map { it.id }.toSet().size)
            assertEquals("no two share an id", tree.skills.size, tree.skills.map { it.id }.toSet().size)
        }
        val all = trees.trees.flatMap { it.skills }
        assertEquals("everything a skill can do has a skill", SkillEffect.entries.toSet(), all.map { it.effect }.toSet())
        assertTrue("the words match the number", all.filter { "twice as" in it.text }.all { it.amount == 1f })
        assertEquals("a point at 2, 4, 6, 7 and 8", listOf(0, 1, 1, 2, 2, 3, 4, 5, 5, 5), (1..10).map(trees::pointsAt))
        assertEquals("and three more in the Lone-lands", listOf(5, 6, 6, 6, 7, 7, 7, 8, 8, 8), (11..20).map(trees::pointsAt))
    }

    private val hurtAtTheFire = asTheyWere + ("mira" to Condition(0.7f, wounds = 1, unrested = 0.4f))
    private fun atTheFireWith(vararg worn: String) = Household(skills = mapOf("mira" to worn.toSet())).gone().cameThrough(barrow[0], isWon = true, hurtAtTheFire, wereCold = false)
    private fun Household.nowWith(vararg ids: String) = copy(skills = mapOf("mira" to ids.toSet())).ready()

    @Test
    fun `giving up a skill at a campfire costs them their rest, and taking it back in time doesn't`() {
        val fire = atTheFireWith("harder_hits", "bleeding")
        assertEquals("as they were", 0.7f, fire.ready().conditions.getValue("mira").health, 0f)
        val swapped = fire.nowWith("harder_hits", "lucky")
        assertEquals(setOf("mira"), swapped.unrested)
        assertEquals(0.4f, swapped.conditions.getValue("mira").health, 0f)
        assertEquals("the wound is the same", 1, swapped.conditions.getValue("mira").wounds)
        assertTrue(fire.nowWith("harder_hits", "bleeding").unrested.isEmpty())
    }

    @Test
    fun `a new skill at a campfire is free, and so is anything at home`() {
        assertTrue(atTheFireWith("harder_hits").nowWith("harder_hits", "bleeding").unrested.isEmpty())
        assertTrue(Household(skills = mapOf("mira" to setOf("harder_hits"))).nowWith("tougher").unrested.isEmpty())
    }

    @Test
    fun `it's only paid once, and someone who was down can still go on`() {
        val fire = atTheFireWith("harder_hits")
        val gone = fire.copy(skills = mapOf("mira" to setOf("tougher"))).let { it.setOut(barrow[1], it.ready()) }
        assertEquals(0.4f, gone.trip!!.conditions.getValue("mira").health, 0f)
        assertTrue("those are the skills they have now", gone.ready().unrested.isEmpty())
        assertEquals(0.1f, Condition(0.5f, wounds = 1, unrested = 0f).withoutRest().health, 0f)
    }

    @Test
    fun `a game saved with stances still opens`() {
        val old = """{"stances":{"mira":"OPENINGS"},"trip":{"next":"${barrow[1].id}","conditions":{"mira":{"health":0.5,"wounds":1}}}}"""
        val home = com.liquidcode7.hearthcraft.data.db.PlayerState(household = old).home
        assertTrue(home.skills.isEmpty())
        assertEquals("at least the health they had", 0.5f, home.ready().conditions.getValue("mira").health, 0f)
    }

    /** Five points each for the other three, different every trip: three in one color and two in another. The barrow is made for a company with skills. */
    private fun othersSkills(seed: Long): Map<String, Set<String>> {
        val random = Random(seed)
        return listOf("warden", "keeper", "captain").associateWith { role ->
            val (most, next) = trees.of(role)!!.colors.shuffled(random)
            fun side(color: SkillColor) = listOf(color.first) + if (random.nextBoolean()) color.left else color.right
            (side(most) + side(next).take(2)).map { it.id }.toSet()
        }
    }

    /** One whole trip. Everyone is picked by role. [skills] are the Fighter's, and with none nobody has any. */
    private data class Plan(val meals: Map<String, String>, val skills: Set<String> = emptySet(), val comfort: Comfort? = null, val isWarm: Boolean = true, val swaps: List<Map<String, String>> = emptyList(), val extra: String = "")

    private val best = Plan(
        meals = mapOf("warden" to "mig", "fighter" to "agi", "keeper" to "wil", "captain" to "wil"),
        skills = setOf("opening", "slowed", "worn_down", "tougher", "back_up")
    )

    private fun isCleared(plan: Plan, grade: Grade, build: String, seed: Long): Boolean {
        val company = company(build)
        fun idOf(role: String) = company.first { it.role.lowercase() == role }.id
        fun plates(meals: Map<String, String>) = meals.entries.associate { (role, stat) -> idOf(role) to Eaten(recipes.first { it.points.isNotEmpty() && it.boosts == listOf(stat) }.id, grade.ordinal, plan.extra) }
        val leaf = rules.leaves.find { it.comfort != null && it.comfort == plan.comfort }
        var home = Household(
            pipes = if (leaf == null) emptyMap() else company.filter { leaf.comfort!!.suits(it.role.lowercase(), hasFireNext = true) }.associate { it.id to leaf.id },
            skills = if (plan.skills.isEmpty()) emptyMap() else (othersSkills(seed) + ("fighter" to plan.skills)).mapKeys { idOf(it.key) }, brewed = mapOf(WARMING_DRAUGHT to PLENTY),
            drinks = if (plan.isWarm) company.associate { it.id to WARMING_DRAUGHT } else emptyMap()
        )
        for ((number, fight) in barrow.withIndex()) {
            val meals = if (number == 0) plan.meals else plan.swaps.getOrNull(number - 1).orEmpty()
            val prepared = home.prepare(company.map { it.id }, plates(meals), leaf?.let { jarOf(it.id, PLENTY) }.orEmpty(), rules, addIns, draughts, hasFireNext = fight.deeper.isNotEmpty())
            val party = company.filter { it.id in prepared.going }.map { member ->
                val plate = prepared.meals[member.id]?.let { eaten -> recipes.first { it.id == eaten.dishId }.plate(grade) }
                prepared.ready(memberInput(member, curves, 8, plate, enemyCategory = fight.enemyCategory), addIns, trees, draughts)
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
    fun `good food, warmth and the right skills decide it`() {
        val bleeding = best.copy(skills = setOf("harder_hits", "bleeding", "deep_wounds", "tougher", "back_up"))
        val plans = mapOf("best" to cleared(best), "bleeding" to cleared(bleeding), "no skills" to cleared(best.copy(skills = emptySet())), "cold" to cleared(best.copy(isWarm = false)), "melee" to cleared(best.copy(meals = best.meals + ("fighter" to "mig")), "melee"))
        println("Cleared, Fine Superb Pristine: $plans")
        val (fine, superb, pristine) = plans.getValue("best")
        // It hits 10% harder since extras went in the pot (Wes, 30 December 2026). Before that, Pristine alone won over 90.
        assertTrue("$plans", pristine in 70f..90f && superb >= fine + 15 && pristine >= superb + 5)
        assertTrue("$plans", plans.getValue("cold").all { it <= 5 })
        assertTrue("$plans", plans.getValue("bleeding")[1] <= superb - 8)
    }

    @Test
    fun `the right extras are worth more than better cooking, and with Pristine food it's close to certain`() {
        val plain = cleared(best)
        val withExtras = cleared(best.copy(extra = "honey_mustard"))
        println("With honey and mustard, Fine Superb Pristine: $withExtras against $plain")
        assertTrue("$withExtras against $plain", withExtras[0] in 70f..95f && withExtras[0] > plain[1] && withExtras[2] >= 95f)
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
