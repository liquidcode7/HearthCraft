package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.model.Stage

/** Said before a cold fight, once the player knows what Warmth is. */
internal fun coldLine(stage: Stage): String? =
    if (stage.cold == 0) null else "The cold slows anyone without Warmth by ${stage.cold}%, fighting or healing."

/** Said after a cold fight. Null when everyone was warm. */
internal fun coldReport(report: CombatReport, coldPct: Int, nameOf: (String) -> String): String? {
    val names = report.coldIds.split(",").filter { it.isNotBlank() }.map(nameOf)
    if (names.isEmpty()) return null
    return "The cold got into ${namesTogether(names)}. It slowed everything they did by $coldPct%."
}

/** "Borin, Mira and Cael". */
internal fun namesTogether(names: List<String>): String =
    if (names.size < 2) names.joinToString() else "${names.dropLast(1).joinToString(", ")} and ${names.last()}"
