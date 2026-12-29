package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.db.FightDetail
import com.liquidcode7.hearthcraft.data.db.detail
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import com.liquidcode7.hearthcraft.engine.SkillEffect
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import kotlin.math.roundToInt

/** The skills each of them had, and what each one did. Not there when nobody had any. */
@Composable
internal fun SkillReport(detail: FightDetail, members: List<BandMemberWithState>, trees: SkillTrees, isEnemyDead: Boolean) {
    members.forEach { member ->
        val chosen = detail.skills[member.memberId].orEmpty()
        val skills = trees.of(member.role)?.skills.orEmpty().filter { it.id in chosen }
        if (skills.isEmpty()) return@forEach
        // Two skills can share an effect, and then only the better one did anything.
        val counted = skills.associate { it.effect to it.id }
        Column {
            Text("${firstName(member.name)}'s skills", style = MaterialTheme.typography.titleSmall)
            skills.forEach { skill ->
                val did = if (counted[skill.effect] == skill.id) skillWords(skill.effect, detail.fromSkills[member.memberId]?.get(skill.effect) ?: 0f, isEnemyDead) else ""
                Row {
                    Text(skill.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(did, style = MaterialTheme.typography.labelLarge, color = if (did.startsWith("+")) skillColor(trees.of(member.role)!!, skill) else Sage)
                }
            }
        }
    }
}

/** What a skill did in a fight. */
internal fun skillWords(effect: SkillEffect, amount: Float, isEnemyDead: Boolean): String = when (effect) {
    SkillEffect.BLEEDING, SkillEffect.BLEEDING_GROWS -> if (isEnemyDead) "the dead don't bleed" else "+${readable(amount)} damage"
    SkillEffect.HITS_HARDER, SkillEffect.LUCK_FOLLOWS, SkillEffect.ANSWERS_DODGE, SkillEffect.OPENING, SkillEffect.ENEMY_TAKES_MORE,
    SkillEffect.HARDER_WHILE_WELL, SkillEffect.ANSWERS_HIT, SkillEffect.HARDER_WITH_MANA, SkillEffect.HEALS_AND_FIGHTS,
    SkillEffect.HARDER_ONCE_FALLEN, SkillEffect.HARDER_AFTER_HEAL, SkillEffect.RALLIES, SkillEffect.HEALED_HIT_HARDER,
    SkillEffect.HEALING_WEAKENS, SkillEffect.LIFTS, SkillEffect.FALL_RALLIES,
    SkillEffect.HARDER_NEAR_END, SkillEffect.HARDER_EACH_HIT, SkillEffect.LUCK_PASSES, SkillEffect.LIFTS_GROW -> "+${readable(amount)} damage"
    SkillEffect.GUARDING_HEALS, SkillEffect.HEALS_STRONGER, SkillEffect.HEALS_THE_WORST, SkillEffect.HEALS_WITHOUT_MANA, SkillEffect.HEALS_TWO,
    SkillEffect.BLOWS_HEAL, SkillEffect.MENDS, SkillEffect.HEALS_OFTEN, SkillEffect.LUCK_HEALS_ALL, SkillEffect.HEALS_SHARED -> "+${readable(amount)} healing"
    SkillEffect.TAKES_LESS, SkillEffect.GROWS_SLOWER, SkillEffect.BLOWS_HURT_LESS, SkillEffect.HEALED_ARE_SHIELDED, SkillEffect.WEARS_LESS,
    SkillEffect.SHELTERS, SkillEffect.ENEMY_HITS_SOFTER, SkillEffect.BLUNTS, SkillEffect.HEALING_DAZZLES -> "${readable(amount)} damage kept off"
    SkillEffect.LUCKIER -> counted(amount, "lucky blow")
    SkillEffect.DODGES -> counted(amount, "dodge")
    SkillEffect.FREES -> counted(amount, "friend") + " freed"
    SkillEffect.GUARDS_ANYONE -> counted(amount, "friend") + " saved"
    SkillEffect.MORE_GUARDS -> counted(amount, "more time")
    SkillEffect.BLOWS_GIVE_MANA -> "+${readable(amount)} mana"
    SkillEffect.MORE_RESCUES -> if (amount > 0f) "got up one more" else "not needed"
    SkillEffect.DRAWS_BLOWS -> counted(amount, "blow") + " drawn"
    SkillEffect.RISEN_ARE_SAFE -> counted(amount, "blow") + " stopped"
    SkillEffect.STRIKES_LESS -> counted(amount, "blow") + " fewer"
    SkillEffect.GETS_UP -> if (amount > 0f) "got up" else "not needed"
    SkillEffect.INSPIRED, SkillEffect.INSPIRES_ALL -> if (amount > 0f) "it came" else "it didn't come"
    SkillEffect.OPENING_FOR_ALL -> "counted in the opening"
    SkillEffect.HEALED_FOR_LONGER -> "counted in the skill before it"
    SkillEffect.MORE_HEALTH -> "all fight long"
    SkillEffect.MORE_MANA -> "from the start"
}

/** "3 dodges" */
private fun counted(amount: Float, what: String): String = amount.roundToInt().let { "$it $what${if (it == 1) "" else "s"}" }

/** What the cold and the dead cost them, and how near they came. [type] is null for a fight that's gone from the game. */
internal fun costLines(report: CombatReport, type: FightType?): List<String> {
    val detail = report.detail
    val isHold = type == FightType.HOLD         // nothing to kill, so damage is worth nothing
    val left = when {
        report.outcome != "DEFEAT" || type == null -> null
        isHold -> "There were ${minutesAndSeconds(report.durationSec - report.endedAtSec)} left to hold."
        else -> "The enemy had ${percentOf(report.resolveRemainingFraction)} of its health left."
    }
    val lost = listOfNotNull(
        detail.damageLostToCold.takeIf { it >= 1f && !isHold }?.let { "${readable(it)} damage" },
        detail.healingLostToCold.takeIf { it >= 1f }?.let { "${readable(it)} healing" }
    )
    val cold = if (lost.isEmpty()) null else "The cold cost them ${lost.joinToString(" and ")}."
    val steel = detail.damageLostToSteel.takeIf { it >= 1f && !isHold }?.let { "Steel does little to the dead. It cost them ${readable(it)} damage." }
    return listOfNotNull(left, cold, steel)
}

/** Null when the Keeper wasn't there. */
internal fun manaLine(detail: FightDetail, keeper: String): String? = detail.manaLeft?.let { "$keeper had ${percentOf(it)} of his mana left." }

internal fun percentOf(share: Float): String = "${(share * 100).roundToInt()}%"
