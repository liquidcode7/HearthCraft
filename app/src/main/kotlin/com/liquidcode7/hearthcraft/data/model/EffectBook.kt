package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.engine.Effect
import com.liquidcode7.hearthcraft.engine.EffectSource
import com.liquidcode7.hearthcraft.engine.SkillEffect
import kotlinx.serialization.Serializable

/** The words for a [com.liquidcode7.hearthcraft.engine.State], from effects.json. {} is where the amount goes. [steady] is for what they came with, which doesn't happen in the fight. */
@Serializable
data class StateWords(val id: String, val name: String, val text: String, val icon: String, val hurts: Boolean = false, val steady: Boolean = false)

// A chosen skill isn't news in a fight. These are, because they change what the player is watching.
private val SKILLS_WORTH_SEEING = setOf(SkillEffect.BLEEDING, SkillEffect.BLEEDING_GROWS, SkillEffect.RISEN_ARE_SAFE, SkillEffect.FALL_RALLIES)

/** An effect as the player sees it. One that [isSteady] is only shown to whoever taps for more. [hurts] is whether it's bad for whoever it's on, so what makes the enemy stronger doesn't hurt. [byRole] is whose [skill] it is. */
data class EffectInfo(
    val effect: Effect, val name: String, val text: String, val hurts: Boolean = false,
    val icon: String = "", val skill: Skill? = null, val byRole: String = "", val isSteady: Boolean = false
)

/** Finds the words for anything that can be on someone in a fight. Each kind already has its own somewhere. */
class EffectBook(
    private val states: List<StateWords>, private val skills: SkillTrees, private val leaves: List<Leaf>, private val inspirations: List<InspirationInfo>,
    private val extras: List<AddIn>
) {
    /** Null for one that's gone from the game, in an old recording. [roles] is everyone's, by id. */
    fun about(effect: Effect, roles: Map<String, String>, isOnEnemy: Boolean = false): EffectInfo? = when (effect.source) {
        EffectSource.STATE -> states.find { it.id == effect.id }?.let { EffectInfo(effect, it.name, it.text.replace("{}", "${effect.amount}%"), it.hurts, it.icon, isSteady = it.steady) }
        EffectSource.LEAF -> leaves.find { it.comfort?.name == effect.id }?.let { EffectInfo(effect, it.name, it.text, icon = "leaf", isSteady = effect.until == 0) }
        EffectSource.INSPIRATION -> inspirations.find { it.id == effect.id }?.let { EffectInfo(effect, it.name, it.text, icon = "inspired") }
        EffectSource.MEAL -> extras.find { it.skill?.name == effect.id }?.let { EffectInfo(effect, it.name, it.text, icon = "food", isSteady = true) }
        EffectSource.SKILL -> {
            val role = roles[effect.by].orEmpty()
            skills.of(role)?.skills?.findLast { it.effect.name == effect.id }?.let { EffectInfo(effect, it.name, it.words, hurts = isOnEnemy, skill = it, byRole = role, isSteady = it.effect !in SKILLS_WORTH_SEEING) }
        }
    }
}
