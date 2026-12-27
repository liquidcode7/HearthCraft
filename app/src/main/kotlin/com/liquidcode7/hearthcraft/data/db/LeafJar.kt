package com.liquidcode7.hearthcraft.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A jar with pipe-weed in it. An empty jar isn't saved. */
@Entity(tableName = "leaf_jars")
data class LeafJar(@PrimaryKey val id: Int, val leafId: String, val pipefuls: Int, val filledAt: Long)
