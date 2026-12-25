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
import com.liquidcode7.hearthcraft.data.model.GARDEN_STOP
import com.liquidcode7.hearthcraft.data.model.HarvestItem
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.betterChance
import com.liquidcode7.hearthcraft.data.model.dayOut
import com.liquidcode7.hearthcraft.data.model.forecast
import com.liquidcode7.hearthcraft.data.repository.FieldBookRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.GardenRepository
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
    private val guests: InnRepository,
    private val garden: GardenRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val trip = sessions.activeGathering()?.takeIf { it.workRequestId == id.toString() } ?: return Result.success()
        val stops = Json.decodeFromString<List<Stop>>(trip.stopsJson)
        val chance = betterChance(gameData.land, player.get()?.gatheringLevel ?: 1)
        val (digging, walks) = stops.partition { it.placeId == GARDEN_STOP }
        val day = dayOut(gameData.land, walks, fieldBook.pages(), chance)
        val harvest = day.finds.map { find ->
            val ingredient = gameData.ingredients.first { it.id == find.ingredientId }
            HarvestItem(ingredient.id, ingredient.name, find.quantity, ingredient.rarity, find.grade.ordinal)
        }
        val paid = sessions.finishForage(id.toString(), Json.encodeToString(harvest)) {
            fieldBook.write(day.pages.values)
            player.startNewDay(forecast(gameData.land), stopsWalked = stops.size)
            garden.dig(gameData.garden, digging.size)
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
