package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.AddIn
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Where the extras sit in the picture of the pot. */
class PotSpotsTest {
    private val empty = listOf<String?>(null, null)

    @Test
    fun `extras fill the spots in the order they go in`() {
        val one = spotsFor(empty, listOf("rosehips"))
        assertEquals(listOf("rosehips", null), one)
        assertEquals(listOf("rosehips", "dark_honey"), spotsFor(one, listOf("rosehips", "dark_honey")))
    }

    @Test
    fun `taking one out leaves the other where it is`() {
        val both = listOf("rosehips", "dark_honey")
        assertEquals(listOf(null, "dark_honey"), spotsFor(both, listOf("dark_honey")))
        assertEquals("the next one goes in the empty spot", listOf("hot_mustard", "dark_honey"), spotsFor(listOf(null, "dark_honey"), listOf("dark_honey", "hot_mustard")))
        assertEquals(empty, spotsFor(both, emptyList()))
    }

    @Test
    fun `every extra has a picture`() {
        val json = javaClass.classLoader!!.getResourceAsStream("data/addins.json")!!.bufferedReader().readText()
        Json { ignoreUnknownKeys = true }.decodeFromString<List<AddIn>>(json).forEach { assertNotNull(it.id, extraPicture(it.id)) }
    }
}
