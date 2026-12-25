package com.liquidcode7.hearthcraft.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "gathering_session")
data class GatheringSession(
    @PrimaryKey val id: Int = 0,
    val stopsJson: String,      // the day as planned: a list of Stop
    val startedAtMs: Long,
    val durationMs: Long,
    val workRequestId: String,
    val pendingResultJson: String? = null
)
