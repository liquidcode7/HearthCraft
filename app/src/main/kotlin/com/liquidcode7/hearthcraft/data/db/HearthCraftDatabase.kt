package com.liquidcode7.hearthcraft.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.liquidcode7.hearthcraft.data.db.dao.BandMemberStateDao
import com.liquidcode7.hearthcraft.data.db.dao.CombatReportDao
import com.liquidcode7.hearthcraft.data.db.dao.CookingSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.EncounterSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.FieldNoteDao
import com.liquidcode7.hearthcraft.data.db.dao.GatheringSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.GardenBedDao
import com.liquidcode7.hearthcraft.data.db.dao.EncounterTicksDao
import com.liquidcode7.hearthcraft.data.db.dao.HohCookingSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.HohSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.InventoryDao
import com.liquidcode7.hearthcraft.data.db.dao.PackedMealDao
import com.liquidcode7.hearthcraft.data.db.dao.PipeWeedDao
import com.liquidcode7.hearthcraft.data.db.dao.PlayerStateDao
import com.liquidcode7.hearthcraft.data.db.dao.PreparedFoodDao
import com.liquidcode7.hearthcraft.data.db.dao.SeedStockDao

@Database(
    entities = [
        PlayerState::class,
        InventoryItem::class,
        PreparedFood::class,
        GatheringSession::class,
        CookingSession::class,
        EncounterSession::class,
        BandMemberState::class,
        SeedStock::class,
        GardenBed::class,
        CombatReport::class,
        HohSession::class,
        EncounterTicks::class,
        HohCookingSession::class,
        FieldNote::class,
        PackedMeal::class,
        LeafBed::class,
        LeafJar::class,
    ],
    version = 45,
    exportSchema = true
)
abstract class HearthCraftDatabase : RoomDatabase() {
    abstract fun playerStateDao(): PlayerStateDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun preparedFoodDao(): PreparedFoodDao
    abstract fun packedMealDao(): PackedMealDao
    abstract fun gatheringSessionDao(): GatheringSessionDao
    abstract fun cookingSessionDao(): CookingSessionDao
    abstract fun encounterSessionDao(): EncounterSessionDao
    abstract fun bandMemberStateDao(): BandMemberStateDao
    abstract fun seedStockDao(): SeedStockDao
    abstract fun gardenBedDao(): GardenBedDao
    abstract fun combatReportDao(): CombatReportDao
    abstract fun hohSessionDao(): HohSessionDao
    abstract fun encounterTicksDao(): EncounterTicksDao
    abstract fun hohCookingSessionDao(): HohCookingSessionDao
    abstract fun pipeWeedDao(): PipeWeedDao
    abstract fun fieldNoteDao(): FieldNoteDao
}
