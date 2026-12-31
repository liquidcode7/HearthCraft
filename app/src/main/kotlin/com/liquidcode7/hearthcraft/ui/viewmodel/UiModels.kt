package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Gear
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.repository.Serving
import com.liquidcode7.hearthcraft.data.model.HiddenNews
import com.liquidcode7.hearthcraft.data.model.HiddenPlace
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.Passing
import com.liquidcode7.hearthcraft.data.model.Sight
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.data.model.canBeCarriedBy
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.db.PackedMeal
import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.MapPoint
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.engine.Plate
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
    val plate: Plate? = null,      // what eating it does
    val landId: String = BREE_LAND, // where the dish is from
    val extra: AddIn? = null       // what else went in the pot. Null = plain
) {
    val serving: Serving get() = Serving(recipeId, grade, extra?.id.orEmpty())
    val effect: String get() = plate?.let { raises(it.boosts) }.orEmpty()
}

/** Everything in the pantry someone can eat. Treatments share the same table, so they're left out. */
fun preparedMeals(stock: List<PreparedFood>, recipes: List<Recipe>, extras: List<AddIn>): List<PreparedFoodDetail> =
    stock.mapNotNull { row ->
        val dish = recipes.find { it.id == row.recipeId && it.recipeClass == FOOD_CLASS } ?: return@mapNotNull null
        PreparedFoodDetail(dish.id, dish.name, row.quantity, row.grade, dish.plate(Grade.fromOrdinal(row.grade)), dish.landId, extras.find { it.id == row.extras })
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
    val combatXp: Int = 0,
    val woundedSinceMs: Long = 0L,
    val woundedDurationMs: Long = 0L,
    val treatedSinceMs: Long = 0L,      // for a grievous wound. 0 until they've had a remedy
    val treatedDurationMs: Long = 0L,
    val woundTypes: List<String> = emptyList(),
    val might: Int = 0,
    val agility: Int = 0,
    val vitality: Int = 0,
    val will: Int = 0,
    val fate: Int = 0,
    val fighterBuild: String = "ranged", // "ranged"|"melee" — only meaningful when role == "fighter", decides what their inspiration is called
    val wonRelics: List<Relic> = emptyList(),   // theirs, whether or not they're carrying one
    val relicId: String? = null,        // the one they carry. A change here also means the chance of winning is worked out again
    val worn: List<Gear> = emptyList()  // their armor and cloak, and the same goes for these
) {
    /** Well enough to go on a mission. The wounded stay home until they recover. */
    val isFit: Boolean get() = isAlive && woundStatus == "healthy"

    /** When they'll be back on their feet, or null if they're well, or won't get better without a remedy. */
    val backAtMs: Long? get() = when {
        woundStatus == "wounded" -> woundedSinceMs + woundedDurationMs
        woundStatus == "grievously_wounded" && treatedSinceMs > 0 -> treatedSinceMs + treatedDurationMs
        else -> null
    }
}

/** One garden bed. Empty when [cropName] is null. */
data class BedDetail(
    val id: Int,
    val number: Int,            // counted from 1 in each land
    val cropId: String?,
    val cropName: String?,
    val readyAtMs: Long,
    val growingMs: Long,        // the whole time it takes, for the ring
    val lastCropName: String?,
    val minutesFor: Map<String, Int>    // how long each thing they can plant would take here
)

/** [bedPrice] is what the next bed costs, or null when there's no room for one. [note] says why there isn't, when they could still get some. */
data class GardenDetail(
    val beds: List<BedDetail>, val toGrow: List<PlantDetail>, val harvest: Int, val minutesToGrow: Int, val minutesAfterAnotherCrop: Int, val bedPrice: Int?, val gold: Int,
    val gatheringLevel: Int, val clippingChance: Int, val note: String = "", val baskets: BasketDetail? = null,
    val clippings: List<PlantDetail> = emptyList()      // what they can grow, without the hedge
)

/** What the inn will trade gold for. [left] is how many more baskets it takes today, and [toTrade] what there's enough of, with how many they have. */
data class BasketDetail(val left: Int, val takes: Int, val gold: Int, val toTrade: Map<PlantDetail, Int>)

/** Something the player can grow. */
data class PlantDetail(val ingredientId: String, val name: String)

/** Something a place has that the player can go for. */
data class TargetDetail(val ingredientId: String, val name: String)

data class HarvestReadout(
    val items: List<com.liquidcode7.hearthcraft.data.model.HarvestItem>,
    val baseXp: Int,
    val discoveryBonusXp: Int,  // total bonus XP for all new discoveries this session
    val news: List<String> = emptyList(),   // places found and clippings taken
    val sights: List<Sight> = emptyList(),
    val hidden: List<Pair<HiddenPlace, HiddenNews>> = emptyList(),    // where something happened, and what
    val passing: Passing? = null,
    val company: List<String> = emptyList(),    // who was there for it, by name
    val gardeningXp: Int = 0
)

data class IngredientStock(
    val ingredientId: String,
    val name: String,
    val quantity: Int,
    val shelf: Shelf = Shelf.BREWS,
    val region: String = ""
)

data class EncounterDetail(
    val encounterId: String,
    val name: String,
    val difficulty: String,
    val recLevel: Int,
    val story: String,      // why they have to go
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
    val isUnlocked: Boolean,
    val needs: String = "",             // what has to be done before it's on the map
    val isHidden: Boolean = false,      // nobody knows the way there yet
    val picture: String = "",           // where it is, for somewhere with a look of its own
    val approach: String = "",          // read before setting out, for somewhere with several fights in it
    val fights: Int = 1,                // how many there are from here, with a campfire between them
    val isDeeper: Boolean = false,      // only reached from the fight before it, so it isn't on the map
    val region: String = "",
    val landId: String = BREE_LAND,
    val wonLine: String = "",
    val lostLine: String = "",
    val at: MapPoint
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

/** The meal each person is holding for the next mission. A meal that's gone from the pantry since isn't there to hold. */
fun mealsHeld(packed: List<PackedMeal>, pantry: List<PreparedFoodDetail>): Map<String, PreparedFoodDetail?> =
    packed.fold(emptyMap()) { held, meal ->
        val plate = platesLeftFor(meal.memberId, pantry, held).find { it.serving == Serving(meal.recipeId, meal.grade, meal.extras) }
        if (plate == null) held else held + (meal.memberId to plate.copy(quantity = 1))
    }

/** The pantry without what's being held for the company. */
fun notHeld(pantry: List<PreparedFoodDetail>, held: Map<String, PreparedFoodDetail?>): List<PreparedFoodDetail> = platesLeftFor("", pantry, held)

internal fun PreparedFoodDetail.isSamePlateAs(other: PreparedFoodDetail): Boolean =
    serving == other.serving

/** The order to give meals away in, so nothing from the spice shelf is wasted: plain ones, then the worst of the rest. */
fun plainestFirst(meals: List<PreparedFoodDetail>): List<PreparedFoodDetail> =
    meals.sortedWith(compareBy({ it.extra != null }, { it.grade }))

/** One for each dish and quality, plain if there is one. The best first. */
fun onePerQuality(meals: List<PreparedFoodDetail>): List<PreparedFoodDetail> =
    plainestFirst(meals).distinctBy { it.recipeId to it.grade }.sortedByDescending { it.grade }

fun bearerOf(relic: Relic, members: List<BandMemberWithState>): BandMemberWithState? =
    members.find { relic.canBeCarriedBy(it.role, it.fighterBuild) }
