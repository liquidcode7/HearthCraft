package com.liquidcode7.hearthcraft.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.liquidcode7.hearthcraft.data.db.GardenBed
import kotlinx.coroutines.flow.Flow

@Dao
interface GardenBedDao {

    @Query("SELECT * FROM garden_beds ORDER BY id")
    fun observeAll(): Flow<List<GardenBed>>

    @Query("SELECT * FROM garden_beds ORDER BY id")
    suspend fun getAll(): List<GardenBed>

    @Query("SELECT * FROM garden_beds WHERE id = :id")
    suspend fun get(id: Int): GardenBed?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bed: GardenBed)
}
