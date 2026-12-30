package com.liquidcode7.hearthcraft.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** The meal picked for someone to take on the next mission. It stays in the pantry until they leave. */
@Entity(tableName = "packed_meals")
data class PackedMeal(@PrimaryKey val memberId: String, val recipeId: String, val grade: Int, val extras: String = "")
