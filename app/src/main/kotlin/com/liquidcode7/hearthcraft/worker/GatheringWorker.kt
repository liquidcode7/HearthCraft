package com.liquidcode7.hearthcraft.worker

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
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.Travels
import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.model.cuttings
import com.liquidcode7.hearthcraft.data.model.dayOut
import com.liquidcode7.hearthcraft.data.model.forecast
import com.liquidcode7.hearthcraft.data.model.homecoming
import com.liquidcode7.hearthcraft.data.repository.FieldBookRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InnRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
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
    private val guests: InnRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val trip = sessions.activeGathering()?.takeIf { it.workRequestId == id.toString() } ?: return Result.success()
        val state = player.get() ?: return Result.success()
        val stops = Json.decodeFromString<List<Stop>>(trip.stopsJson)
        val before = Travels(fieldBook.pages(), countsFrom(state.explored), countsFrom(state.timesGathered), state.cuttings)
        val canClip = gameData.ingredients.filter { it.cultivatable }.map { it.id }.toSet()
        val day = dayOut(gameData.land, stops, before, canClip)
        val home = homecoming(gameData.land, gameData.ingredients, day, before.clippings)
        val paid = sessions.finishForage(id.toString(), Json.encodeToString(home)) {
            fieldBook.write(day.travels.pages.values)
            player.remember(day.travels, sights = home.sightIds.size)
            player.startNewDay(forecast(gameData.land), stopsWalked = stops.size)
            guests.welcomeGuest(gameData.inns.first(), gameData.recipes)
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

        fun buildRequest(durationMs: Long): OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<GatheringWorker>()
                .setInitialDelay(durationMs, TimeUnit.MILLISECONDS)
                .build()
    }
}
