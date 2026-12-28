package com.liquidcode7.hearthcraft.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_state")
data class PlayerState(
    @PrimaryKey val id: Int = 0,
    val chosenBandId: String = "",
    val gatheringLevel: Int = 1,
    val gatheringXp: Int = 0,
    @ColumnInfo(defaultValue = "1")
    val hohLevel: Int = 1,
    @ColumnInfo(defaultValue = "0")
    val hohXp: Int = 0,
    val money: Int = 0,
    @ColumnInfo(defaultValue = "")
    val discoveredRecipeIds: String = "",
    @ColumnInfo(defaultValue = "")
    val discoveredIngredientIds: String = "",
    @ColumnInfo(defaultValue = "0")
    val hasSeenPostForageNudge: Boolean = false,
    @ColumnInfo(defaultValue = "")
    val foundGrimoireIds: String = "",
    @ColumnInfo(defaultValue = "ranged")
    val fighterBuild: String = "ranged",
    val forecast: String = "",          // not used any more, like stopsWalked
    val guestName: String = "",         // the hungry guest at the inn. Empty when nobody's waiting
    val guestDishId: String = "",       // what they want, or what the last one had
    val timesCooked: String = "",       // not used any more, like stopsWalked. practiceLearned took over
    val stopsWalked: Int = 0,           // not used any more. Taking the column out would wipe everyone's save
    val cuttingIds: String = "",        // plants they have a clipping of, separated by commas
    val explored: String = "",          // "north:2" for how many times each way has been explored, separated by commas
    val timesGathered: String = "",     // not used any more, like stopsWalked
    val newStrength: Int = 0,           // times beauty has moved them that haven't helped in a fight yet
    val hasSecondFire: Boolean = false,
    val hasKitchen: Boolean = false,
    @ColumnInfo(defaultValue = "")
    val finishedPots: String = "",      // "buttered_trout:2" for each pot done but not looked at yet, with its quality. Separated by commas
    @ColumnInfo(defaultValue = "0")
    val caskFilledAt: Long = 0,         // not used any more. casks took over
    @ColumnInfo(defaultValue = "0")
    val aleProgress: Int = 0,           // the AleStep they've reached, by number. 0 until they enter the competition
    @ColumnInfo(defaultValue = "0")
    val hasGoodBarrels: Boolean = false,    // not used any more. All barrels are the same
    @ColumnInfo(defaultValue = "1")
    val barrels: Int = 1,
    @ColumnInfo(defaultValue = "")
    val casks: String = "",             // "orchard:1798344040114" for each barrel with ale in it: its yeast, and when it was filled. Separated by commas
    @ColumnInfo(defaultValue = "")
    val yeastIds: String = "",          // the ones they've found, separated by commas
    @ColumnInfo(defaultValue = "0")
    val yeastLookedOn: Long = 0,        // the last day they looked for the next one, counted from 1970
    @ColumnInfo(defaultValue = "0")
    val aleRounds: Int = 0,             // rounds left to share after a win
    @ColumnInfo(defaultValue = "")
    val practiceLearned: String = "",   // "buttered_trout:120" for the cooking XP each dish has given them, separated by commas. All of it together sets their level
    @ColumnInfo(defaultValue = "")
    val lessonsLeft: String = "",       // not used any more. XP has no daily limit
    @ColumnInfo(defaultValue = "0")
    val lessonsDay: Long = 0,           // not used any more
    val relicBearers: String = "",      // "barrow_blade:mira" for each relic won, separated by commas. No name after it when nobody has it yet
    @ColumnInfo(defaultValue = "")
    val household: String = "",         // everything about the house, the errands and the add-ins. Read it as state.home
)
