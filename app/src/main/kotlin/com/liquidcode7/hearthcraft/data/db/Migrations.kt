package com.liquidcode7.hearthcraft.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds the meals picked for the next mission. It keeps the player's save, which a plain version bump would wipe. */
val ADD_PACKED_MEALS = object : Migration(38, 39) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `packed_meals` (`memberId` TEXT NOT NULL, `recipeId` TEXT NOT NULL, `grade` INTEGER NOT NULL, PRIMARY KEY(`memberId`))")
    }
}

/** Lets each bed remember what was last harvested from it. */
val ADD_LAST_CROP = object : Migration(39, 40) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `garden_beds` ADD COLUMN `lastCropId` TEXT")
    }
}
