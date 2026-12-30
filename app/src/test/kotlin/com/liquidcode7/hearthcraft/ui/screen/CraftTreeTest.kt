package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.HomeSkills
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** How the skills for cooking, gathering and gardening are drawn. */
class CraftTreeTest {
    private val trees = Json { ignoreUnknownKeys = true }
        .decodeFromString<HomeSkills>(javaClass.classLoader!!.getResourceAsStream("data/home_skills.json")!!.bufferedReader().readText()).trees

    @Test
    fun `every skill has a picture, and no two on a page look the same`() {
        trees.forEach { tree ->
            val icons = tree.branches.flatMap { it.skills }.map { skill -> craftIcon(skill.id).also { assertNotNull(skill.id, it) }!!.name }
            assertEquals(icons.toString(), icons.size, icons.toSet().size)
        }
    }

    @Test
    fun `the three trees on a page have a color each`() {
        trees.forEach { tree -> assertEquals(3, tree.branches.map { branchColor(it.name) }.toSet().size) }
    }
}
