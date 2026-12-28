package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.CombatReport

/** Whether the fight was nearly lost, and what they did about it. Null when nothing happened. */
internal fun darkHourLine(report: CombatReport, nameOf: (String) -> String): String? {
    val answers = report.inspired.split(",").filter { it.isNotBlank() }
    val darkHours = when (report.darkHours) {
        0 -> return null
        1 -> "A Dark Hour came"
        else -> "${report.darkHours} Dark Hours came"
    }
    return if (answers.isEmpty()) "$darkHours, and nobody answered." else "$darkHours. The answer: ${namesTogether(answers.map(nameOf))}."
}
