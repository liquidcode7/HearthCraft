package com.liquidcode7.hearthcraft.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A dug bed. Empty when [ingredientId] is null. */
@Entity(tableName = "garden_beds")
data class GardenBed(
    @PrimaryKey val id: Int,
    val ingredientId: String? = null,
    val grade: Int = 0,     // ordinal of Grade
    val readyAt: Int = 0    // ready once the player has walked this many stops in all
)
