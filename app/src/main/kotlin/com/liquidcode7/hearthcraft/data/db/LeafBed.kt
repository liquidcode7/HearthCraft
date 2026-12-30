package com.liquidcode7.hearthcraft.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.liquidcode7.hearthcraft.data.model.BREE_LAND

/** A bed that only grows pipe-weed. Empty when [leafId] is null. */
@Entity(tableName = "leaf_beds")
data class LeafBed(
    @PrimaryKey val id: Int,        // counted across every land
    val leafId: String? = null,
    val readyAt: Long = 0,
    @ColumnInfo(defaultValue = BREE_LAND) val landId: String = BREE_LAND
)
