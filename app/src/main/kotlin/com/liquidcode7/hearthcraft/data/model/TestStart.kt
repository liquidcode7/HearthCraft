package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import kotlinx.serialization.Serializable

/** Somewhere further on for a new game to start, from test_starts.json. It's only for trying things out. */
@Serializable
data class TestStart(
    val id: String,
    val name: String,
    val note: String,
    val level: Int,
    val cookingLevel: Int,
    val gatheringLevel: Int,
    val wins: List<String>,
    val built: Set<String>,
    val helped: Set<String>,
    val learned: Set<String> = emptySet(),
    val gardenBeds: Int = 1,
    val leafBeds: Int = 1,
    val leaves: Set<String> = emptySet(),
    val yeasts: List<String> = emptyList(),
    val barrels: Int = 1,
    val sellsAle: Boolean = false
)

/** What a [TestStart] needs to know about the game. */
class TestWorld(
    val land: Land, val cooking: Cooking, val fights: List<Encounter>, val relics: List<Relic>, val ingredients: List<Ingredient>,
    val errands: List<Errand>, val visitsToTrust: Int, val company: List<BandMember>
)

/** A new game, moved on to this point. The whole land has been explored, and what they'd have won or picked up is theirs. */
fun TestStart.from(newGame: PlayerState, world: TestWorld): PlayerState {
    val done = wins + built + helped
    val explored = world.land.directions.associate { it.id to it.finds.size } +
        world.land.places.filter { it.opensWith in done }.associate { it.id to 1 }
    val found = knownPlaces(world.land, explored).flatMap { it.ingredientIds }.toSet()
    val relics = world.relics.filter { it.foundIn in wins }
    val home = newGame.home.copy(built = built, helped = helped, learned = learned, wins = wins.associateWith { 1 }, leaves = leaves)
    return newGame.copy(
        gatheringLevel = gatheringLevel,
        gatheringXp = PlayerRepository.totalXpForLevel(gatheringLevel, PlayerRepository.Track.GATHERING),
        practiceLearned = "buttered_trout:${cookingXpForLevel(world.cooking, cookingLevel)}",
        explored = explored.asText(),
        discoveredIngredientIds = found.joinToString(","),
        cuttingIds = world.ingredients.filter { it.cultivatable && it.id in found }.joinToString(",") { it.id },
        foundGrimoireIds = world.fights.filter { it.id in wins }.flatMap { it.grimoireDrops }.joinToString(","),
        relicBearers = relics.joinToString(",") { "${it.id}:${firstBearer(it, world.company)}" },
        hasSecondFire = SECOND_HEARTH in built,
        hasKitchen = PROPER_KITCHEN in built,
        yeastIds = yeasts.joinToString(","),
        barrels = barrels,
        aleProgress = if (sellsAle) AleStep.SELLS_ALE.ordinal else newGame.aleProgress,
        household = home.askedNow(world.errands, world.visitsToTrust).saved()
    )
}
