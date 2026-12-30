package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.model.PatchNotes
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangelogTest {
    private val patches: List<PatchNotes> = Json.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/changelog.json")!!.bufferedReader().readText()
    )

    @Test
    fun `the newest notes are for this version`() = assertEquals(BuildConfig.VERSION_NAME.substringBefore("-"), patches.first().version)

    @Test
    fun `a build with a name keeps it`() {
        assertEquals("Version 0.43", PatchNotes("0.43", emptyList()).title)
        assertEquals("Full 40", PatchNotes("Full 40", emptyList()).title)
    }

    @Test
    fun `every version says what changed`() = assertTrue(patches.all { patch -> patch.changes.isNotEmpty() && patch.changes.all { it.isNotBlank() } })
}
