package com.liquidcode7.hearthcraft.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.liquidcode7.hearthcraft.data.db.PackedMeal
import kotlinx.coroutines.flow.Flow

@Dao
interface PackedMealDao {

    @Query("SELECT * FROM packed_meals ORDER BY memberId")
    fun observeAll(): Flow<List<PackedMeal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meal: PackedMeal)

    @Query("DELETE FROM packed_meals WHERE memberId = :memberId")
    suspend fun remove(memberId: String)
}
