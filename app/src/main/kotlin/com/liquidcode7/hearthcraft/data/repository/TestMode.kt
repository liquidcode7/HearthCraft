package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.Supper
import com.liquidcode7.hearthcraft.data.model.isOpen
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.worker.ArrivalWorker
import com.liquidcode7.hearthcraft.data.model.xpToNextCombatLevel
import com.liquidcode7.hearthcraft.data.model.levelForCombatXp
import com.liquidcode7.hearthcraft.data.model.plus
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.COOKING_PLACES
import com.liquidcode7.hearthcraft.data.model.Brewery
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkInfo
import androidx.work.WorkRequest
import com.liquidcode7.hearthcraft.worker.WoundRecoveryWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.liquidcode7.hearthcraft.worker.EncounterWorker
import com.liquidcode7.hearthcraft.worker.GatheringWorker
import com.liquidcode7.hearthcraft.worker.CookingWorker
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import android.content.Context
import androidx.work.WorkManager
import androidx.work.await
import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.dao.GardenBedDao
import com.liquidcode7.hearthcraft.data.db.dao.PipeWeedDao
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.model.Growth
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.worker.recoveryWorkName
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

private const val TIMES_FASTER = 60             // an hour takes a minute
private const val STOCK_GOLD = 200
private const val STOCK_OF_EACH = 10
private const val MEALS_OF_EACH = 4
private const val ADD_INS_OF_EACH = 2
private const val DRAUGHTS_TO_TRY = 4
private const val SHORTEST_MS = 1_000L
private const val LONG_AGO_MS = 30 * 24 * HOUR_MS   // older than anything in the game ages for

/** For trying things out without the wait. It's off until the player turns it on, and it isn't part of the save. */
@Singleton
class TestMode @Inject constructor(
    @ApplicationContext private val context: Context,
    private val garden: GardenBedDao,
    private val pipeWeed: PipeWeedDao,
    private val player: PlayerRepository,
    private val band: BandRepository,
    private val inventory: InventoryRepository,
    private val guests: InnRepository,
    private val sessions: SessionRepository,
    private val gameData: GameDataRepository,
    private val transactions: Transactions,
    private val lostTimers: LostTimers
) {
    private val settings = context.getSharedPreferences("test_mode", Context.MODE_PRIVATE)
    private val _isFast = MutableStateFlow(settings.getBoolean("fast_timers", false))
    val isFast: StateFlow<Boolean> = _isFast.asStateFlow()

    /** Turning it on also speeds up whatever is already running. Turning it off doesn't slow anything down again. */
    suspend fun setFast(isOn: Boolean, now: Long = System.currentTimeMillis()) {
        settings.edit().putBoolean("fast_timers", isOn).apply()
        _isFast.value = isOn
        if (isOn) speedUp(now)
    }

    private val work get() = WorkManager.getInstance(context)

    /** How long a timer starting now should run. */
    fun timer(normalMs: Long): Long = timerMs(normalMs, isFast.value)

    /** A number that changes once a day, for what can only happen once a day. With fast timers a day is 24 minutes. */
    fun today(now: Long = System.currentTimeMillis()): Long = dayNumber(now, isFast.value)

    /**
     * Ends every wait: batches, the day out, the fight, beds, jars, casks, rests, and the day's wait to look for yeast.
     * A running job is brought forward, so it still pays out once and the same as it would have.
     */
    suspend fun finishWaiting(now: Long = System.currentTimeMillis()) {
        val resting = band.observeMemberStates().first().filter { it.woundStatus == "wounded" }.map { it.memberId }
        resting.forEach { work.cancelUniqueWork(recoveryWorkName(it)).await() }
        transactions.run {
            garden.getAll().forEach { garden.upsert(it.ripe(now)) }
            pipeWeed.beds().forEach { pipeWeed.saveBed(it.ripe(now)) }
            pipeWeed.jars().forEach { pipeWeed.saveJar(it.aged(now)) }
            player.changeEveryBrewery { it.over(now) }
            player.canLookForYeast()
            player.changeHome { home ->
                home.copy(readyAt = home.readyAt.mapValues { minOf(it.value, now) }, supper = home.supper?.over(now), aleBook = home.aleBook.map { it.copy(jugAt = minOf(it.jugAt, now)) }, fetching = home.fetching?.let { it.copy(backAt = minOf(it.backAt, now)) }, inns = home.inns.mapValues { (_, inn) -> inn.copy(supper = inn.supper?.over(now), lamp = inn.lamp?.let { it.copy(readyAt = minOf(it.readyAt, now)) }) }, journey = home.journey?.let { it.copy(arrivesAt = minOf(it.arrivesAt, now)) })
            }
            ArrivalWorker.cancel(context)
            resting.forEach { band.healWound(it) }
            val home = player.get()?.home ?: Household()
            val inn = gameData.innOf(home)
            if (inn.isOpen(gameData.landOf(home), home.done)) guests.welcomeGuest(inn, gameData.recipes)
        }
        hurryCooking(now, ::noTime)
        hurryDayOut(now, ::noTime)
        hurryFight(now, ::noTime)
    }

    /** Gold, and plenty of everything to cook with and send. */
    suspend fun stockUp() = transactions.run {
        player.addMoney(STOCK_GOLD)
        val known = player.getDiscoveredRecipeIds()
        gameData.recipes.filter { it.recipeClass != FOOD_CLASS }.flatMap { it.ingredients }.forEach { inventory.addIngredient(it.id, STOCK_OF_EACH) }
        gameData.recipes.filter { it.recipeClass == FOOD_CLASS && it.id in known }.forEach { dish ->
            dish.ingredients.forEach { inventory.addIngredient(it.id, STOCK_OF_EACH) }
            listOf(Grade.FINE, Grade.SUPERB).forEach { grade -> repeat(MEALS_OF_EACH) { inventory.addPreparedFood(dish.id, grade.ordinal) } }
        }
        player.changeHome { home -> home.copy(addIns = gameData.addIns.fold(home.addIns) { shelf, addIn -> shelf.plus(addIn.id, ADD_INS_OF_EACH) }, brewed = gameData.draughts.fold(home.brewed) { shelf, draught -> shelf.plus(draught.id, DRAUGHTS_TO_TRY) }) }
    }

    /** Takes everyone up one level. */
    suspend fun train() = transactions.run {
        val company = player.get()?.chosenBandId ?: return@run
        val xp = band.observeMemberStates().first().maxOfOrNull { it.combatXp } ?: 0
        band.grantCombatXp(company, xpToNextLevelFrom(xp))
    }

    /** A different playthrough's luck for everyone, from level 1, even levels from before they rolled. */
    suspend fun rollLevelsAgain() = transactions.run { player.changeHome { it.copy(growth = Growth(Random.nextLong())) } }

    private fun Brewery.over(now: Long) = copy(casks = casks.map { it.copy(filledAt = minOf(it.filledAt, now - LONG_AGO_MS)) }, orderFrom = 0)
    private fun Supper.over(now: Long) = copy(readyAt = minOf(readyAt, now))

    private suspend fun speedUp(now: Long) {
        transactions.run {
            garden.getAll().forEach { garden.upsert(it.hurried(now, ::timer)) }
            pipeWeed.beds().forEach { pipeWeed.saveBed(it.hurried(now, ::timer)) }
            player.changeHome { it.hurried(now, ::timer) }
            player.get()?.home?.journey?.takeIf { it.arrivesAt > now }?.let { ArrivalWorker.tellIn(context, it.arrivesAt - now) }
        }
        hurryCooking(now, ::timer)
        hurryDayOut(now, ::timer)
        hurryFight(now, ::timer)
        band.observeMemberStates().first().filter { it.woundStatus == "wounded" }.forEach { member ->
            val left = timer((member.woundedSinceMs + member.woundedDurationMs - now).coerceAtLeast(0))
            transactions.run {
                band.woundMember(member.memberId, grievous = false, durationMs = left)
                work.enqueueUniqueWork(recoveryWorkName(member.memberId), ExistingWorkPolicy.REPLACE, WoundRecoveryWorker.buildRequest(member.memberId, left)).await()
            }
        }
    }

    private suspend fun waiting(id: UUID): WorkInfo? = work.getWorkInfoByIdFlow(id).first()?.takeIf { it.state == WorkInfo.State.ENQUEUED }

    /** The delay that makes a job run at [at]. Android counts it from when the job was first queued, not from now. */
    private fun WorkInfo.delayToRunAt(at: Long): Long = (initialDelayMillis + at - nextScheduleTimeMillis).coerceAtLeast(0)

    /** Changes nothing if the job has already run. */
    private suspend fun bringForward(job: WorkRequest) {
        withContext(Dispatchers.IO) { work.updateWork(job).get() }
    }

    /** [newWait] turns the time that was left into the time that's left now. */
    private suspend fun hurryCooking(now: Long, newWait: (Long) -> Long) {
        for (slot in 0 until COOKING_PLACES) {
            val batch = sessions.activeCookingSlot(slot) ?: continue
            val id = UUID.fromString(batch.workRequestId)
            val job = waiting(id)
            val promised = job?.let { CookingWorker.promised(it.tags) }
            val startedAt = startedAtFor(batch.startedAtMs, batch.durationMs, now, newWait)
            val doneAt = startedAt + batch.durationMs
            // Its job is lost, or started before 0.36 and can't say what it would have been. It comes out Fine.
            if (promised == null) {
                if (work.getWorkInfoByIdFlow(id).first()?.state != WorkInfo.State.RUNNING) lostTimers.replaceBatch(batch, startedAt, doneAt - now, fineBatch(gameData.cooking))
                continue
            }
            transactions.run {
                if (sessions.activeCookingSlot(slot) == batch) sessions.startCookingInSlot(batch.copy(startedAtMs = startedAt))
            }
            bringForward(CookingWorker.buildRequest(batch.recipeId, job.delayToRunAt(doneAt), slot, promised, id))
        }
    }

    private suspend fun hurryDayOut(now: Long, newWait: (Long) -> Long) {
        val outing = sessions.activeGathering()?.takeIf { it.pendingResultJson == null } ?: return
        val id = UUID.fromString(outing.workRequestId)
        val job = waiting(id) ?: return
        val startedAt = startedAtFor(outing.startedAtMs, outing.durationMs, now, newWait)
        transactions.run {
            if (sessions.activeGathering() == outing) sessions.startGathering(outing.copy(startedAtMs = startedAt))
        }
        bringForward(GatheringWorker.buildRequest(job.delayToRunAt(startedAt + outing.durationMs), id))
    }

    private suspend fun hurryFight(now: Long, newWait: (Long) -> Long) {
        val fight = sessions.activeEncounter(player.get()?.chosenBandId ?: return)?.takeIf { !it.isPaused } ?: return
        val id = UUID.fromString(fight.workRequestId)
        val job = waiting(id) ?: return
        val startedAt = startedAtFor(fight.startedAtMs, fight.durationMs, now, newWait)
        transactions.run {
            if (sessions.activeEncounter(fight.bandId) == fight) sessions.startEncounter(fight.copy(startedAtMs = startedAt))
        }
        bringForward(EncounterWorker.buildRequest(fight.encounterId, fight.bandId, job.delayToRunAt(startedAt + fight.durationMs), id))
    }
}

private fun noTime(@Suppress("UNUSED_PARAMETER") left: Long): Long = 0

/** Moves a timer's start back, so what's left of it becomes [newWait] of what was left. Its length stays the same. */
internal fun startedAtFor(startedAt: Long, durationMs: Long, now: Long, newWait: (Long) -> Long): Long =
    now + newWait((startedAt + durationMs - now).coerceAtLeast(0)) - durationMs

internal fun dayNumber(now: Long, isFast: Boolean): Long =
    if (isFast) now / timerMs(24 * HOUR_MS, isFast = true) else Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

internal fun timerMs(normalMs: Long, isFast: Boolean): Long =
    if (isFast) (normalMs / TIMES_FASTER).coerceIn(minOf(SHORTEST_MS, normalMs), normalMs) else normalMs

/** What someone with [xp] still needs for their next level. */
internal fun xpToNextLevelFrom(xp: Int): Int {
    val level = levelForCombatXp(xp)
    return (1..level).sumOf { xpToNextCombatLevel(it) } - xp
}

/** Shortens what's left until [readyAt]. One that's already ready stays as it was. */
private fun sooner(readyAt: Long, now: Long, newWait: (Long) -> Long): Long = if (readyAt <= now) readyAt else now + newWait(readyAt - now)

internal fun GardenBed.hurried(now: Long, newWait: (Long) -> Long): GardenBed = copy(readyAt = sooner(readyAt, now, newWait))
internal fun LeafBed.hurried(now: Long, newWait: (Long) -> Long): LeafBed = copy(readyAt = sooner(readyAt, now, newWait))
internal fun Household.hurried(now: Long, newWait: (Long) -> Long): Household = copy(
    readyAt = readyAt.mapValues { sooner(it.value, now, newWait) },
    supper = supper?.hurried(now, newWait),
    inns = inns.mapValues { (_, inn) -> inn.copy(supper = inn.supper?.hurried(now, newWait), lamp = inn.lamp?.let { it.copy(readyAt = sooner(it.readyAt, now, newWait)) }) },
    journey = journey?.let { it.copy(arrivesAt = sooner(it.arrivesAt, now, newWait)) },
    fetching = fetching?.let { it.copy(backAt = sooner(it.backAt, now, newWait)) }
)
private fun Supper.hurried(now: Long, newWait: (Long) -> Long): Supper = copy(readyAt = sooner(readyAt, now, newWait))
internal fun GardenBed.ripe(now: Long): GardenBed = if (ingredientId == null) this else copy(readyAt = minOf(readyAt, now))
internal fun LeafBed.ripe(now: Long): LeafBed = if (leafId == null) this else copy(readyAt = minOf(readyAt, now))
internal fun LeafJar.aged(now: Long): LeafJar = copy(filledAt = minOf(filledAt, now - LONG_AGO_MS))
