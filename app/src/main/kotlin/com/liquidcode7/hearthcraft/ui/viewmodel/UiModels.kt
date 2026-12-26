package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Sight
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.data.model.canBeCarriedBy
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.engine.Plate
import com.liquidcode7.hearthcraft.engine.describe
import com.liquidcode7.hearthcraft.engine.plate

// Shared UI data classes used across multiple ViewModels.

data class XpProgress(
    val level: Int,
    val earned: Int,   // XP earned within the current level
    val needed: Int    // total XP this level costs (not cumulative)
)

data class PreparedFoodDetail(
    val recipeId: String,
    val name: String,
    val quantity: Int,
    val grade: Int = 0,            // ordinal of Grade enum; 0=Crude
    val plate: Plate? = null       // what eating it does
) {
    val effect: String get() = plate?.describe().orEmpty()
}

/** Everything in the pantry someone can eat. Treatments share the same table, so they're left out. */
fun preparedMeals(stock: List<PreparedFood>, recipes: List<Recipe>): List<PreparedFoodDetail> =
    stock.mapNotNull { row ->
        val dish = recipes.find { it.id == row.recipeId && it.recipeClass == FOOD_CLASS } ?: return@mapNotNull null
        PreparedFoodDetail(dish.id, dish.name, row.quantity, row.grade, dish.plate(Grade.fromOrdinal(row.grade)))
    }

data class PreparedHohItemDetail(
    val recipeId: String,
    val name: String,
    val quantity: Int,
    val grade: Int,
    val treatsWoundTypes: List<String>
)

data class BandMemberWithState(
    val memberId: String,
    val name: String,
    val personality: String,
    val foodPreference: String,
    val quirkNote: String,
    val role: String = "",
    val isAlive: Boolean,
    val woundStatus: String = "healthy",
    val level: Int = 1,
    val woundedSinceMs: Long = 0L,
    val woundedDurationMs: Long = 0L,
    val woundTypes: List<String> = emptyList(),
    val might: Int = 0,
    val agility: Int = 0,
    val vitality: Int = 0,
    val will: Int = 0,
    val fate: Int = 0,
    val fighterBuild: String = "ranged", // "ranged"|"melee" — only meaningful when role == "fighter", decides what their inspiration is called
    val relicId: String? = null         // what they carry. A change here also means the chance of winning is worked out again
) {
    /** Well enough to go on a mission. The wounded stay home until they recover. */
    val isFit: Boolean get() = isAlive && woundStatus == "healthy"
}

/** One garden bed. Empty when [cropName] is null. */
data class BedDetail(
    val id: Int,
    val cropId: String?,
    val cropName: String?,
    val stopsLeft: Int
)

/** [bedPrice] is what the next bed costs, or null when there's no room for one. */
data class GardenDetail(
    val beds: List<BedDetail>, val toGrow: List<PlantDetail>, val harvest: Int, val stopsToGrow: Int, val bedPrice: Int?, val gold: Int
)

/** Something the player can grow. */
data class PlantDetail(val ingredientId: String, val name: String)

/** Something a place has that the player can go for. */
data class TargetDetail(val ingredientId: String, val name: String)

/** A place the player knows, showing only what they've learned about its weather. */
data class PlaceDetail(
    val placeId: String,
    val name: String,
    val note: String,
    val targets: List<TargetDetail>,
    val bestWeatherName: String?,       // null until they've learned it
    val isAtItsBest: Boolean            // only true once they know its weather
)

/** A way to explore. */
data class DirectionDetail(val id: String, val name: String, val note: String)

/** What the player means to do with one part of the day. */
data class StopPlan(val placeId: String, val goingFor: String = "")

/** Morning, noon or evening: its weather, where the player could go, and what they've picked. */
data class PartOfDayDetail(
    val name: String,
    val weatherName: String,
    val weatherNote: String,
    val places: List<PlaceDetail>,
    val directions: List<DirectionDetail>,  // only the ones with something left to find
    val chosenName: String?,
    val chosenNote: String
)

/** One page of the field book. */
data class FieldPageDetail(
    val placeName: String,
    val finds: String,
    val lines: List<String>,
    val linesLeft: Int
)

/** One way out from Bree on the map. */
data class MapSide(val id: String, val found: List<String>, val hasMore: Boolean)

data class MapDetail(val roundBree: List<String>, val sides: List<MapSide>)

data class HarvestReadout(
    val items: List<com.liquidcode7.hearthcraft.data.model.HarvestItem>,
    val baseXp: Int,
    val discoveryBonusXp: Int,  // total bonus XP for all new discoveries this session
    val news: List<String> = emptyList(),   // places found and clippings taken
    val sights: List<Sight> = emptyList()
)

data class IngredientStock(
    val ingredientId: String,
    val name: String,
    val quantity: Int
)

data class EncounterDetail(
    val encounterId: String,
    val name: String,
    val difficulty: String,
    val recLevel: Int,
    val flavorLine: String,
    val rewardMoneyMin: Int,
    val rewardMoneyMax: Int,
    val rewardMultiplier: Int,
    val findLine: String?,  // the chance of bringing something home, or null if there's nothing to find
    val relicLine: String?, // the same for a relic
    val stage: Stage,       // how it's won, and what it takes
    val enemyCategory: String?,
    val chargeLine: String,
    val overrunLine: String,
    val isUnlocked: Boolean
)

/** What [memberId] can be given: the pantry, minus the plates already given to the others. */
fun platesLeftFor(
    memberId: String,
    pantry: List<PreparedFoodDetail>,
    assigned: Map<String, PreparedFoodDetail?>
): List<PreparedFoodDetail> {
    val takenByOthers = assigned.filterKeys { it != memberId }.values.filterNotNull()
    return pantry
        .map { plate -> plate.copy(quantity = plate.quantity - takenByOthers.count { it.isSamePlateAs(plate) }) }
        .filter { it.quantity > 0 }
}

private fun PreparedFoodDetail.isSamePlateAs(other: PreparedFoodDetail): Boolean =
    recipeId == other.recipeId && grade == other.grade

fun bearersOf(relic: Relic, members: List<BandMemberWithState>): List<BandMemberWithState> =
    members.filter { relic.canBeCarriedBy(it.role, it.fighterBuild) }
