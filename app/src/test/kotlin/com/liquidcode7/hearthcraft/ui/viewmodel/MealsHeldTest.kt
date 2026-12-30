package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.PackedMeal
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.AddInEffect
import com.liquidcode7.hearthcraft.data.repository.InMemoryStore
import com.liquidcode7.hearthcraft.data.repository.Serving
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** Meals picked on the Company tab, long before anyone sets out. */
class MealsHeldTest {
    private fun boar(quantity: Int, grade: Int = 2) = PreparedFoodDetail("boar", "Boar with Apples", quantity, grade)
    private fun packed(who: String, grade: Int = 2) = PackedMeal(who, "boar", grade)

    @Test
    fun `everyone holds the meal picked for them`() =
        assertEquals(setOf("aldric", "mira"), mealsHeld(listOf(packed("aldric"), packed("mira")), listOf(boar(2))).keys)

    @Test
    fun `one meal can't be held by two people`() =
        assertEquals(setOf("aldric"), mealsHeld(listOf(packed("aldric"), packed("mira")), listOf(boar(1))).keys)

    @Test
    fun `a meal that's gone, or came out differently, isn't held any more`() {
        assertEquals(emptySet<String>(), mealsHeld(listOf(packed("aldric")), emptyList()).keys)
        assertEquals(emptySet<String>(), mealsHeld(listOf(packed("aldric", grade = 4)), listOf(boar(3))).keys)
    }

    @Test
    fun `someone given a meal with something in it doesn't get the plain one instead`() {
        val honey = AddIn("dark_honey", "Dark honey", "", AddInEffect.HEALED_MORE, 0.1f)
        val pantry = listOf(boar(1), boar(1).copy(extra = honey))
        val meal = packed("aldric").copy(extras = honey.id)
        assertEquals(honey, mealsHeld(listOf(meal), pantry).getValue("aldric")!!.extra)
        assertEquals(emptySet<String>(), mealsHeld(listOf(meal), listOf(boar(3))).keys)
        assertEquals(listOf(null), notHeld(pantry, mealsHeld(listOf(meal), pantry)).map { it.extra })
    }

    @Test
    fun `anyone else is given a plain meal first, however good it is`() {
        val honey = AddIn("dark_honey", "Dark honey", "", AddInEffect.HEALED_MORE, 0.1f)
        val fancy = boar(1, grade = 1).copy(extra = honey)
        assertEquals(listOf(null, null, honey), plainestFirst(listOf(fancy, boar(1, grade = 4), boar(1))).map { it.extra })
        assertEquals("one of each quality to choose from", listOf(boar(1, grade = 4), fancy), onePerQuality(listOf(fancy, boar(1, grade = 4).copy(extra = honey), boar(1, grade = 4))))
    }

    @Test
    fun `the Pony can't buy what the company is taking`() {
        val pantry = listOf(boar(3))
        assertEquals(listOf(1), notHeld(pantry, mealsHeld(listOf(packed("aldric"), packed("mira")), pantry)).map { it.quantity })
        assertEquals(emptyList<PreparedFoodDetail>(), notHeld(listOf(boar(1)), mealsHeld(listOf(packed("aldric")), listOf(boar(1)))))
    }

    @Test
    fun `picking again swaps the meal, and it can be put back`() = runBlocking {
        val inventory = InMemoryStore().inventory
        inventory.pack("aldric", Serving("boar", 2))
        inventory.pack("aldric", Serving("trout", 3))
        assertEquals(listOf(PackedMeal("aldric", "trout", 3)), inventory.observePacked().first())
        inventory.unpack(listOf("aldric"))
        assertEquals(emptyList<PackedMeal>(), inventory.observePacked().first())
    }
}
