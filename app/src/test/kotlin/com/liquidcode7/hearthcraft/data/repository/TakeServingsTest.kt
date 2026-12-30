package com.liquidcode7.hearthcraft.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val STEW = "spiced_mutton_roast"
private const val CRUDE = 0
private const val PRISTINE = 4

class TakeServingsTest {
    private val inventory = InMemoryStore().inventory

    private suspend fun gradesLeft() = inventory.observePreparedFood().first().map { it.grade }

    @Test
    fun `sending a Pristine plate uses up the Pristine one`() = runBlocking {
        inventory.addPreparedFood(STEW, CRUDE)
        inventory.addPreparedFood(STEW, PRISTINE)
        assertTrue(inventory.takeServings(listOf(Serving(STEW, PRISTINE))))
        assertEquals(listOf(CRUDE), gradesLeft())
    }

    @Test
    fun `one plate can't feed two people, and nothing is taken`() = runBlocking {
        inventory.addPreparedFood(STEW, PRISTINE)
        val plate = Serving(STEW, PRISTINE)
        assertFalse(inventory.takeServings(listOf(plate, plate)))
        assertEquals(1, inventory.preparedFoodQty(STEW))
    }

    @Test
    fun `the same dish with something in it is a different meal`() = runBlocking {
        inventory.addPreparedFood(STEW, PRISTINE)
        repeat(2) { inventory.addPreparedFood(STEW, PRISTINE, "honey_marrow") }
        assertFalse(inventory.takeServings(List(2) { Serving(STEW, PRISTINE) }))
        assertTrue(inventory.takeServings(listOf(Serving(STEW, PRISTINE, "honey_marrow"))))
        assertEquals(mapOf("" to 1, "honey_marrow" to 1), inventory.observePreparedFood().first().associate { it.extras to it.quantity })
    }

    @Test
    fun `sending nobody any food is allowed`() = runBlocking {
        assertTrue(inventory.takeServings(emptyList()))
    }

    @Test
    fun `using the last treatment leaves no empty row behind`() = runBlocking {
        inventory.addPreparedFood("athelas_poultice", CRUDE)
        inventory.removePreparedFood("athelas_poultice", CRUDE)
        assertEquals(emptyList<Int>(), gradesLeft())
    }
}
