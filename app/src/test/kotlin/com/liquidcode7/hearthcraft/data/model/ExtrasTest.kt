package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.ui.viewmodel.extrasFor
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What goes in a pot from the spice shelf, and what two of them do together. */
class ExtrasTest {
    private val json = Json { ignoreUnknownKeys = true }
    private inline fun <reified T> read(name: String): T =
        json.decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText())
    private val singles = read<List<AddIn>>("addins")
    private val mixes = read<List<AddIn>>("mixes")
    private val all = singles + mixes
    private fun one(id: String) = singles.first { it.id == id }
    private fun home(vararg shelf: Pair<String, Int>, known: Set<String> = emptySet()) = Household(built = setOf(SPICE_SHELF), addIns = mapOf(*shelf), mixesKnown = known)

    @Test
    fun `any two kinds do one thing together, and no two pairs do the same`() {
        for (a in singles) for (b in singles) {
            val together = extraFor(listOf(a, b), all)
            if (a.effect == b.effect) assertNull("${a.id} and ${b.id}", together)
            else assertEquals("${a.id} and ${b.id}", extraFor(listOf(b, a), all), together!!)
        }
        assertEquals(10, mixes.size)
        assertEquals(10, mixes.map { it.skill!! }.toSet().size)
        assertEquals("no id twice", all.size, all.map { it.id }.toSet().size)
    }

    @Test
    fun `whoever loves one of them loves the pair`() {
        for (mix in mixes) assertEquals(mix.id, singles.filter { it.effect in mix.of }.flatMap { it.lovedBy }.toSet(), mix.lovedBy.toSet())
    }

    @Test
    fun `the game can name what someone loves in a pair`() {
        val names = mapOf("cael" to "Dark honey", "melee_fighter" to "Hot mustard", "aldric" to "Marrow bone", "mira" to "Rosehips", "borin_ironmantle" to "Smoked meat")
        for (mix in mixes) for ((who, name) in names) assertEquals("${mix.id} for $who", name.takeIf { mix.isLovedBy(who) }, mix.favoriteOf(who, singles))
        assertEquals("Smoked venison", one("smoked_venison").favoriteOf("borin_ironmantle", singles))
    }

    @Test
    fun `smoked bacon and smoked venison do the same in any pair`() =
        assertEquals(extraFor(listOf(one("rosehips"), one("smoked_bacon")), all), extraFor(listOf(one("smoked_venison"), one("rosehips")), all))

    @Test
    fun `nothing is offered without a spice shelf, or with nothing on it`() {
        assertNull(extrasFor(Household(addIns = mapOf("rosehips" to 3)), emptyList(), all))
        assertNull(extrasFor(home(), emptyList(), all))
        assertEquals(listOf("rosehips"), extrasFor(home("rosehips" to 3), emptyList(), all)!!.offered.map { it.addIn.id })
    }

    @Test
    fun `two go in, never a third, and never two of a kind`() {
        val home = home("dark_honey" to 1, "rosehips" to 1, "smoked_bacon" to 1, "smoked_venison" to 1)
        fun open(vararg picked: String) = extrasFor(home, picked.toList(), all)!!.offered.filter { it.isOpen }.map { it.addIn.id }.toSet()
        assertEquals(4, open().size)
        assertEquals("they can take it out again", setOf("dark_honey", "rosehips", "smoked_bacon"), open("smoked_bacon"))
        assertEquals(setOf("dark_honey", "rosehips"), open("dark_honey", "rosehips"))
    }

    @Test
    fun `a pair says nothing about what it does until it's been cooked, and a single always says`() {
        val shelf = arrayOf("dark_honey" to 1, "marrow_bone" to 1)
        val single = extrasFor(home(*shelf), listOf("dark_honey"), all)!!
        assertFalse(single.isUntried)
        assertEquals("dark_honey", single.does!!.id)
        assertTrue(extrasFor(home(*shelf), listOf("dark_honey", "marrow_bone"), all)!!.isUntried)
        assertFalse(extrasFor(home(*shelf, known = setOf("honey_marrow")), listOf("marrow_bone", "dark_honey"), all)!!.isUntried)
    }

    @Test
    fun `a pot takes one of each off the shelf, or doesn't go on`() {
        val home = home("dark_honey" to 2, "rosehips" to 1)
        val picked = listOf(one("dark_honey"), one("rosehips"))
        assertTrue(home.hasForThePot(picked))
        val after = home.takenForThePot(picked)
        assertEquals(mapOf("dark_honey" to 1), after.addIns)
        assertFalse("the rosehips are gone", after.hasForThePot(picked))
        assertTrue(after.hasForThePot(emptyList()))
        assertFalse(Household(addIns = home.addIns).hasForThePot(picked))
    }

    @Test
    fun `a pair is written down once it's done, and a single has nothing to write`() {
        val home = home().cooked(mixes.first()).cooked(one("rosehips")).cooked(null)
        assertEquals(setOf(mixes.first().id), home.mixesKnown)
    }

    @Test
    fun `an extra that was chosen for someone in an old save is still on the shelf`() {
        val old = """{"built":["spice_shelf"],"addIns":{"rosehips":2},"packed":{"mira":"rosehips"}}"""
        assertEquals(mapOf("rosehips" to 2), json.decodeFromString<Household>(old).addIns)
    }
}
