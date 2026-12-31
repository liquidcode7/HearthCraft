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
    val landId: String = BREE_LAND,
    val wins: List<String>,
    val built: Set<String>,
    val helped: Set<String>,
    val learned: Set<String> = emptySet(),
    val gardenBeds: Int = 1,
    val leafBeds: Int = 1,
    val leaves: Set<String> = emptySet(),
    val yeasts: List<String> = emptyList(),
    val barrels: Int = 1,
    val sellsAle: Boolean = false,
    val skills: Map<String, Set<String>> = emptyMap(),  // what each of them has chosen, by role
    val meals: Map<String, String> = emptyMap(),        // the dish each of them has ready, by role
    val drink: String = ""                              // and the draught, for everyone
)

/** Everyone with the skills and the draught this start gives them, and their relic if they have one. [idOf] finds someone by role. */
fun Household.equippedFor(start: TestStart, idOf: Map<String, String>): Household = copy(
    skills = skills + start.skills.mapKeys { idOf.getValue(it.key) },
    drinks = if (start.drink.isEmpty()) drinks else idOf.values.associateWith { start.drink },
    plainWeapons = emptySet()
)

/** What a [TestStart] needs to know about the game. */
class TestWorld(
    val lands: List<Land>, val cooking: Cooking, val fights: List<Encounter>, val relics: List<Relic>, val ingredients: List<Ingredient>,
    val errands: List<Errand>, val house: House, val visitsToTrust: Int, val company: List<BandMember>
)

/** Every land they've been to, the one they're in last. */
private fun TestStart.landsSeen(world: TestWorld): List<Land> = world.lands.take(world.lands.indexOfFirst { it.id == landId } + 1)

/** The dishes they'd have learned on the way, from the lands and the places they've found. */
fun TestStart.dishesLearned(state: PlayerState, world: TestWorld): Set<String> =
    landsSeen(world).flatMap { land -> land.teaches + knownPlaces(land, countsFrom(state.explored)).map { it.teaches } }.filter { it.isNotEmpty() }.toSet() + meals.values

/** A new game, moved on to this point. All of Bree-land and any land behind them has been explored, and what they'd have won or picked up is theirs. */
fun TestStart.from(newGame: PlayerState, world: TestWorld): PlayerState {
    val done = wins + built + helped + learned
    val finished = landsSeen(world).let { if (it.size > 1) it.dropLast(1) else it }     // Bree-land counts as finished even while they're in it
    val explored = finished.flatMap { it.directions }.associate { it.id to it.finds.size } +
        world.lands.flatMap { it.places }.filter { it.opensWith in done }.associate { it.id to 1 }
    val found = landsSeen(world).flatMap { knownPlaces(it, explored) }.flatMap { it.ingredientIds }.toSet()
    val relics = world.relics.filter { it.foundIn in wins && world.company.any { person -> it.canBeCarriedBy(person.role, person.fighterBuild) } }
    // The orchard and the cellar grow by themselves, so there's a harvest waiting.
    val growing = world.house.builds.filter { it.id in built && it.makes?.startsItself == true }.associate { it.id to 0L }
    val home = newGame.home.copy(readyAt = growing, landId = landId, built = built, helped = helped, learned = learned, wins = wins.associateWith { 1 }, leaves = leaves)
    return newGame.copy(
        gatheringLevel = gatheringLevel,
        gatheringXp = PlayerRepository.totalXpForLevel(gatheringLevel, PlayerRepository.Track.GATHERING),
        practiceLearned = "buttered_trout:${cookingXpForLevel(world.cooking, cookingLevel)}",
        explored = explored.asText(),
        discoveredIngredientIds = found.joinToString(","),
        cuttingIds = world.ingredients.filter { it.cultivatable && it.id in found }.joinToString(",") { it.id },
        foundGrimoireIds = world.fights.filter { it.id in wins }.flatMap { it.grimoireDrops }.joinToString(","),
        relicBearers = relics.joinToString(",") { it.id },
        hasSecondFire = SECOND_HEARTH in built,
        hasKitchen = PROPER_KITCHEN in built,
        yeastIds = yeasts.joinToString(","),
        barrels = barrels,
        aleProgress = if (sellsAle) AleStep.SELLS_ALE.ordinal else newGame.aleProgress,
        household = home.askedNow(world.errands, world.visitsToTrust).saved()
    )
}
