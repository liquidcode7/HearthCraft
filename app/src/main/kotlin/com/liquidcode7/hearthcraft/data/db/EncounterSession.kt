package com.liquidcode7.hearthcraft.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "encounter_session")
data class EncounterSession(
    @PrimaryKey val bandId: String,
    val encounterId: String,
    val startedAtMs: Long,
    val durationMs: Long,
    val workRequestId: String,
    @ColumnInfo(defaultValue = "0") val pausedAtMs: Long = 0     // 0 while it's under way
) {
    val isPaused: Boolean get() = pausedAtMs > 0
}
