package com.liquidcode7.hearthcraft.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test

class PlatesLeftTest {
    private fun plates(quantity: Int, grade: Int = 0) =
        PreparedFoodDetail("stew", "Stew", "", 2, quantity = quantity, grade = grade)

    @Test
    fun `the last plate isn't offered to a second person`() {
        val stew = plates(1)
        assertEquals(emptyList<PreparedFoodDetail>(), platesLeftFor("mira", listOf(stew), mapOf("aldric" to stew)))
    }

    @Test
    fun `the count drops as plates are given out`() {
        val stew = plates(3)
        val left = platesLeftFor("mira", listOf(stew), mapOf("aldric" to stew, "cael" to stew))
        assertEquals(listOf(1), left.map { it.quantity })
    }

    @Test
    fun `someone changing their food still sees their own plate`() {
        val stew = plates(1)
        assertEquals(listOf(1), platesLeftFor("mira", listOf(stew), mapOf("mira" to stew)).map { it.quantity })
    }

    @Test
    fun `a different quality is a different plate`() {
        val crude = plates(1, grade = 0)
        val pristine = plates(1, grade = 4)
        assertEquals(listOf(crude), platesLeftFor("mira", listOf(crude, pristine), mapOf("aldric" to pristine)))
    }

    @Test
    fun `an emptied row is never offered`() {
        assertEquals(emptyList<PreparedFoodDetail>(), platesLeftFor("mira", listOf(plates(0)), emptyMap()))
    }
}
