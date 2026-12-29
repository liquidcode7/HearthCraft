package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.dao.GardenBedDao
import com.liquidcode7.hearthcraft.data.db.dao.PipeWeedDao
import com.liquidcode7.hearthcraft.data.model.TestStart
import com.liquidcode7.hearthcraft.data.model.TestWorld
import com.liquidcode7.hearthcraft.data.model.combatXpForLevel
import com.liquidcode7.hearthcraft.data.model.from
import javax.inject.Inject

/** Moves a brand new game on to somewhere worth testing. */
class TestStarts @Inject constructor(
    private val gameData: GameDataRepository,
    private val player: PlayerRepository,
    private val band: BandRepository,
    private val garden: GardenBedDao,
    private val beds: GardenRepository,
    private val pipeWeed: PipeWeedDao,
    private val guests: InnRepository,
    private val testMode: TestMode,
    private val transactions: Transactions
) {
    val all: List<TestStart> get() = gameData.testStarts

    suspend fun moveOnTo(start: TestStart, bandId: String) = transactions.run {
        val world = TestWorld(
            gameData.lands, gameData.cooking, gameData.encounters, gameData.relics, gameData.ingredients,
            gameData.errands, gameData.house, gameData.inns.first().visitsToTrust, band.membersOf(bandId)
        )
        player.change { start.from(it, world) }
        val land = gameData.land(start.landId)
        player.discoverRecipes(land.teaches)
        guests.welcomeGuest(gameData.innIn(land), gameData.recipes)
        repeat(start.gardenBeds) { garden.upsert(GardenBed(id = it)) }
        beds.digFirstBed(land.id)
        repeat(start.leafBeds) { pipeWeed.saveBed(LeafBed(id = it)) }
        testMode.stockUp()
        // They're level 1 until now, so every level they get here rolls.
        band.grantCombatXp(bandId, combatXpForLevel(start.level))
    }
}
