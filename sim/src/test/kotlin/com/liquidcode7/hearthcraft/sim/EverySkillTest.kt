package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.SkillEffect
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** Every skill in the game does something in a real fight. One that never happened would be a wasted point. */
class EverySkillTest {
    private val data = GameData.load(File("../app/src/main/assets/data"))
    private val food = mapOf("warden" to "spiced_mutton_roast", "fighter" to "buttered_trout", "keeper" to "mushroom_supper", "captain" to "mushroom_supper").mapValues { Meal(it.value) }
    // These change something else, which counts it.
    private val notCounted = setOf(SkillEffect.OPENING_FOR_ALL, SkillEffect.HEALED_FOR_LONGER, SkillEffect.MORE_HEALTH, SkillEffect.MORE_MANA)

    @Test
    fun `every skill does something`() {
        val idle = data.skills.trees.flatMap { tree ->
            tree.colors.flatMap { color -> listOf(color.left, color.right).map { listOf(color.first) + it + listOfNotNull(color.last) } }.flatMap { side ->
                val fights = listOf("wolves" to 3, "wolf_master" to 7, "barrow_chamber" to 8).map { (name, level) ->
                    prepare(data, FightSetup("greycloaks_$name", level, food, skills = mapOf(tree.role to side.map { it.id }.toSet())))
                }
                val did = fights.flatMap { fight -> (1L..60L).map { EncounterEngine.resolve(fight.stage, fight.party, it, recordTicks = false).fromSkills } }
                    .flatMap { it.values }.flatMap { it.keys }.toSet()
                side.filter { it.effect !in did && it.effect !in notCounted }.map { "${tree.role} ${it.name}" }
            }
        }
        assertEquals(emptyList<String>(), idle.distinct())
    }
}
