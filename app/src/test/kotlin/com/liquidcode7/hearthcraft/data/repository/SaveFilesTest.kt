package com.liquidcode7.hearthcraft.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SaveFilesTest {
    @get:Rule val phone = TemporaryFolder()

    private val saves by lazy { SaveFiles(databases = phone.newFolder("databases"), timers = phone.newFolder("no_backup")) }

    /** Writes what a game and its timers leave on the phone. */
    private fun play(save: Int) {
        listOf("", "-wal", "-shm").forEach { saves.database(save).resolveSibling(saves.database(save).name + it).writeText("save $save") }
        saves.timersFolder(save).mkdirs()
        listOf("androidx.work.workdb", "androidx.work.workdb-wal").forEach { File(saves.timersFolder(save), it).writeText("timers $save") }
    }

    @Test
    fun `the first save is the game everyone already has`() {
        assertEquals("hearthcraft.db", saves.database(1).name)
        assertEquals("no_backup", saves.timersFolder(1).name)
    }

    @Test
    fun `no two saves share a game or its timers`() {
        assertEquals(SAVES.count(), SAVES.map { saves.database(it) }.toSet().size)
        assertEquals(SAVES.count(), SAVES.map { saves.timersFolder(it) }.toSet().size)
    }

    @Test
    fun `a save is empty until it's been played`() {
        assertFalse(saves.isStarted(2))
        play(2)
        assertTrue(saves.isStarted(2))
    }

    @Test
    fun `clearing one save leaves the others and their timers alone`() {
        SAVES.forEach(::play)
        for (save in SAVES) {
            saves.clear(save)
            assertFalse("save $save", saves.isStarted(save))
            assertTrue(saves.timersFolder(save).listFiles().orEmpty().none { it.isFile })
            SAVES.filter { it > save }.forEach { other ->
                assertEquals("save $other", saves.database(other).readText())
                assertEquals("timers $other", File(saves.timersFolder(other), "androidx.work.workdb").readText())
            }
        }
    }

    @Test
    fun `clearing an empty save does nothing`() = saves.clear(3)
}
