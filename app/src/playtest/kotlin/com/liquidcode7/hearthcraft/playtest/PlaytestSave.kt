package com.liquidcode7.hearthcraft.playtest

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import androidx.room.withTransaction
import com.liquidcode7.hearthcraft.data.db.BandMemberState
import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.HearthCraftDatabase
import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import com.liquidcode7.hearthcraft.data.model.forecast
import com.liquidcode7.hearthcraft.data.model.xpToNextCombatLevel
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.di.DatabaseModule
import kotlinx.coroutines.runBlocking

// The Wolf-Master opens here, and he was balanced for a company at this level eating Fine food.
private const val COMPANY_LEVEL = 7
private const val FIGHTER = "ranged"

private const val MEALS_OF_EACH = 20    // several fights' worth, whatever the plan
private const val STOCK_OF_EACH = 20    // and plenty to cook with
private const val GOLD = 150            // for a second fire and a bed, but not the whole camp
private const val POTS_COOKED = 20      // some practice, with most of it still to earn

/**
 * Only in HearthCraft Test. Writes the save the first time the app starts, and heals everyone each
 * time after that, so losing doesn't mean a two-hour wait before the next try.
 *
 * It's a content provider because Android starts those before anything else in the app. It holds no content.
 */
class PlaytestSave : ContentProvider() {

    override fun onCreate(): Boolean {
        val context = requireNotNull(context)
        val db = DatabaseModule.provideDatabase(context)
        try {
            runBlocking { prepare(db, GameDataRepository(context)) }
        } finally {
            db.close()
        }
        return true
    }

    private suspend fun prepare(db: HearthCraftDatabase, gameData: GameDataRepository) = db.withTransaction {
        val company = gameData.bands.single().id
        val members = chosenMembers(gameData.bandMembers, company, FIGHTER)
        if (db.playerStateDao().get() != null) {
            members.forEach { db.bandMemberStateDao().healWound(it.id) }
            return@withTransaction
        }

        val meals = gameData.recipes.filter { it.recipeClass == FOOD_CLASS }
        val dishes = meals.map { it.id }
        db.playerStateDao().upsert(PlayerState(
            chosenBandId = company,
            fighterBuild = FIGHTER,
            money = GOLD,
            forecast = forecast(gameData.land).joinToString(","),
            discoveredRecipeIds = dishes.joinToString(","),
            timesCooked = dishes.joinToString(",") { "$it:$POTS_COOKED" }
        ))
        val combatXp = (1 until COMPANY_LEVEL).sumOf { xpToNextCombatLevel(it) }
        members.forEach { db.bandMemberStateDao().upsert(BandMemberState(memberId = it.id, combatXp = combatXp)) }
        dishes.forEach { db.preparedFoodDao().upsert(PreparedFood(it, Grade.FINE.ordinal, MEALS_OF_EACH)) }
        db.gardenBedDao().upsert(GardenBed(id = 0, gameData.garden.startingCrop, readyAt = gameData.garden.stopsToGrow))
        meals.flatMap { it.ingredients }.forEach { db.inventoryDao().upsert(InventoryItem(it.id, STOCK_OF_EACH)) }
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?): Int = 0
}
