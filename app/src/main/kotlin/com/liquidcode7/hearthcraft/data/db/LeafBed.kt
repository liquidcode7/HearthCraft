package com.liquidcode7.hearthcraft.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A bed that only grows pipe-weed. Empty when [leafId] is null. */
@Entity(tableName = "leaf_beds")
data class LeafBed(@PrimaryKey val id: Int, val leafId: String? = null, val readyAt: Long = 0)
