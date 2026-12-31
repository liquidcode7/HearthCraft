package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.pairsOf
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.inspirationName
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES
import com.liquidcode7.hearthcraft.data.model.Stage

// The design's targets with Fine food: the right plan wins about 70%, a wrong one under 25%.
private const val GOOD_PLAN_PCT = 70f
private const val BAD_PLAN_PCT = 25f
private const val WORST_PLANS_SHOWN = 3  // enough to see what goes wrong

private fun pct(value: Float) = "%.1f%%".format(value)
private fun clock(sec: Int) = "%d:%02d".format(sec / 60, sec % 60)
private fun number(value: Float) = value.toString().removeSuffix(".0")

private fun goalLine(stage: Stage) = when (stage.objective) {
    FightType.DEFEAT -> "Defeat it. It has ${stage.durationSec / 60} minutes of fight in it, and ${stage.resolve} health."
    FightType.HOLD -> "Hold out for ${clock(stage.durationSec)}. It can't be beaten."
    FightType.FEND_OFF -> "Fend it off. It gives up at ${number(stage.breaksAtPct)}% of its ${stage.resolve} health."
    FightType.UNTIL_DAWN -> "Last ${clock(stage.durationSec)}, and have it at ${number(stage.breaksAtPct)}% of its ${stage.resolve} health or less by then."
}

private fun enemyLine(stage: Stage) =
    "Enemy: drain ${number(stage.drain)}, hits ${number(stage.spike)} about every " +
        "${stage.spikeIntervalSec}s, armor ${number(stage.physMitPct)}%" +
        (if (stage.growthPctPerMin > 0f) ", growing ${number(stage.growthPctPerMin)}% a minute" else "") +
        (if (stage.charge > 0f) ", charging everyone for ${number(stage.charge)} at ${clock(stage.chargeAtSec)}" + (if (stage.chargeEverySec > 0) " and every ${stage.chargeEverySec}s after" else "") else "") +
        (if (stage.cold > 0) ", cold ${stage.cold}%" else "") +
        (if (stage.poison > 0f) ", poison ${number(stage.poison)} a blow, spreading ${number(stage.poisonSpreadsPct)}% a second" else "") +
        (if (stage.dread > 0) ", dread ${stage.dread}% and ${number(stage.dreadPerBlow)} more a blow" else "") + stage.guest?.let { ", beside ${it.name} with ${number(it.health)} health" }.orEmpty() +
        (if (stage.takesBlood > 0f) ", gets back ${number(stage.takesBlood)} for each point a blow takes, or loses ${number(stage.badBloodCosts)} if the blood is bad" else "")

/** The changed numbers, written the way encounters.json has them. */
fun changesForDataFile(changes: EnemyChanges): String = listOfNotNull(
    changes.resolve?.let { "\"resolve\": $it" },
    changes.drain?.let { "\"drain\": ${number(it)}" },
    changes.spike?.let { "\"spike\": ${number(it)}" },
    changes.spikeIntervalSec?.let { "\"spikeIntervalSec\": $it" },
    changes.physMitPct?.let { "\"physMitPct\": ${number(it)}" },
    changes.growthPctPerMin?.let { "\"growthPctPerMin\": ${number(it)}" },
    changes.breaksAtPct?.let { "\"breaksAtPct\": ${number(it)}" },
    changes.durationSec?.let { "\"durationSec\": $it" },
    changes.cold?.let { "\"cold\": $it" },
    changes.poison?.let { "\"poison\": ${number(it)}" },
    changes.takesBlood?.let { "\"takesBlood\": ${number(it)}" },
    changes.poisonSpreadsPct?.let { "\"poisonSpreadsPct\": ${number(it)}" },
    changes.charge?.let { "\"charge\": ${number(it)}" },
    changes.chargeAtSec?.let { "\"chargeAtSec\": $it" },
    changes.chargeEverySec?.let { "\"chargeEverySec\": $it" }
).joinToString(", ")

private fun header(data: GameData, setup: FightSetup): List<String> {
    val fight = findFight(data, setup.fightId)
    val changes = changesForDataFile(setup.changes)
    return listOfNotNull(
        "${fight.name}, level ${setup.level}, ${setup.fighterBuild} Fighter" +
            (if (setup.potency.isNotEmpty()) ", potency for the ${setup.potency.entries.joinToString { "${it.key} (${number(it.value)})" }}" else "") +
            (if (setup.hope.isNotEmpty()) ", hope for the ${setup.hope.keys.joinToString(" and ")}" else "") +
            (if (setup.badBlood.isNotEmpty()) ", bad blood for the ${setup.badBlood.keys.joinToString(" and ")}" else "") +
            (if (setup.warmth.isNotEmpty()) ", Warmth for the ${setup.warmth.entries.joinToString { "${it.key} (${it.value.displayName})" }}" else "") +
            setup.relics.entries.joinToString("") { (role, relic) -> ", the ${data.relics.first { it.id == relic }.name} for the $role" } +
            (if (setup.missing.isNotEmpty()) ", without the ${setup.missing.joinToString(" and ")}" else ""),
        goalLine(prepare(data, setup).stage),
        enemyLine(prepare(data, setup).stage),
        if (changes.isEmpty()) null else "Changed from the data file: $changes"
    )
}

private fun mealName(data: GameData, meal: Meal?): String =
    if (meal == null) "hungry" else "${(data.recipes + pairsOf(data.recipes)).first { it.id == meal.dish }.name} (${meal.grade.displayName})"

fun fightText(data: GameData, setup: FightSetup, summary: Summary, seed: Int): String = buildString {
    fun share(count: Int) = pct(100f * count / summary.fights)
    header(data, setup).forEach(::appendLine)
    appendLine()
    appendLine(
        "Won ${pct(summary.winPct)} (give or take ${"%.1f".format(luckMargin(summary.winPct, summary.fights))}), " +
            "stalemate ${share(summary.stalemates)}, lost ${share(summary.defeats)}. ${summary.fights} fights from seed $seed."
    )
    summary.avgWinSec?.let { appendLine("A win takes ${clock(it)} on average.") }
    summary.avgHealthLeftPct?.let { appendLine("When it isn't won, ${pct(it)} of the enemy is left.") }
    appendLine()
    appendLine("%-9s %-34s %8s %8s %7s %9s".format("", "ate", "damage", "healing", "wounds", "grievous"))
    for (m in summary.members) {
        appendLine(
            "%-9s %-34s %8d %8d %7.1f %9s".format(
                m.role, mealName(data, setup.food[m.role]), m.avgDamage, m.avgHealing, m.avgWounds, pct(m.grievousPct)
            )
        )
    }
    appendLine()
    appendLine("Dark Hours in ${pct(summary.darkHourPct)} of fights, answered in ${pct(summary.answeredPct)}." +
        (summary.wonAfterAnswerPct?.let { " Those were won ${pct(it)} of the time." } ?: ""))
    val inspired = summary.inspirationPct.entries.joinToString { (id, share) -> "${inspirationName(data.inspirations, id, setup.fighterBuild)} in ${pct(share)}" }
    append("Inspirations: ${inspired.ifEmpty { "none" }}")
}

fun gridText(data: GameData, setup: FightSetup, plans: List<PlanResult>, grade: Grade, top: Int, seed: Int): String {
    val choices = gridChoices(data, setup.fightId)
    val labels = choices.associate { it.dishes.first() to it.label }
    val width = maxOf(8, labels.values.maxOf { it.length }) + 2
    val roles = plans.first().food.keys
    fun row(plan: PlanResult) =
        "%7s  %7s  ".format(pct(plan.summary.winPct), pct(100f * plan.summary.stalemates / plan.summary.fights)) +
            roles.joinToString("") { labels.getValue(plan.food.getValue(it).dish).padEnd(width) }
    val fights = plans.first().summary.fights
    val worst = plans.drop(top).takeLast(WORST_PLANS_SHOWN)
    return buildString {
        header(data, setup).forEach(::appendLine)
        appendLine(
            "${plans.size} plans, dishes cooked ${grade.displayName}, $fights fights each from seed $seed. " +
                "Expect up to about ${"%.0f".format(luckMargin(50f, fights))} points of luck in each win rate."
        )
        appendLine()
        choices.forEach { appendLine("${it.label}: ${it.dishes.joinToString()}") }
        appendLine()
        appendLine(
            "${plans.count { it.summary.winPct >= GOOD_PLAN_PCT }} plans win ${GOOD_PLAN_PCT.toInt()}% or more. " +
                "${plans.count { it.summary.winPct < BAD_PLAN_PCT }} win under ${BAD_PLAN_PCT.toInt()}%."
        )
        appendLine()
        appendLine("%7s  %7s  ".format("won", "stale") + roles.joinToString("") { it.padEnd(width) })
        plans.take(top).forEach { appendLine(row(it)) }
        if (worst.isNotEmpty()) appendLine("    ...")
        worst.forEach { appendLine(row(it)) }
    }.trimEnd()
}

fun listText(data: GameData): String {
    val fights = data.fights.map { "%-28s level %-3d %s".format(it.id, it.recLevel, it.name) }
    val dishes = data.recipes.filter { it.recipeClass == "food" }.map {
        val effect = it.boosts.joinToString(", ") { stat -> STAT_NAMES[stat] ?: stat }.ifEmpty { "no stat bonus" }
        "%-28s %-18s %s".format(it.id, effect, it.name)
    }
    return (listOf("FIGHTS") + fights + "" + "DISHES" + dishes).joinToString("\n")
}
