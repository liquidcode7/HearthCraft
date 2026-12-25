package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Stage

// The design's targets with Fine food: the right plan wins about 70%, a wrong one under 25%.
private const val GOOD_PLAN_PCT = 70f
private const val BAD_PLAN_PCT = 25f
private const val WORST_PLANS_SHOWN = 3  // enough to see what goes wrong

private fun pct(value: Float) = "%.1f%%".format(value)
private fun clock(sec: Int) = "%d:%02d".format(sec / 60, sec % 60)
private fun number(value: Float) = value.toString().removeSuffix(".0")

private fun enemyLine(stage: Stage) =
    "Enemy: health ${stage.resolve}, drain ${number(stage.drain)}, hits ${number(stage.spike)} about every " +
        "${stage.spikeIntervalSec}s, armor ${number(stage.physMitPct)}%, ${stage.durationSec / 60} minutes"

/** The changed numbers, written the way encounters.json has them. */
fun changesForDataFile(changes: EnemyChanges): String = listOfNotNull(
    changes.resolve?.let { "\"resolve\": $it" },
    changes.drain?.let { "\"drain\": ${number(it)}" },
    changes.spike?.let { "\"spike\": ${number(it)}" },
    changes.spikeIntervalSec?.let { "\"spikeIntervalSec\": $it" },
    changes.physMitPct?.let { "\"physMitPct\": ${number(it)}" }
).joinToString(", ")

private fun header(data: GameData, setup: FightSetup): List<String> {
    val fight = findFight(data, setup.fightId)
    val changes = changesForDataFile(setup.changes)
    return listOfNotNull(
        "${fight.name}, level ${setup.level}, ${setup.fighterBuild} Fighter" +
            (if (setup.potency > 0) ", potency ${number(setup.potency)}" else "") +
            (if (setup.missing.isNotEmpty()) ", without the ${setup.missing.joinToString(" and ")}" else ""),
        enemyLine(prepare(data, setup).stage),
        if (changes.isEmpty()) null else "Changed from the data file: $changes"
    )
}

private fun mealName(data: GameData, meal: Meal?): String =
    if (meal == null) "hungry" else "${data.recipes.first { it.id == meal.dish }.name} (${meal.grade.displayName})"

private val INSPIRATION_NAMES = mapOf(
    "horn" to "Horn of Gondor", "dawn" to "Red Dawn", "blackArrow" to "Black Arrow", "grace" to "Grace"
)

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
    val inspired = summary.inspirationPct.entries.joinToString { (id, share) -> "${INSPIRATION_NAMES[id] ?: id} in ${pct(share)}" }
    append("Inspirations: ${inspired.ifEmpty { "none" }}")
}

fun gridText(data: GameData, setup: FightSetup, plans: List<PlanResult>, tier: Int, grade: Grade, top: Int, seed: Int): String {
    val choices = gridChoices(data, findFight(data, setup.fightId).bandId, tier)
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
            "${plans.size} plans, tier $tier dishes cooked ${grade.displayName}, $fights fights each from seed $seed. " +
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
        val second = if (it.secondaryStat != null) ", ${it.secondaryStat} +${it.secondaryBoost}" else ""
        val effect = if (it.primaryStat == null) "no stat bonus" else "${it.primaryStat} %+d".format(it.primaryBoost) + second
        "%-28s tier %-3d  %-18s %s".format(it.id, it.tier, effect, it.name)
    }
    return (listOf("FIGHTS") + fights + "" + "DISHES" + dishes).joinToString("\n")
}
