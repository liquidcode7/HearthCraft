package com.liquidcode7.hearthcraft.data.db

import androidx.room.ColumnInfo
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import androidx.room.Entity
import androidx.room.PrimaryKey

/** A dug bed. Empty when [ingredientId] is null. */
@Entity(tableName = "garden_beds")
data class GardenBed(
    @PrimaryKey val id: Int,        // counted across every land
    val ingredientId: String? = null,
    val readyAt: Long = 0,          // when it can be harvested, in milliseconds
    val lastCropId: String? = null, // the last thing harvested here. Only a harvest changes it, so swapping crops can't speed them up
    @ColumnInfo(defaultValue = BREE_LAND) val landId: String = BREE_LAND
)
