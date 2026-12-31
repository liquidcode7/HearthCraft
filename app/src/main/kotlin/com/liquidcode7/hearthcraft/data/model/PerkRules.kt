package com.liquidcode7.hearthcraft.data.model

import kotlin.random.Random

// How the player's skills change each set of rules. Every one of these gives the same rules back when there are no points in anything.

private const val SURE = 100
private const val HONEY = "honey"
private const val DARK_HONEY = "dark_honey"

private fun Int.quicker(percent: Int): Int = this * (SURE - percent) / SURE

fun Land.with(perks: Perks): Land = copy(
    minutesPerStop = perks.or(Perk.NEW_PLACE_MINUTES, minutesPerStop),
    quickestStop = perks.or(Perk.QUICKEST_STOP, quickestStop),
    tripsPerMinuteSaved = perks.or(Perk.TRIPS_TO_LEARN, tripsPerMinuteSaved),
    roadMinutes = if (roadMinutes == 0) 0 else perks.or(Perk.ROAD_MINUTES, roadMinutes),
    addInChance = perks.or(Perk.ADD_IN_CHANCE, addInChance),
    clippingChance = clippingChance + perks[Perk.CLIPPINGS],
    clippingMostChance = clippingMostChance + perks[Perk.CLIPPINGS],
    perks = perks
)

fun Garden.with(perks: Perks): Garden = copy(
    minutesToGrow = minutesToGrow.quicker(perks[Perk.GROWS_FASTER]),
    minutesAfterAnotherCrop = minutesAfterAnotherCrop.quicker(perks[Perk.GROWS_FASTER]),
    hedgeHours = perks.or(Perk.HEDGE_HOURS, hedgeHours),
    hedge = HEDGEROW.mapValues { perks[it.value] }.filterValues { it > 0 },
    comesAgainChance = perks[Perk.COMES_AGAIN],
    basketsADay = perks[Perk.BASKETS]
)

fun PipeWeed.with(perks: Perks): PipeWeed = copy(
    minutesToGrow = perks.or(Perk.LEAF_MINUTES, minutesToGrow),
    jars = perks.or(Perk.JARS, jars),
    ownHarvest = perks.or(Perk.JAR_PIPES, ownHarvest),
    secondJarChance = perks[Perk.SECOND_JAR]
)

fun Inn.with(perks: Perks): Inn = copy(guestGoldTimes = perks.or(Perk.GUEST_GOLD, guestGoldTimes))

/** What grows back by itself is quicker, and what's smoked goes further. */
fun HomeBuild.with(perks: Perks): HomeBuild {
    val makes = makes ?: return this
    val isSmoked = makes.goesTo == Shelf.SPICE_SHELF && !makes.startsItself
    return copy(makes = makes.copy(
        quantity = if (isSmoked) perks.or(Perk.SMOKED, makes.quantity) else makes.quantity,
        minutes = if (makes.startsItself) makes.minutes.quicker(perks[Perk.GROWS_FASTER]) else makes.minutes,
        darkCombChance = if (makes.id == HONEY) perks[Perk.DARK_COMB] else 0
    ))
}

/** What's in with the combs this time, or null. */
fun HomeBuild.alsoGives(home: Household, random: Random = Random.Default): String? =
    DARK_HONEY.takeIf { SPICE_SHELF in home.built && random.nextInt(SURE) < (makes?.darkCombChance ?: 0) }

/** What a hungry guest gives besides gold: cooking XP, and something for the spice shelf. */
data class GuestThanks(val xp: Int = 0, val addInId: String? = null)

/** What they leave is something that turns up in their own land. [xp] is all the cooking XP so far: a dish with nothing left to teach still teaches nothing. */
fun Land.thanksFrom(home: Household, rules: Cooking, xp: Int, dish: Recipe, random: Random = Random.Default): GuestThanks = GuestThanks(
    xp = if (isTopLevel(rules, xp, dish.fromLevel)) 0 else perks[Perk.GUEST_XP],
    addInId = if (SPICE_SHELF in home.built && random.nextInt(SURE) < perks[Perk.GUEST_GIFT]) addInsHere.random(random) else null
)
