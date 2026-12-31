package com.liquidcode7.hearthcraft.worker

import com.liquidcode7.hearthcraft.data.model.coinsFound
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import kotlin.random.Random
import com.liquidcode7.hearthcraft.data.model.stuckWithout
import com.liquidcode7.hearthcraft.data.model.withGift
import com.liquidcode7.hearthcraft.data.model.withVisits
import com.liquidcode7.hearthcraft.data.model.visitAll
import com.liquidcode7.hearthcraft.data.model.hiddenVisited
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.isOpen
import com.liquidcode7.hearthcraft.data.model.leaf
import com.liquidcode7.hearthcraft.data.model.leavesFound
import com.liquidcode7.hearthcraft.data.model.withPony
import com.liquidcode7.hearthcraft.data.model.plus
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.addInsFound
import com.liquidcode7.hearthcraft.data.model.SPICE_SHELF
import java.util.UUID
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import com.liquidcode7.hearthcraft.HearthCraftApp
import com.liquidcode7.hearthcraft.MainActivity
import com.liquidcode7.hearthcraft.data.model.Travels
import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.model.cuttings
import com.liquidcode7.hearthcraft.data.model.cuttingsWanted
import com.liquidcode7.hearthcraft.data.model.dayOut
import com.liquidcode7.hearthcraft.data.model.soilFrom
import com.liquidcode7.hearthcraft.data.model.stopsOf
import com.liquidcode7.hearthcraft.data.model.withSoil
import com.liquidcode7.hearthcraft.data.model.homecoming
import com.liquidcode7.hearthcraft.data.model.passingNow
import com.liquidcode7.hearthcraft.data.model.lookForYeast
import com.liquidcode7.hearthcraft.data.repository.FieldBookRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InnRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import com.liquidcode7.hearthcraft.data.repository.TestMode
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import androidx.hilt.work.HiltWorker
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

@HiltWorker
class GatheringWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val gameData: GameDataRepository,
    private val player: PlayerRepository,
    private val sessions: SessionRepository,
    private val fieldBook: FieldBookRepository,
    private val guests: InnRepository,
    private val inventory: InventoryRepository,
    private val testMode: TestMode
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val trip = sessions.activeGathering()?.takeIf { it.workRequestId == id.toString() } ?: return Result.success()
        val state = player.get() ?: return Result.success()
        val pantry = inventory.allIngredients().associate { it.ingredientId to it.quantity }
        val stops = stopsOf(trip)
        val before = Travels(fieldBook.pages(), countsFrom(state.explored), state.cuttings)
        // The land they set out in. Nobody can leave it until this day is over.
        val land = gameData.landOf(state.home)
        val canClip = gameData.ingredients.filter { it.cultivatable }.map { it.id }.toSet() + land.cuttingsWanted()
        val day = dayOut(land.withPony(gameData.house, state.home), stops, before, canClip, state.gatheringLevel)
        val today = testMode.today()
        val hidden = hiddenVisited(land, stops)
        val growable = gameData.ingredients.filter { it.cultivatable }.map { it.id }.toSet()
        // The same luck twice: once for what's shown, and once for what's saved.
        val luck = Random.nextLong()
        fun visitsFrom(home: Household) = visitAll(hidden, land, home, day.travels.clippings, growable, isStruck = day.sightId != null, Random(luck), stops)
        val visits = visitsFrom(state.home)
        val travels = day.travels.copy(clippings = day.travels.clippings + visits.mapNotNull { it.clipping })
        val sightId = day.sightId ?: land.sights.first().id.takeIf { visits.any { visit -> visit.isBeautiful } }
        val mustard = stuckWithout(gameData.errands, state.home) { id -> pantry[id] ?: 0 }
        val yeast = gameData.ale.lookForYeast(state, stops, land, today)
        val rare = if (SPICE_SHELF in state.home.built) addInsFound(land, stops) else emptyList()
        val coins = coinsFound(land, stops)
        val leaves = leavesFound(land, stops, state.home.leaves, state.gatheringLevel)
        val soil = land.leafGround?.soilFrom(stops, state.home).orEmpty()
        val home = homecoming(land, gameData.ingredients, day.copy(travels = travels, sightId = sightId), before.clippings, yeast.found, rare.mapNotNull { id -> gameData.addIns.find { it.id == id } }, leaves.mapNotNull(gameData.pipeWeed::leaf), gameData.recipes, soil, coins)
            .copy(passingId = land.passingNow(state.home.done)?.id.orEmpty())
            .withVisits(state.home, visits, gameData.ingredients, gameData.addIns)
            .withGift(gameData.errands.find { it.broughtIfStuck == mustard && mustard != null })
        val paid = sessions.finishForage(id.toString(), Json.encodeToString(home)) {
            fieldBook.write(day.travels.pages.values)
            player.remember(travels, sights = home.sightIds.size)
            player.changeHome { visitsFrom(it).lastOrNull()?.home ?: it }
            if (mustard != null) player.changeHome { it.copy(addIns = it.addIns.plus(mustard, 1)) }
            player.changeHome { rare.fold(it) { now, id -> now.copy(addIns = now.addIns.plus(id, 1)) }.copy(leaves = it.leaves + leaves, learned = it.learned + setOf(home.passingId).filter(String::isNotEmpty)).withSoil(soil) }
            if (coins > 0) player.addMoney(coins)
            if (yeast.didLook) player.lookedForYeast(yeast.found?.id, today)
            player.learnFrom(land, day.discovered)
            val inn = gameData.innIn(land)
            if (inn.isOpen(land, state.home.done)) guests.welcomeGuest(inn, gameData.recipes)
            player.addGatheringXp(PlayerRepository.XP_GATHER_STOP * stops.size)
        }
        if (paid) notify("You're home", "Tap to see what you found.", NOTIFICATION_ID)
        return Result.success()
    }

    private fun notify(title: String, text: String, id: Int) {
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext, id, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(applicationContext, HearthCraftApp.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(applicationContext).notify(id, notification)
        } catch (_: SecurityException) {}
    }

    companion object {
        const val NOTIFICATION_ID = 1

        fun buildRequest(durationMs: Long, id: UUID = UUID.randomUUID()): OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<GatheringWorker>()
                .setId(id)
                .setInitialDelay(durationMs, TimeUnit.MILLISECONDS)
                .build()
    }
}
