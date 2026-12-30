package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.db.FightDetail
import com.liquidcode7.hearthcraft.data.db.detail
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import com.liquidcode7.hearthcraft.engine.SkillEffect
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import kotlin.math.roundToInt

/** The skills each of them had and the two extras in their meal, and what each one did. [damage] and [healing] are what the whole company did, to show how much of it a skill was. */
@Composable
internal fun SkillReport(detail: FightDetail, members: List<BandMemberWithState>, trees: SkillTrees, extras: List<AddIn>, canBleed: Boolean, damage: Float, healing: Float) {
    members.forEach { member ->
        val chosen = detail.skills[member.memberId].orEmpty()
        val skills = trees.of(member.role)?.skills.orEmpty().filter { it.id in chosen }
        val mix = extras.find { it.id == detail.inMeals[member.memberId] }
        if (skills.isEmpty() && mix == null) return@forEach
        // Two skills can share an effect, and then only the better one did anything.
        val counted = skills.associate { it.effect to it.id }
        Column {
            if (skills.isNotEmpty()) Text("${firstName(member.name)}'s skills", style = MaterialTheme.typography.titleSmall)
            skills.forEach { skill ->
                val amount = detail.fromSkills[member.memberId]?.get(skill.effect) ?: 0f
                val did = if (counted[skill.effect] == skill.id) skillWords(skill.effect, amount, canBleed) else "counted in the better one"
                WhatItDid(skill.name, skill.words, did, shareWords(did, amount, damage, healing), if (amount > 0f) skillColor(trees.of(member.role)!!, skill) else Sage)
            }
            if (mix != null) {
                val amount = detail.fromMeals[member.memberId]?.get(mix.skill) ?: 0f
                val did = skillWords(mix.skill!!, amount, canBleed)
                Text("${firstName(member.name)}'s meal", style = MaterialTheme.typography.titleSmall, modifier = if (skills.isEmpty()) Modifier else Modifier.padding(top = 12.dp))
                WhatItDid(mix.name, mix.text, did, shareWords(did, amount, damage, healing), if (amount > 0f) Brass else Sage)
            }
        }
    }
}

@Composable
private fun WhatItDid(name: String, words: String, did: String, share: String?, color: Color) {
    Row(modifier = Modifier.padding(top = 8.dp)) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(name, style = MaterialTheme.typography.bodyMedium)
            Text(words, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(did, style = MaterialTheme.typography.labelLarge, color = color)
            if (share != null) Text(share, style = MaterialTheme.typography.bodySmall, color = Sage)
        }
    }
}

/** How much of the company's damage or healing a skill was. Null when it did neither, because there's nothing to compare it with. */
internal fun shareWords(did: String, amount: Float, damage: Float, healing: Float): String? {
    val (whole, what) = if (did.endsWith(" damage")) damage to "damage" else if (did.endsWith(" healing")) healing to "healing" else return null
    if (amount <= 0f || whole <= 0f) return null
    val percent = (amount / whole * 100).roundToInt()
    return "${if (percent == 0) "under 1" else "$percent"}% of all the $what"
}

/** What a skill did in a fight. */
internal fun skillWords(effect: SkillEffect, amount: Float, canBleed: Boolean): String = when (effect) {
    SkillEffect.BLEEDING, SkillEffect.BLEEDING_GROWS -> if (canBleed) "+${readable(amount)} damage" else "it can't bleed"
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
