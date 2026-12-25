package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.db.dao.FieldNoteDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FieldBookRepository @Inject constructor(private val dao: FieldNoteDao) {
    fun observe(): Flow<Map<String, FieldNote>> = dao.observeAll().map { notes -> notes.associateBy { it.ingredientId } }
    suspend fun page(ingredientId: String): FieldNote? = dao.get(ingredientId)
    suspend fun write(note: FieldNote) = dao.upsert(note)
}
