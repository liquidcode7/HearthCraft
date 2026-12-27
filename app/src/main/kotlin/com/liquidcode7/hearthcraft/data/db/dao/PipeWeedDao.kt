package com.liquidcode7.hearthcraft.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.LeafJar
import kotlinx.coroutines.flow.Flow

@Dao
interface PipeWeedDao {
    @Query("SELECT * FROM leaf_beds ORDER BY id")
    fun observeBeds(): Flow<List<LeafBed>>

    @Query("SELECT * FROM leaf_beds ORDER BY id")
    suspend fun beds(): List<LeafBed>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBed(bed: LeafBed)

    @Query("SELECT * FROM leaf_jars ORDER BY id")
    fun observeJars(): Flow<List<LeafJar>>

    @Query("SELECT * FROM leaf_jars ORDER BY id")
    suspend fun jars(): List<LeafJar>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveJar(jar: LeafJar)

    @Query("DELETE FROM leaf_jars WHERE id = :id")
    suspend fun removeJar(id: Int)
}
