package com.liquidcode7.hearthcraft.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A dug bed. Empty when [ingredientId] is null. */
@Entity(tableName = "garden_beds")
data class GardenBed(
    @PrimaryKey val id: Int,
    val ingredientId: String? = null,
    val readyAt: Long = 0   // when it can be harvested, in milliseconds
)
