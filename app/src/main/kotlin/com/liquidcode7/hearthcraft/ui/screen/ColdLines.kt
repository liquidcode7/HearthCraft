package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.CombatReport

/** Said after a cold fight. Null when everyone was warm. */
internal fun coldReport(report: CombatReport, coldPct: Int, nameOf: (String) -> String): String? {
    val names = report.coldIds.split(",").filter { it.isNotBlank() }.map(nameOf)
    if (names.isEmpty()) return null
    return "The cold got into ${namesTogether(names)}. It slowed everything they did by $coldPct%."
}

/** "Borin, Mira and Cael". */
internal fun namesTogether(names: List<String>): String =
    if (names.size < 2) names.joinToString() else "${names.dropLast(1).joinToString(", ")} and ${names.last()}"
