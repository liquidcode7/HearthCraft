package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.*
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DAY = 9L

/** What the pages say once there are skills. */
class SkillPagesTest {
    private val json = Json { ignoreUnknownKeys = true }
    private inline fun <reified T> read(name: String): T =
        json.decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText())
    private val skills = read<HomeSkills>("home_skills")
    private val cooking = read<Cooking>("cooking")
    private val garden = read<Garden>("garden")
    private val addIns = read<List<AddIn>>("addins")
    private val land = read<Land>("land")
    private val ingredients = read<List<Ingredient>>("ingredients")
    private val stew = read<List<Recipe>>("recipes").first { it.id == "spiced_mutton_roast" }
    private fun perks(vararg amounts: Pair<Perk, Int>) = Perks(mapOf(*amounts))

    private fun entry(pots: Int) = kitchenBook(
        listOf(stew), setOf(stew.id), stew.ingredients.map { InventoryItem(it.id, it.qty * pots) }, 0, cooking
    ).single()

    @Test
    fun `a double batch needs twice as much, and is only offered with the skill`() {
        val big = FireNow(perks(Perk.BIG_POT to 200))
        assertFalse(potState(entry(2), withCare = true, hasKitchen = false, cooking).canBeBig)
        val one = potState(entry(1), withCare = true, hasKitchen = false, cooking, big, isBig = false)
        assertTrue(one.canBeBig && one.hasEverything)
        val two = potState(entry(1), withCare = true, hasKitchen = false, cooking, big, isBig = true)
        assertFalse(two.hasEverything)
        assertEquals(entry(1).lines.map { it.need * 2 }, two.lines.map { it.need })
        assertEquals(6 to 60, two.servings to two.carefulMinutes)
        assertTrue(potState(entry(2), withCare = true, hasKitchen = false, cooking, big, isBig = true).hasEverything)
        assertEquals("points taken back while it was picked", 1, potState(entry(2), true, false, cooking, FireNow(), isBig = true).pots)
    }

    @Test
    fun `the page shows the XP and the minutes their skills change`() {
        val fire = FireNow(perks(Perk.CAREFUL_FASTER to 5))
        val plain = potState(entry(1), withCare = true, hasKitchen = false, cooking)
        val better = potState(entry(1), withCare = true, hasKitchen = false, cooking, fire, skillXp = 6)
        assertEquals(30 to 5, plain.carefulMinutes to plain.quickMinutes)
        assertEquals("28 and a half, rounded up", 29, better.carefulMinutes)
        assertEquals(plain.xp.first + 6..plain.xp.last + 6, better.xp)
    }

    @Test
    fun `a double batch can only have extras there are two of`() {
        val home = Household(built = setOf(SPICE_SHELF), addIns = mapOf("rosehips" to 1, "dark_honey" to 2))
        val offered = extrasFor(home, listOf("rosehips"), addIns, pots = 2)!!.offered
        assertEquals(mapOf("dark_honey" to true, "rosehips" to false), offered.associate { it.addIn.id to it.isOpen })
        assertTrue("one that's short comes out by itself", offered.none { it.isPicked })
    }

    @Test
    fun `the skills page says what's open, what's left, and when points can come back`() {
        val cook = PlayerState(practiceLearned = "stew:${cookingXpForLevel(cooking, 4)}", household = Household(craftPoints = mapOf("banked_coals" to 2)).saved())
        val page = craftDetail(skills, Craft.COOKING, cook, cooking, DAY)
        assertEquals(4 to 1, page.level.level to page.pointsLeft)
        assertTrue(page.hasSomethingToSpend && page.canTakeBack)
        val fire = page.branches.first().skills.associateBy { it.skill.id }
        assertFalse("it's full", fire.getValue("banked_coals").canAdd)
        assertTrue(fire.getValue("change_of_pot").canAdd)
        assertTrue(fire.getValue("busy_hearth").isLocked)
        assertFalse("nothing earned yet", craftDetail(skills, Craft.GARDENING, cook, cooking, DAY).hasSomethingToSpend)
        val spent = cook.copy(household = cook.home.copy(craftPoints = mapOf("banked_coals" to 2, "change_of_pot" to 1), pointsBackOn = mapOf(Craft.COOKING to DAY)).saved())
        val after = craftDetail(skills, Craft.COOKING, spent, cooking, DAY)
        assertFalse(after.hasSomethingToSpend || after.canTakeBack)
        assertTrue(after.isBackTomorrow)
    }

    @Test
    fun `a skill stays a secret until the one before it has a point`() {
        fun secret(home: Household) = craftDetail(skills, Craft.COOKING, PlayerState(household = home.saved()), cooking, DAY)
            .branches.first().skills.filter { it.isSecret }.map { it.skill.id }
        assertEquals(listOf("change_of_pot", "busy_hearth", "big_pot"), secret(Household()))
        val spent = Household(craftPoints = mapOf("banked_coals" to 2, "change_of_pot" to 1))
        assertEquals("the next one shows before it has any", listOf("big_pot"), secret(spent))
        assertEquals("each one is a step further off", listOf(0, 1, 2, 3), craftDetail(skills, Craft.COOKING, PlayerState(), cooking, DAY).branches.first().skills.map { it.stepsOff })
        assertEquals("taking points back doesn't make them forget", listOf("big_pot"), secret(skills.takenBack(spent, Craft.COOKING, DAY)))
    }

    @Test
    fun `the garden offers a hedge and a basket only with the skills`() {
        val state = PlayerState(cuttingIds = "taters", household = Household(built = setOf(SPICE_SHELF)).saved())
        val beds = listOf(GardenBed(0, "rosehips", readyAt = 0, lastCropId = "taters"))
        val pantry = listOf(InventoryItem("taters", 12), InventoryItem("sage", 40))
        fun page(rules: Garden, home: Household = state.home) = gardenDetail(rules, land, state.copy(household = home.saved()), beds, ingredients, addIns, pantry, DAY)
        assertEquals(listOf("taters"), page(garden).toGrow.map { it.ingredientId })
        assertNull(page(garden).baskets)
        assertEquals("Rosehips", page(garden).beds.single().cropName)
        val better = garden.with(perks(Perk.ROSEHIPS to 1, Perk.BASKETS to 1))
        assertEquals(listOf("taters", "rosehips"), page(better).toGrow.map { it.ingredientId })
        assertEquals("a hedge isn't a clipping", listOf("taters"), page(better).clippings.map { it.ingredientId })
        assertEquals("there's no inn to send it to", null, gardenDetail(better, land, state, beds, ingredients, addIns, pantry, DAY, isInnOpen = false).baskets)
        assertEquals(480, page(better).beds.single().minutesFor["rosehips"])
        assertEquals(mapOf("taters" to 12), page(better).baskets!!.toTrade.mapKeys { it.key.ingredientId })
        assertEquals(0, page(better, state.home.copy(baskets = DayOf(DAY, 1))).baskets!!.left)
        assertEquals(1, page(better, state.home.copy(baskets = DayOf(DAY - 1, 1))).baskets!!.left)
    }

    @Test
    fun `changing the surprises for a trip doesn't plan it twice`() {
        val old = StopPlan("streams", "trout", listOf("taters"))
        val new = StopPlan("streams", "trout", listOf("wild_leek"))
        assertEquals(setOf(0, 2), partsFor(new, listOf(old, null, old)))
        assertEquals(listOf(new, null, null), planFor(new, setOf(0), listOf(old, null, old)))
    }
}
