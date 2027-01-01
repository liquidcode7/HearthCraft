package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/**
 * Ground too poor for pipe-weed, and what it takes to mend it. Pipe-weed is from the West, so every land past Bree needs this once.
 * It counts as asked about once [id] is learned, and each part of the soil as dug in once its own id is.
 */
@Serializable
data class LeafGround(
    val id: String,
    val name: String,
    val who: String,
    val reward: String,
    val story: String,              // what the hobbit at the inn wants, before the player says yes
    val button: String,
    val bare: String,               // how the ground looks before anything is done to it
    val soil: List<SoilPart>,
    val ready: String,              // once it's mended, until the seedlings come
    val needs: String = "",         // what has to be done before anyone offers
    val hasSeedlings: Boolean = false   // whoever offered has them already, so it's a bed as soon as it's mended
)

/** Something the ground needs. It's a sure find at [placeId], or it comes from cooking at the camp when that's empty. */
@Serializable
data class SoilPart(
    val id: String, val name: String,
    val from: String,               // where to get it, for the player
    val after: String,              // how the ground looks once it's dug in
    val placeId: String = "",
    val count: Int = 1              // how many stops or batches it takes
)

fun LeafGround.isOffered(home: Household): Boolean = needs.isEmpty() || needs in home.done

fun LeafGround.isAsked(home: Household): Boolean = id in home.learned

/** Counts as done once the ground is mended. */
val LeafGround.mended: String get() = "${id}_mended"

fun LeafGround.isMended(home: Household): Boolean = isAsked(home) && soil.all { it.isDugIn(home) }

fun SoilPart.isDugIn(home: Household): Boolean = id in home.learned

fun SoilPart.soFar(home: Household): Int = (home.soil[id] ?: 0).coerceAtMost(count)

fun SoilPart.isEnough(home: Household): Boolean = soFar(home) == count

/** What a day out brings home for the ground. Never by luck: being there is enough. */
fun LeafGround.soilFrom(stops: List<Stop>, home: Household): List<SoilPart> =
    if (!isAsked(home)) emptyList()
    else soil.filter { part -> part.placeId.isNotEmpty() && !part.isEnough(home) && stops.any { it.placeId == part.placeId } }

/** The ash from one batch, while the ground still needs it. */
fun LeafGround.ashFrom(home: Household): List<SoilPart> =
    if (!isAsked(home)) emptyList() else soil.filter { it.placeId.isEmpty() && !it.isEnough(home) }

fun Household.withSoil(parts: List<SoilPart>): Household = copy(soil = parts.fold(soil) { all, part -> all.plus(part.id, 1) })
