package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.Draught
import com.liquidcode7.hearthcraft.data.model.WARMING_DRAUGHT
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.PipeWeed
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import com.liquidcode7.hearthcraft.data.model.prepare
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What someone is offered next to their meal. */
class SlotsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private inline fun <reified T> read(name: String): T =
        json.decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText())
    private val addIns = read<List<AddIn>>("addins")
    private val leaves = read<PipeWeed>("pipeweed")
    private val draughts = read<List<Draught>>("draughts")

    private val borin = BandMemberWithState("borin_ironmantle", "Borin", "", "", "", role = "warden", isAlive = true)
    private val actions = SlotActions({ _, _ -> }, { _, _ -> }, { _, _ -> }, { _, _ -> })

    @Test
    fun `the last draught says who has it too`() {
        val home = Household(brewed = mapOf(WARMING_DRAUGHT to 1), drinks = mapOf("mira" to WARMING_DRAUGHT))
        val prepared = home.prepare(listOf("mira", borin.memberId), emptyMap(), emptyList(), leaves, addIns, draughts, hasFireNext = false)
        val draught = slotsFor(borin, home, prepared, draughts, SkillTrees(emptyList(), emptyList()), emptyMap(), actions).single { it.title == "Draught" }.choices.last()
        assertFalse(draught.isOpen)
        assertEquals("The others have it all.", draught.text)
    }

    @Test
    fun `everyone can have the same draught, while there's enough on the shelf`() {
        val home = Household(brewed = mapOf("sloe_draught" to 3), drinks = mapOf("mira" to "sloe_draught"))
        val prepared = home.prepare(listOf("mira", borin.memberId), emptyMap(), emptyList(), leaves, addIns, draughts, hasFireNext = false)
        val draught = slotsFor(borin, home, prepared, draughts, SkillTrees(emptyList(), emptyList()), emptyMap(), actions).single { it.title == "Draught" }.choices.last()
        assertTrue(draught.isOpen)
        assertEquals("Focus draught ×2", draught.name)
    }

    @Test
    fun `someone with a relic can take it or their normal weapon, and nobody else is asked`() {
        fun weapon(member: BandMemberWithState): Slot? {
            val prepared = Household().prepare(listOf(member.memberId), emptyMap(), emptyList(), leaves, addIns, draughts, hasFireNext = false)
            return slotsFor(member, Household(), prepared, draughts, SkillTrees(emptyList(), emptyList()), emptyMap(), actions).find { it.title == "Weapon" }
        }
        val blade = read<List<Relic>>("relics").first { it.carriedBy == "warden" }
        assertNull(weapon(borin))
        val carrying = weapon(borin.copy(wonRelics = listOf(blade), relicId = blade.id))!!
        assertEquals("Barrow-blade", carrying.words)
        assertEquals(listOf("Normal weapon" to false, "Barrow-blade" to true), carrying.choices.map { it.name to it.isPicked })
        assertEquals("Normal weapon", weapon(borin.copy(wonRelics = listOf(blade)))!!.words)
    }

    @Test
    fun `the leaf for a good rest is only for a fight with a campfire after it, and isn't wasted`() {
        val galenas = leaves.leaves.single { it.id == "sweet_galenas" }
        val home = Household(pipes = mapOf(borin.memberId to galenas.id))
        fun pipe(hasFireNext: Boolean): Pair<Slot?, Boolean> {
            val prepared = home.prepare(listOf(borin.memberId), emptyMap(), listOf(LeafJar(1, galenas.id, 8, 0)), leaves, addIns, draughts, hasFireNext)
            val slots = slotsFor(borin, home, prepared, draughts, SkillTrees(emptyList(), emptyList()), mapOf(galenas to 8), actions)
            return slots.find { it.title == "Pipe" } to prepared.pipes.isNotEmpty()
        }
        assertEquals("Sweet Galenas" to true, pipe(hasFireNext = true).let { (slot, isSmoked) -> slot?.words to isSmoked })
        assertEquals(null to false, pipe(hasFireNext = false))
    }
}
