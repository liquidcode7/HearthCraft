package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.EncounterSession
import com.liquidcode7.hearthcraft.data.db.EncounterTicks
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.HohCookingSession
import com.liquidcode7.hearthcraft.data.db.MissionSession
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.dao.CookingSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.EncounterSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.EncounterTicksDao
import com.liquidcode7.hearthcraft.data.db.dao.GatheringSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.HohCookingSessionDao
import com.liquidcode7.hearthcraft.data.db.dao.MissionSessionDao
import com.liquidcode7.hearthcraft.data.model.HarvestItem
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepository @Inject constructor(
    private val gatheringDao: GatheringSessionDao,
    private val cookingDao: CookingSessionDao,
    private val missionDao: MissionSessionDao,
    private val encounterDao: EncounterSessionDao,
    private val ticksDao: EncounterTicksDao,
    private val hohCookingDao: HohCookingSessionDao,
    private val transactions: Transactions,
) {
    fun observeGathering(): Flow<GatheringSession?> = gatheringDao.observe()
    fun observeMission(bandId: String): Flow<MissionSession?> = missionDao.observe(bandId)
    fun observeEncounter(bandId: String): Flow<EncounterSession?> = encounterDao.observe(bandId)
    fun observeEncounterTicks(bandId: String): Flow<EncounterTicks?> = ticksDao.observe(bandId)

    suspend fun activeGathering(): GatheringSession? = gatheringDao.get()
    suspend fun activeMission(bandId: String): MissionSession? = missionDao.get(bandId)
    suspend fun activeEncounter(bandId: String): EncounterSession? = encounterDao.get(bandId)

    suspend fun startGathering(session: GatheringSession) = gatheringDao.start(session)
    suspend fun clearGathering() = gatheringDao.clear()

    fun observeCookingSlot(slot: Int): Flow<CookingSession?> = cookingDao.observeSlot(slot)
    suspend fun activeCookingSlot(slot: Int): CookingSession? = cookingDao.getSlot(slot)
    suspend fun startCookingInSlot(session: CookingSession) = cookingDao.start(session)
    suspend fun clearCookingSlot(slot: Int) = cookingDao.clearSlot(slot)

    suspend fun startMission(session: MissionSession) = missionDao.start(session)
    suspend fun clearMission(bandId: String) = missionDao.clear(bandId)

    suspend fun startEncounter(session: EncounterSession) = encounterDao.upsert(session)
    suspend fun clearEncounter(bandId: String) = encounterDao.clear(bandId)

    suspend fun saveTicks(ticks: EncounterTicks) = ticksDao.upsert(ticks)
    suspend fun clearTicks(bandId: String) = ticksDao.delete(bandId)

    fun observeHohCookingSession(): Flow<HohCookingSession?> = hohCookingDao.observe()
    suspend fun activeHohCookingSession(): HohCookingSession? = hohCookingDao.get()
    suspend fun startHohCooking(session: HohCookingSession) = hohCookingDao.start(session)
    suspend fun clearHohCookingSession() = hohCookingDao.clear()

    // ── Paying out ────────────────────────────────────────────────────────────
    // Android runs a background job again if the app dies before the job reports back.
    // So each finish checks that its session is still waiting for that exact job, then
    // pays and closes the session as one save. Returns false if there was nothing to pay.

    suspend fun finishCooking(slot: Int, workId: String, pay: suspend () -> Unit): Boolean =
        transactions.run {
            if (cookingDao.getSlot(slot)?.workRequestId != workId) return@run false
            pay()
            cookingDao.clearSlot(slot)
            true
        }

    suspend fun finishHohCooking(workId: String, pay: suspend () -> Unit): Boolean =
        transactions.run {
            if (hohCookingDao.get()?.workRequestId != workId) return@run false
            pay()
            hohCookingDao.clear()
            true
        }

    suspend fun finishEncounter(bandId: String, workId: String, pay: suspend () -> Unit): Boolean =
        transactions.run {
            if (encounterDao.get(bandId)?.workRequestId != workId) return@run false
            pay()
            encounterDao.clear(bandId)
            true
        }

    // The session stays open, holding the haul, until the player collects it.
    suspend fun finishForage(workId: String, harvestJson: String, pay: suspend () -> Unit): Boolean =
        transactions.run {
            val session = gatheringDao.get()
            if (session?.workRequestId != workId || session.pendingResultJson != null) return@run false
            pay()
            gatheringDao.setPendingResult(harvestJson)
            true
        }

    /** Hands the haul to [store] and closes the session as one save. */
    suspend fun collectForage(store: suspend (List<HarvestItem>) -> Unit): List<HarvestItem> =
        transactions.run {
            val json = gatheringDao.get()?.pendingResultJson ?: return@run emptyList()
            val items = Json.decodeFromString<List<HarvestItem>>(json)
            store(items)
            gatheringDao.clear()
            items
        }
}
