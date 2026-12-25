package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/** How a fight looks for the band as they are now. Each one has a color on the mission card. */
enum class Chance { DANGER, RISKY, POSSIBLE, GOOD, SURE }

/** Where each color starts, in percent, and what to say about being ready. From odds.json. The player never sees a number. */
@Serializable
data class OddsGuide(
    val riskyFrom: Int,
    val possibleFrom: Int,
    val goodFrom: Int,
    val sureFrom: Int,
    val readyWithin: Int,   // this close to the best they could do counts as ready
    val ready: String,
    val notReady: String
) {
    fun chance(now: Float): Chance {
        val percent = (now * 100).roundToInt()
        return when {
            percent >= sureFrom -> Chance.SURE
            percent >= goodFrom -> Chance.GOOD
            percent >= possibleFrom -> Chance.POSSIBLE
            percent >= riskyFrom -> Chance.RISKY
            else -> Chance.DANGER
        }
    }

    /** Tells a fight that could go better from one that's already as good as it gets. */
    fun readiness(now: Float, best: Float): String = if ((best - now) * 100 <= readyWithin) ready else notReady
}
