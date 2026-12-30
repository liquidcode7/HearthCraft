package com.liquidcode7.hearthcraft.di

import com.liquidcode7.hearthcraft.data.db.ADD_BED_LAND
import com.liquidcode7.hearthcraft.data.db.PRACTICE_TO_XP
import com.liquidcode7.hearthcraft.data.db.ADD_ALE_COMPETITION
import com.liquidcode7.hearthcraft.data.db.ADD_FIGHT_DETAIL
import com.liquidcode7.hearthcraft.data.db.ADD_HOUSEHOLD
import com.liquidcode7.hearthcraft.data.db.ADD_LESSONS
import android.content.Context
import androidx.room.Room
import com.liquidcode7.hearthcraft.data.db.ADD_FATE
import com.liquidcode7.hearthcraft.data.db.ADD_ALE_STEPS
import com.liquidcode7.hearthcraft.data.db.ADD_LEAF_AND_ALE
import com.liquidcode7.hearthcraft.data.db.ADD_FINISHED_POTS
import com.liquidcode7.hearthcraft.data.db.ADD_LAST_CROP
import com.liquidcode7.hearthcraft.data.db.ADD_PACKED_MEALS
import com.liquidcode7.hearthcraft.data.db.ADD_EXTRAS
import com.liquidcode7.hearthcraft.data.db.ADD_LEAF_BED_LAND
import com.liquidcode7.hearthcraft.data.db.ADD_PAUSE
import com.liquidcode7.hearthcraft.data.db.HearthCraftDatabase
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
import com.liquidcode7.hearthcraft.data.db.RoomTransactions
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.repository.AndroidJobs
import com.liquidcode7.hearthcraft.data.repository.Jobs
import com.liquidcode7.hearthcraft.data.repository.databaseName
import com.liquidcode7.hearthcraft.data.repository.openSave
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): HearthCraftDatabase =
        Room.databaseBuilder(context, HearthCraftDatabase::class.java, databaseName(openSave(context)))
            .addMigrations(ADD_PACKED_MEALS, ADD_LAST_CROP, ADD_FATE, ADD_FINISHED_POTS, ADD_LEAF_AND_ALE, ADD_ALE_STEPS, ADD_LESSONS, PRACTICE_TO_XP, ADD_ALE_COMPETITION, ADD_HOUSEHOLD, ADD_FIGHT_DETAIL, ADD_BED_LAND, ADD_PAUSE, ADD_LEAF_BED_LAND, ADD_EXTRAS)
            // Saves from any other version are wiped, not upgraded, while the redesign is being built.
            .fallbackToDestructiveMigration(true)
            .build()

    @Provides
    @Singleton
    fun provideTransactions(db: HearthCraftDatabase): Transactions = RoomTransactions(db)

    @Provides fun provideJobs(jobs: AndroidJobs): Jobs = jobs

    @Provides fun providePlayerStateDao(db: HearthCraftDatabase): PlayerStateDao = db.playerStateDao()
    @Provides fun provideInventoryDao(db: HearthCraftDatabase): InventoryDao = db.inventoryDao()
    @Provides fun providePreparedFoodDao(db: HearthCraftDatabase): PreparedFoodDao = db.preparedFoodDao()
    @Provides fun providePackedMealDao(db: HearthCraftDatabase): PackedMealDao = db.packedMealDao()
    @Provides fun provideGatheringSessionDao(db: HearthCraftDatabase): GatheringSessionDao = db.gatheringSessionDao()
    @Provides fun provideCookingSessionDao(db: HearthCraftDatabase): CookingSessionDao = db.cookingSessionDao()
    @Provides fun provideBandMemberStateDao(db: HearthCraftDatabase): BandMemberStateDao = db.bandMemberStateDao()
    @Provides fun provideSeedStockDao(db: HearthCraftDatabase): SeedStockDao = db.seedStockDao()
    @Provides fun provideGardenBedDao(db: HearthCraftDatabase): GardenBedDao = db.gardenBedDao()
    @Provides fun provideEncounterSessionDao(db: HearthCraftDatabase): EncounterSessionDao = db.encounterSessionDao()
    @Provides fun provideCombatReportDao(db: HearthCraftDatabase): CombatReportDao = db.combatReportDao()
    @Provides fun provideHohSessionDao(db: HearthCraftDatabase): HohSessionDao = db.hohSessionDao()
    @Provides fun provideEncounterTicksDao(db: HearthCraftDatabase): EncounterTicksDao = db.encounterTicksDao()
    @Provides fun provideHohCookingSessionDao(db: HearthCraftDatabase): HohCookingSessionDao = db.hohCookingSessionDao()
    @Provides fun providePipeWeedDao(db: HearthCraftDatabase): PipeWeedDao = db.pipeWeedDao()
    @Provides fun provideFieldNoteDao(db: HearthCraftDatabase): FieldNoteDao = db.fieldNoteDao()
}
