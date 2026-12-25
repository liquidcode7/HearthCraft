package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.engine.watchingMs

/** What kind of fight it is and how to win it, for reading before choosing the food. */
internal fun goalLine(stage: Stage): String = when (stage.objective) {
    FightType.DEFEAT -> "Defeat: bring it down before it overwhelms you." +
        if (stage.growthPctPerMin > 0f) " It gets more dangerous the longer it lasts." else ""
    FightType.HOLD -> "Hold: be standing when ${minutesAndSeconds(stage.durationSec)} is up. It can't be beaten."
    FightType.FEND_OFF -> "Fend off: hurt it enough within ${minutesAndSeconds(stage.durationSec)} and it gives up. It hits very hard until then."
}

// Counted in the time the player watches, not the fight's own seconds.
internal fun minutesAndSeconds(fightSeconds: Int): String {
    val sec = (watchingMs(fightSeconds) / 1000).toInt()
    return if (sec >= 60) "${sec / 60}m ${sec % 60}s" else "${sec}s"
}
