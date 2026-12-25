package com.liquidcode7.hearthcraft.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val STEW = "goodmans_stew"
private const val CRUDE = 0
private const val PRISTINE = 4

class TakeServingsTest {
    private val inventory = InMemoryStore().inventory

    private suspend fun gradesLeft() = inventory.observePreparedFood().first().map { it.grade }

    @Test
    fun `sending a Pristine plate uses up the Pristine one`() = runBlocking {
        inventory.addPreparedFood(STEW, CRUDE)
        inventory.addPreparedFood(STEW, PRISTINE)
        assertTrue(inventory.takeServings(listOf(Serving(STEW, PRISTINE, rank = 0))))
        assertEquals(listOf(CRUDE), gradesLeft())
    }

    @Test
    fun `rank is matched too`() = runBlocking {
        inventory.addPreparedFood(STEW, CRUDE, rank = 0)
        inventory.addPreparedFood(STEW, CRUDE, rank = 2)
        inventory.takeServings(listOf(Serving(STEW, CRUDE, rank = 2)))
        assertEquals(listOf(0), inventory.observePreparedFood().first().map { it.rank })
    }

    @Test
    fun `one plate can't feed two people, and nothing is taken`() = runBlocking {
        inventory.addPreparedFood(STEW, PRISTINE)
        val plate = Serving(STEW, PRISTINE, rank = 0)
        assertFalse(inventory.takeServings(listOf(plate, plate)))
        assertEquals(1, inventory.preparedFoodQty(STEW))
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
