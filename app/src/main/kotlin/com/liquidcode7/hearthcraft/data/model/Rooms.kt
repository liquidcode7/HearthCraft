package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.repository.Serving
import kotlinx.serialization.Serializable

/** A house with rooms to walk around in, from rivendell_house.json. */
@Serializable
data class GreatHouse(val landId: String, val rooms: List<HouseRoom>)

@Serializable
data class HouseRoom(
    val id: String,
    val name: String,
    val picture: String,
    val area: TapArea,                      // where it is in the picture of the house
    val guide: List<GuideEntry>,            // opens by itself on the first visit
    val looks: List<News>,                  // what's to be seen there, which changes as things happen
    val laterPicture: String = "",
    val later: String = "",                 // what has to be done before it looks like that
    val goesTo: String = "",                // the page of the game this room is the way to, by its name
    val button: String = "",
    val quests: List<RoomQuest> = emptyList()
)

/** A part of a picture, as shares of its width and height. */
@Serializable
data class TapArea(val left: Float, val top: Float, val right: Float, val bottom: Float)

/** Something one of the household wants: meals, or things from outside. Once it's done its [id] opens other things. */
@Serializable
data class RoomQuest(
    val id: String,
    val who: String,
    val title: String,
    val words: String,
    val thanks: String,
    val gives: String,
    val wants: String = "",                         // for meals. Anything else is counted
    val meals: Int = 0,                             // this many, all different dishes
    val grade: Int = 0,                             // at least this good
    val landId: String = "",                        // and from here, or empty for anywhere
    val takes: Map<String, Int> = emptyMap(),
    val needs: String = ""                          // what has to be done before they ask
)

fun HouseRoom.looksNow(done: Set<String>): List<String> = looks.now(done)

fun HouseRoom.pictureNow(done: Set<String>): String = if (later.isNotEmpty() && later in done) laterPicture else picture

/** The room where gear is made. */
const val FORGE_ROOM = "forge"

/** What the head cook shows them: two dishes in one pot. */
const val TWO_DISHES = "two_dishes"

/** After their first piece from the forge, and after enough of them that the covered anvil is empty. */
const val FIRST_PIECE = "first_piece"
const val ANVIL_BARE = "anvil_bare"

private fun HouseRoom.visitedId() = "room_$id"

fun HouseRoom.isNewTo(home: Household): Boolean = visitedId() !in home.read

fun Household.visiting(room: HouseRoom): Household = copy(read = read + room.visitedId())

fun RoomQuest.isOpen(done: Set<String>): Boolean = id !in done && (needs.isEmpty() || needs in done)

fun HouseRoom.questsNow(done: Set<String>): List<RoomQuest> = quests.filter { it.isOpen(done) }

private fun RoomQuest.takes(meal: Serving, recipes: List<Recipe>): Boolean {
    val dish = recipes.find { it.id == meal.recipeId && it.recipeClass == FOOD_CLASS } ?: return false
    return meal.grade >= grade && (landId.isEmpty() || dish.landId == landId)
}

/** Whether exactly these meals are what they asked for. */
fun RoomQuest.isRightFor(plates: List<Serving>, recipes: List<Recipe>): Boolean =
    plates.size == meals && plates.map { it.recipeId }.distinct().size == meals && plates.all { takes(it, recipes) }

/** What to give them out of [spare], or null if there isn't enough. */
fun RoomQuest.mealsFrom(spare: Map<Serving, Int>, recipes: List<Recipe>): List<Serving>? =
    mealsSoFar(spare, recipes).takeIf { it.size == meals }

/** As much of it as they have: a different dish each, and the plainest that will do. */
fun RoomQuest.mealsSoFar(spare: Map<Serving, Int>, recipes: List<Recipe>): List<Serving> =
    spare.filterValues { it > 0 }.keys.filter { takes(it, recipes) }
        .sortedWith(compareBy({ it.extras.isNotEmpty() }, { it.grade }))
        .distinctBy { it.recipeId }.take(meals)
