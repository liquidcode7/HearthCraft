package com.liquidcode7.hearthcraft.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.liquidcode7.hearthcraft.data.db.FieldNote
import kotlinx.coroutines.flow.Flow

@Dao
interface FieldNoteDao {

    @Query("SELECT * FROM field_notes")
    fun observeAll(): Flow<List<FieldNote>>

    @Query("SELECT * FROM field_notes WHERE ingredientId = :ingredientId")
    suspend fun get(ingredientId: String): FieldNote?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: FieldNote)
}
