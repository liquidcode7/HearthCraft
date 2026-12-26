package com.liquidcode7.hearthcraft.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds the meals picked for the next mission. It keeps the player's save, which a plain version bump would wipe. */
val ADD_PACKED_MEALS = object : Migration(38, 39) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `packed_meals` (`memberId` TEXT NOT NULL, `recipeId` TEXT NOT NULL, `grade` INTEGER NOT NULL, PRIMARY KEY(`memberId`))")
    }
}
