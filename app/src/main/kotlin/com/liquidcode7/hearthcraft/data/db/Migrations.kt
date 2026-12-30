package com.liquidcode7.hearthcraft.data.db

import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.model.asText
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

/** Lets a report say what Fate did. */
val ADD_FATE = object : Migration(40, 41) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `combat_reports` ADD COLUMN `fateDamage` REAL NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `combat_reports` ADD COLUMN `fateHits` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `combat_reports` ADD COLUMN `fateBestRun` INTEGER NOT NULL DEFAULT 0")
    }
}

/** Remembers which pots are done, until the player has seen them. */
val ADD_FINISHED_POTS = object : Migration(41, 42) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `player_state` ADD COLUMN `finishedPots` TEXT NOT NULL DEFAULT ''")
    }
}

/** Adds pipe-weed, with its first bed already dug, and the ale cask. */
val ADD_LEAF_AND_ALE = object : Migration(42, 43) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `leaf_beds` (`id` INTEGER NOT NULL, `leafId` TEXT, `readyAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `leaf_jars` (`id` INTEGER NOT NULL, `leafId` TEXT NOT NULL, `pipefuls` INTEGER NOT NULL, `filledAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("INSERT INTO `leaf_beds` (`id`, `leafId`, `readyAt`) VALUES (0, NULL, 0)")
        db.execSQL("ALTER TABLE `player_state` ADD COLUMN `caskFilledAt` INTEGER NOT NULL DEFAULT 0")
    }
}

/** Ale has to be earned now. Anyone with a cask aging keeps it, and the barrel it can get old in. */
val ADD_ALE_STEPS = object : Migration(43, 44) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `player_state` ADD COLUMN `aleProgress` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `player_state` ADD COLUMN `hasGoodBarrels` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE `player_state` SET `hasGoodBarrels` = 1 WHERE `caskFilledAt` > 0")
    }
}

/** What a batch taught when every batch taught the same, on the scale practice uses now. 40 of them mastered a dish, and now it takes 80 practice. */
const val OLD_BATCH_TAUGHT = 2

fun practiceFromBatches(timesCooked: String): String = countsFrom(timesCooked).mapValues { it.value * OLD_BATCH_TAUGHT }.asText()

/** Batches teach through fresh lessons now. Every dish keeps exactly the practice it had. */
val ADD_LESSONS = object : Migration(44, 45) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `player_state` ADD COLUMN `practiceLearned` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `player_state` ADD COLUMN `lessonsLeft` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `player_state` ADD COLUMN `lessonsDay` INTEGER NOT NULL DEFAULT 0")
        val timesCooked = db.query("SELECT `timesCooked` FROM `player_state`").use { if (it.moveToFirst()) it.getString(0) else return }
        db.execSQL("UPDATE `player_state` SET `practiceLearned` = ?", arrayOf<Any>(practiceFromBatches(timesCooked)))
    }
}

/** Practice as XP. 80 practice mastered a dish, and now it takes 1500 XP. Rounded up, so nobody loses any. */
fun xpFromPractice(practice: Int): Int = (practice * 1500 + 79) / 80

fun xpFromPractice(practiceLearned: String): String = countsFrom(practiceLearned).mapValues { xpFromPractice(it.value) }.asText()

/** Dishes give XP now. Every dish stays exactly as far along as it was. */
val PRACTICE_TO_XP = object : Migration(45, 46) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val practice = db.query("SELECT `practiceLearned` FROM `player_state`").use { if (it.moveToFirst()) it.getString(0) else return }
        db.execSQL("UPDATE `player_state` SET `practiceLearned` = ?", arrayOf<Any>(xpFromPractice(practice)))
    }
}

/**
 * The Pony holds a competition now. What anyone paid for a cellar buys their second barrel, and better barrels
 * their third. Whoever sells ale already has won. A cask that could have got old still can.
 */
val ADD_ALE_COMPETITION = object : Migration(46, 47) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `player_state` ADD COLUMN `barrels` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE `player_state` ADD COLUMN `casks` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `player_state` ADD COLUMN `yeastIds` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `player_state` ADD COLUMN `yeastLookedOn` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `player_state` ADD COLUMN `aleRounds` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `combat_reports` ADD COLUMN `sharedRound` INTEGER NOT NULL DEFAULT 0")
        // aleProgress was 2 with the recipe, 3 with a cellar, and 4 once the first cask was sold.
        db.execSQL("UPDATE `player_state` SET `barrels` = CASE WHEN `aleProgress` = 4 AND `hasGoodBarrels` = 1 THEN 3 WHEN `aleProgress` >= 3 THEN 2 ELSE 1 END")
        db.execSQL("UPDATE `player_state` SET `casks` = CASE WHEN `hasGoodBarrels` = 1 THEN 'honey:' ELSE 'bakers:' END || `caskFilledAt` WHERE `caskFilledAt` > 0")
        db.execSQL("UPDATE `player_state` SET `aleProgress` = `aleProgress` - 1 WHERE `aleProgress` >= 3")
    }
}

/** A house of their own, and people who need things. */
val ADD_HOUSEHOLD = object : Migration(47, 48) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `player_state` ADD COLUMN `household` TEXT NOT NULL DEFAULT ''")
    }
}

/** Skills, the cold and trips with campfires, in the fight report. */
val ADD_FIGHT_DETAIL = object : Migration(48, 49) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `combat_reports` ADD COLUMN `detailJson` TEXT NOT NULL DEFAULT ''")
    }
}

/** Beds in more than one land. Every bed there was is in Bree. */
val ADD_BED_LAND = object : Migration(49, 50) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `garden_beds` ADD COLUMN `landId` TEXT NOT NULL DEFAULT 'bree_land'")
    }
}

/** A fight can be paused. */
val ADD_PAUSE = object : Migration(50, 51) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `encounter_session` ADD COLUMN `pausedAtMs` INTEGER NOT NULL DEFAULT 0")
    }
}

/** Pipe-weed beds in more than one land. Every one there was is in Bree. */
val ADD_LEAF_BED_LAND = object : Migration(51, 52) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `leaf_beds` ADD COLUMN `landId` TEXT NOT NULL DEFAULT 'bree_land'")
    }
}

/** Extras go in the pot, so meals with different ones are kept apart. Everything cooked before this is plain. */
val ADD_EXTRAS = object : Migration(52, 53) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `cooking_session` ADD COLUMN `extras` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `packed_meals` ADD COLUMN `extras` TEXT NOT NULL DEFAULT ''")
        // SQLite can't add a column to a key, so the table is copied.
        db.execSQL("CREATE TABLE `prepared_food_new` (`recipeId` TEXT NOT NULL, `grade` INTEGER NOT NULL, `quantity` INTEGER NOT NULL, `extras` TEXT NOT NULL, PRIMARY KEY(`recipeId`, `grade`, `extras`))")
        db.execSQL("INSERT INTO `prepared_food_new` (`recipeId`, `grade`, `quantity`, `extras`) SELECT `recipeId`, `grade`, `quantity`, '' FROM `prepared_food`")
        db.execSQL("DROP TABLE `prepared_food`")
        db.execSQL("ALTER TABLE `prepared_food_new` RENAME TO `prepared_food`")
    }
}
