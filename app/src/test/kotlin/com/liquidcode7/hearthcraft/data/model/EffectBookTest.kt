package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.engine.Comfort
import com.liquidcode7.hearthcraft.engine.Effect
import com.liquidcode7.hearthcraft.engine.EffectSource
import com.liquidcode7.hearthcraft.engine.Inspiration
import com.liquidcode7.hearthcraft.engine.State
import com.liquidcode7.hearthcraft.ui.screen.inReadingOrder
import com.liquidcode7.hearthcraft.ui.screen.numberOn
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EffectBookTest {
    private val json = Json { ignoreUnknownKeys = true }
    private inline fun <reified T> read(name: String): T =
        json.decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText())

    private val trees = read<SkillTrees>("skills")
    private val book = EffectBook(read("effects"), trees, read<PipeWeed>("pipeweed").leaves, read("inspirations"), read("mixes"))
    private val roles = trees.trees.associate { it.role to it.role }
    private fun about(id: String, source: EffectSource = EffectSource.STATE, by: String = "", until: Int = 0, amount: Int = 0) =
        book.about(Effect(id, source, by, until, amount), roles)

    @Test
    fun `everything that can be on someone has words`() {
        State.entries.forEach { assertNotNull(it.name, about(it.name)) }
        Comfort.entries.forEach { assertNotNull(it.name, about(it.name, EffectSource.LEAF)) }
        Inspiration.entries.forEach { assertNotNull(it.name, about(it.id, EffectSource.INSPIRATION)) }
        for (tree in trees.trees) tree.skills.forEach { assertNotNull(it.id, about(it.effect.name, EffectSource.SKILL, by = tree.role)) }
        read<List<AddIn>>("mixes").forEach { mix -> assertEquals(mix.name, about(mix.skill!!.name, EffectSource.MEAL)!!.name) }
        assertNull("gone from the game", about("OLD_THING"))
    }

    @Test
    fun `only what happens in the fight is shown, and not the skills and supplies they came with`() {
        fun isShown(id: String, source: EffectSource = EffectSource.STATE, by: String = "", until: Int = 0) = !about(id, source, by, until)!!.isSteady
        for (it in listOf("FROZEN", "FREED", "DREAD", "POISONED", "COLD", "WOUNDS", "LOST_HEART", "HEALING", "LUCKY_NEXT", "GROWN")) assertTrue(it, isShown(it))
        for (it in listOf("PRESENCE", "HOPE", "RELIC", "WARM", "HEALTHIER")) assertFalse(it, isShown(it))
        assertFalse(isShown("LIFTS", EffectSource.SKILL, "captain"))
        assertFalse(isShown("RALLIES", EffectSource.SKILL, "warden", until = 60))
        assertFalse(isShown("GETS_UP", EffectSource.MEAL))
        assertTrue(isShown("BLEEDING", EffectSource.SKILL, "fighter"))
        assertTrue(isShown("FALL_RALLIES", EffectSource.SKILL, "captain", until = 60))
        assertTrue("a leaf is news once it's working", isShown("COURAGE", EffectSource.LEAF, until = 60) && !isShown("COURAGE", EffectSource.LEAF))
    }

    @Test
    fun `green is good for whoever has it, so the enemy's strengths are green and what's done to it is red`() {
        for (it in listOf("GROWN", "ARMORED", "DEAD", "FEEDS", "BITES", "DREADFUL", "CHILLING")) assertFalse(it, about(it)!!.hurts)
        val bleeding = Effect("BLEEDING", EffectSource.SKILL, by = "fighter")
        assertTrue(book.about(bleeding, roles, isOnEnemy = true)!!.hurts)
        assertFalse("a skill on a friend helps them", about("LIFTS", EffectSource.SKILL, by = "captain")!!.hurts)
        assertTrue(about("DREAD")!!.hurts)
    }

    @Test
    fun `the number is what's left of it, how many, or how much`() {
        assertEquals("7s", numberOn(about("FREED", until = 60)!!, tick = 40))
        assertEquals("1s", numberOn(about("FREED", until = 60)!!, tick = 59))
        assertEquals("×2", numberOn(about("WOUNDS", amount = 2)!!, tick = 1))
        assertEquals("21%", numberOn(about("DREAD", amount = 21)!!, tick = 1))
        assertEquals("", numberOn(about("HOPE")!!, tick = 1))
    }

    @Test
    fun `what hurts comes first, then what's running out`() {
        val mixed = listOf(about("HOPE")!!, about("FREED", until = 60)!!, about("DREAD", amount = 21)!!)
        assertEquals(listOf("DREAD", "FREED", "HOPE"), inReadingOrder(mixed).map { it.effect.id })
    }
}
