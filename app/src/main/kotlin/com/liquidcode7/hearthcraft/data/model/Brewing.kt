package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable
import kotlin.random.Random

private const val ALL = 100

/** The four choices in a cask. No flavor makes plain ale, which does nothing on tap, and then there's no malt to choose. */
@Serializable
data class Mix(val flavorId: String = "", val maltId: String = "", val brewId: String = "", val yeastId: String)

/** What ale on tap can help with. Never a fight, a wound or a rest (Wes, 30 December 2026). */
enum class TapPerk { GUESTS_PAY, CAREFUL_FASTER }

/** What an ale helps with. [does] has a # where the percent goes, [unit] is what uses it up, and [onTap] is how strong it is with each malt. */
@Serializable
data class Flavor(
    val id: String, val name: String, val ingredientId: String, val quantity: Int,
    val perk: TapPerk, val does: String, val unit: String, val onTap: Map<String, TapStrength>
)

/** [uses] is for Fine ale. Better ale lasts longer. */
@Serializable
data class TapStrength(val percent: Int, val uses: Int)

@Serializable
data class Malt(val id: String, val name: String, val about: String)

@Serializable
data class BrewWay(val id: String, val name: String, val about: String, val timePercent: Int = ALL, val gradesLower: Int = 0)

/** One exact mix that people in [landId] still talk about. Which one it is differs from game to game. */
@Serializable
data class FamousAle(val name: String, val landId: String, val who: String, val story: String, val reward: String, val orderTimes: Int, val hints: List<AleHint>)

/** Heard at the bar once there are [afterAles] in the brewing book. [says] has a line for each choice it could be about. */
@Serializable
data class AleHint(val afterAles: Int, val says: Map<String, String>)

/** Ale kept for the tap. It only runs out by being used. */
@Serializable
data class Keg(val mix: Mix, val grade: Grade, val left: Int)

/** A line in the brewing book. The jug says how close it was from [jugAt] on. */
@Serializable
data class Brewed(val mix: Mix, val landId: String, val jugAt: Long)

const val CHOICES_IN_A_MIX = 4

private fun Mix.choices(): List<String> = listOf(flavorId, maltId, brewId, yeastId)

/**
 * The famous mix in this game. It's saved with their first cask, so an update that adds a flavor can't change it.
 * It's never made with the yeast everyone starts with.
 */
fun Ale.famousMix(home: Household): Mix = home.famousAle?.let(::asMadeNow) ?: Random(home.growth?.seed ?: 0).let { luck ->
    Mix(
        flavors.random(luck).id, malts.random(luck).id, brews.random(luck).id,
        yeasts.filter { it.landId == famous.landId && !it.isFromStart && it.sameAs.isEmpty() }.random(luck).id
    )
}

/** The same mix, with the yeast that took the place of one that's only in old saves. */
private fun Ale.asMadeNow(mix: Mix): Mix = mix.copy(yeastId = yeasts.find { it.id == mix.yeastId }?.sameAs?.ifEmpty { null } ?: mix.yeastId)

private fun Ale.isTheMix(mix: Mix, home: Household): Boolean = asMadeNow(mix) == famousMix(home)

/** How many of the four choices are the famous ale's. */
fun Ale.choicesRight(mix: Mix, home: Household): Int = asMadeNow(mix).choices().zip(famousMix(home).choices()).count { (one, right) -> one == right }

fun Ale.isFamous(mix: Mix, home: Household): Boolean = home.landId == famous.landId && isTheMix(mix, home)

/** Whether a jug of the famous ale has been tasted. */
fun Ale.hasFoundFamous(home: Household, now: Long): Boolean = home.aleBook.any { it.landId == famous.landId && it.jugAt <= now && isTheMix(it.mix, home) }

/** What they've heard about it at the bar so far. */
fun Ale.hintsHeard(home: Household, now: Long): List<String> {
    if (home.landId != famous.landId || hasFoundFamous(home, now)) return emptyList()
    val brewed = home.aleBook.count { it.landId == famous.landId }
    val answer = famousMix(home).choices()
    return famous.hints.filter { brewed >= it.afterAles }.mapNotNull { hint -> answer.firstNotNullOfOrNull { hint.says[it] } }
}

/** Writes a new cask down, once for each mix in each land. */
fun Household.writtenDown(ale: Ale, mix: Mix, now: Long): Household {
    val isKnown = aleBook.any { it.mix == mix && it.landId == landId }
    val line = Brewed(mix, landId, now + ale.jugHours * HOUR_MS)
    return copy(famousAle = ale.famousMix(this), aleBook = if (isKnown) aleBook else aleBook + line)
}

fun Ale.flavorOf(mix: Mix): Flavor? = flavors.find { it.id == mix.flavorId }

fun Ale.strengthOf(mix: Mix): TapStrength? = flavorOf(mix)?.onTap?.get(mix.maltId)

/** What a cask takes, by the ingredient. Water is free. */
fun Ale.goesIn(mix: Mix): Map<String, Int> = mapOf(ingredientId to quantity) + listOfNotNull(flavorOf(mix)?.let { it.ingredientId to it.quantity })

/** Whether every choice is one that can be made. Plain ale has no malt to choose. */
fun Ale.isReal(mix: Mix): Boolean = brews.any { it.id == mix.brewId } && if (mix.flavorId.isEmpty()) mix.maltId.isEmpty() else strengthOf(mix) != null

/** How many times a cask helps before it's empty. */
fun Ale.usesOf(mix: Mix, age: AleAge): Int = (strengthOf(mix)?.uses ?: 0) * age.tapPercent / ALL

/** What's on tap does for this, in percent. 0 when it's something else, or there's nothing on. */
fun Ale.tapPercent(home: Household, perk: TapPerk): Int =
    home.tap?.takeIf { flavorOf(it.mix)?.perk == perk }?.let { strengthOf(it.mix) }?.percent ?: 0

/** One use gone, if what's on tap is for this. An empty one comes off. */
fun Household.tapUsed(ale: Ale, perk: TapPerk): Household {
    val on = tap ?: return this
    if (ale.tapPercent(this, perk) == 0) return this
    return copy(tap = on.copy(left = on.left - 1).takeIf { it.left > 0 })
}

/** Keeps [keg] for later, or puts it straight on if nothing is. The same ale goes in with what's left of it. */
fun Household.keeping(keg: Keg): Household {
    val on = tap
    return when {
        keg.left <= 0 -> this
        on == null -> copy(tap = keg)
        on.isLike(keg) -> copy(tap = on.copy(left = on.left + keg.left))
        kegs.any { it.isLike(keg) } -> copy(kegs = kegs.map { if (it.isLike(keg)) it.copy(left = it.left + keg.left) else it })
        else -> copy(kegs = kegs + keg)
    }
}

private fun Keg.isLike(other: Keg): Boolean = mix == other.mix && grade == other.grade

/** Changes what's on tap. The rest of the old one is kept. */
fun Household.tapping(keg: Keg): Household {
    if (keg !in kegs) return this
    return copy(tap = keg, kegs = kegs - keg + listOfNotNull(tap))
}

/** What kind of ale it is: "Pale apple ale". */
fun Ale.kindOf(mix: Mix): String {
    val flavor = flavorOf(mix) ?: return "Plain ale"
    return "${malts.first { it.id == mix.maltId }.name} ${flavor.name.lowercase()} ale"
}

/** What to call it. The famous one gets its own name once its jug has been tasted. */
fun Ale.nameOf(mix: Mix, home: Household, now: Long): String =
    if (hasFoundFamous(home, now) && isTheMix(mix, home)) famous.name else kindOf(mix)

/** What it does on tap, or null for plain ale. */
fun Ale.doesOnTap(mix: Mix): String? {
    val percent = strengthOf(mix)?.percent ?: return null
    return flavorOf(mix)?.does?.replace("#", "$percent%")
}

/** "8 guests", or null for plain ale. */
fun Ale.usesInWords(mix: Mix, left: Int): String? = flavorOf(mix)?.let { if (left == 1) "1 ${it.unit}" else "$left ${it.unit}s" }
