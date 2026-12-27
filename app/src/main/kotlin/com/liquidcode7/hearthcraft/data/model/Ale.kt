package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.serialization.Serializable

/** The rules of the one cask, from ale.json. The longer it's left, the more the Pony pays. */
@Serializable
data class Ale(
    val ingredientId: String,
    val quantity: Int,
    val cellarPrice: Int,
    val barrelsPrice: Int,
    val firstCaskTimes: Int,    // the Pony is desperate for the first one, so it pays this many times the price
    val ages: List<AleAge>
)

@Serializable
data class AleAge(val name: String, val hours: Int, val gold: Int, val needsBarrels: Boolean = false)

/** How far the player has come with ale. Each step opens the next. */
enum class AleStep { PONY_HAS_ALE, PONY_IS_DRY, HAS_RECIPE, HAS_CELLAR, SUPPLIES_PONY }

/** The Pony runs dry once there's a second hearth. After that, the save remembers how far they've come. */
val PlayerState.aleStep: AleStep get() = when {
    aleProgress > 0 -> AleStep.entries[aleProgress]
    hasSecondFire   -> AleStep.PONY_IS_DRY
    else            -> AleStep.PONY_HAS_ALE
}

/** The same ale, with only the ages it can reach in the barrels they have. */
fun Ale.agedIn(goodBarrels: Boolean): Ale = if (goodBarrels) this else copy(ages = ages.filterNot { it.needsBarrels })

/** How old the cask is by now, or null while it isn't fit to drink. */
fun Ale.ageOf(filledAt: Long, now: Long): AleAge? = ages.lastOrNull { now >= filledAt + it.hours * HOUR_MS }

/** What it turns into next, or null when it's worth all it ever will be. */
fun Ale.nextAge(filledAt: Long, now: Long): AleAge? = ages.firstOrNull { now < filledAt + it.hours * HOUR_MS }
