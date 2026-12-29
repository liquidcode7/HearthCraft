package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.FightDetail

/** Who the poison brought down, and who healed it away, most first. Empty for a fight without any. */
internal fun poisonReport(detail: FightDetail, nameOf: (String) -> String): List<String> {
    val fell = detail.fellToPoison.entries.sortedByDescending { it.value }
        .map { (id, times) -> nameOf(id) + when (times) { 1 -> ""; 2 -> " twice"; else -> " $times times" } }
    val cleared = detail.poisonCleared.entries.filter { it.value >= 1f }.sortedByDescending { it.value }
        .map { (id, amount) -> "${nameOf(id)} healed away ${readable(amount)}" }
    return listOfNotNull(
        if (fell.isEmpty()) null else "Poison brought down ${namesTogether(fell)}.",
        if (cleared.isEmpty()) null else "Poison: ${cleared.joinToString(", ")}."
    )
}
