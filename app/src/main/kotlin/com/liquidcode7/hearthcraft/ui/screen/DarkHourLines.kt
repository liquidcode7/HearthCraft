package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.engine.Inspiration

/** Whether the fight was nearly lost, and what they did about it. Null when nothing happened. */
internal fun darkHourLine(report: CombatReport, nameOf: (String) -> String): String? {
    val (lightning, answers) = report.inspired.split(",").filter { it.isNotBlank() }.partition { it == Inspiration.LIGHTNING.id }
    val darkHours = when (report.darkHours) {
        0 -> null
        1 -> "A Dark Hour came"
        else -> "${report.darkHours} Dark Hours came"
    }
    return listOfNotNull(
        darkHours?.let { if (answers.isEmpty()) "$it, and nobody answered." else "$it. The answer: ${namesTogether(answers.map(nameOf))}." },
        lightning.firstOrNull()?.let { "Near the end: ${nameOf(it)}." }
    ).joinToString(" ").ifEmpty { null }
}
