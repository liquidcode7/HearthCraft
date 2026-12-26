package com.liquidcode7.hearthcraft.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** The field book's page for one place. No row means no page yet. */
@Entity(tableName = "field_notes")
data class FieldNote(
    @PrimaryKey val placeId: String,
    val trips: Int = 0,
    val bestFinds: Int = 0      // not used any more. Taking the column out would wipe everyone's save
)
