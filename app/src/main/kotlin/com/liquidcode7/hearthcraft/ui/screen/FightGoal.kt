package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.engine.watchingMs
import com.liquidcode7.hearthcraft.ui.viewmodel.EncounterDetail

/** What the player calls this kind of fight. The battle guide explains each one. */
internal fun typeName(type: FightType): String = when (type) {
    FightType.DEFEAT -> "Defeat"
    FightType.HOLD -> "Hold"
    FightType.FEND_OFF -> "Fend off"
    FightType.UNTIL_DAWN -> "Until dawn"
}

/** How to win it, for reading before choosing the food. */
internal fun goalLine(stage: Stage): String = when (stage.objective) {
    FightType.DEFEAT -> "Bring it down before it overwhelms you." +
        if (stage.growthPctPerMin > 0f) " It gets more dangerous the longer it lasts." else ""
    FightType.HOLD -> "Still be standing when the time is up. They can't be beaten." + stage.guest?.let { " ${it.name} has to last until then too, and nobody can heal him." }.orEmpty()
    FightType.FEND_OFF -> "Hurt it enough before the time is up and it gives up. It hits very hard until then."
    FightType.UNTIL_DAWN -> "Last until the sun comes up, and have them hurt badly enough by then that they can't run from it."
}

/** The plain facts of a fight, one to a line. */
internal fun fightFacts(fight: EncounterDetail): List<Pair<String, String>> {
    val time = minutesAndSeconds(fight.stage.durationSec)
    val isHold = fight.stage.objective == FightType.HOLD
    val lastsAllNight = fight.stage.objective == FightType.UNTIL_DAWN
    return listOf(
        "Type" to typeName(fight.stage.objective),
        "Length" to if (isHold || lastsAllNight) time else "$time at most",
        "Enemy health" to if (isHold) "Can't be beaten" else readable(fight.stage.resolve.toFloat()),
        "Level" to "${fight.recLevel}",
        "Reward" to "${fight.rewardMoneyMin * fight.rewardMultiplier} to ${fight.rewardMoneyMax * fight.rewardMultiplier} gold"
    )
}

// Counted in the time the player watches, not the fight's own seconds.
internal fun minutesAndSeconds(fightSeconds: Int): String {
    val sec = (watchingMs(fightSeconds) / 1000).toInt()
    return if (sec >= 60) "${sec / 60}m ${sec % 60}s" else "${sec}s"
}
