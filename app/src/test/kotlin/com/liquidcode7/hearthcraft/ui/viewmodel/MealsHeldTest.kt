package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.PackedMeal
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
