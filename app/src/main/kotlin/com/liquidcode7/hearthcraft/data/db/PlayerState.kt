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
    val cookingLevel: Int = 1,
    val cookingXp: Int = 0,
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
    val triedPairings: String = "",     // "lead+staple" for every pot cooked, separated by commas
    @ColumnInfo(defaultValue = "")
    val foundGrimoireIds: String = "",
    @ColumnInfo(defaultValue = "ranged")
    val fighterBuild: String = "ranged",
    val forecast: String = "",          // today's weather ids from land.json, morning first, separated by commas
    val guestName: String = "",         // the hungry guest at the inn. Empty when nobody's waiting
    val guestDishId: String = "",       // what they want, or what the last one had
    val practice: Int = 0,              // the chance, out of 100, that cooking with care works
    val compost: Int = 0,
    val stopsWalked: Int = 0,           // every stop ever made. The garden grows by it
    val stopsDug: Int = 0,              // work done so far on the next garden bed
    val cuttingIds: String = "",        // plants brought home as cuttings, separated by commas
    val relicBearers: String = "",      // "barrow_blade:mira" for each relic won, separated by commas. No name after it when nobody has it yet
)
