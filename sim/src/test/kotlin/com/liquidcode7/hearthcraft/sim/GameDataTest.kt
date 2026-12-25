package com.liquidcode7.hearthcraft.sim

import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GameDataTest {
    @get:Rule val folder = TemporaryFolder()
    private fun problem() = assertThrows(BadSetup::class.java) { GameData.load(folder.root) }.message!!

    @Test
    fun `a typo in a data file names the file`() {
        folder.newFile("encounters.json").writeText("[ { \"id\": oops } ]")
        assertTrue(problem().contains("encounters.json"))
    }

    @Test
    fun `running from the wrong folder says so`() = assertTrue(problem().contains("HearthCraft folder"))
}
