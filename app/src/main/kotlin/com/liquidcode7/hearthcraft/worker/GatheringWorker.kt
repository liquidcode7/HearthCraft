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
import com.liquidcode7.hearthcraft.data.model.HarvestItem
import com.liquidcode7.hearthcraft.data.model.afterTrip
import com.liquidcode7.hearthcraft.data.model.qualityFound
import com.liquidcode7.hearthcraft.data.model.weatherAfter
import com.liquidcode7.hearthcraft.data.repository.FieldBookRepository
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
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
    private val fieldBook: FieldBookRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val trip = sessions.activeGathering()?.takeIf { it.workRequestId == id.toString() } ?: return Result.success()
        val place = gameData.land.places.find { it.id == trip.placeId } ?: return Result.failure()
        val ingredient = gameData.ingredients.find { it.id == place.ingredientId } ?: return Result.failure()
        val page = fieldBook.page(ingredient.id)

        val find = HarvestItem(
            ingredientId = ingredient.id,
            name = ingredient.name,
            quantity = gameData.land.haul,
            rarity = ingredient.rarity,
            grade = qualityFound(place, page, trip.weather).ordinal
        )
        val paid = sessions.finishForage(id.toString(), Json.encodeToString(listOf(find))) {
            fieldBook.write(afterTrip(place, page, trip.weather))
            player.moveWeather { weatherAfter(gameData.land, it) }
            player.addGatheringXp(PlayerRepository.XP_GATHER_SESSION)   // still sets garden yields, until the new garden
        }
        if (paid) notify("You're home", "${place.name}: tap to see what you found.", NOTIFICATION_ID)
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
