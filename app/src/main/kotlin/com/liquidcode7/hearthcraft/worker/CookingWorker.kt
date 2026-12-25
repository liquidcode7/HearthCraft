package com.liquidcode7.hearthcraft.worker

import com.liquidcode7.hearthcraft.data.model.SERVINGS_PER_POT
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.liquidcode7.hearthcraft.HearthCraftApp
import com.liquidcode7.hearthcraft.MainActivity
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/** Whether the pot was cooked with care, and how that went. */
enum class Care { NONE, WORKED, MISSED }

@HiltWorker
class CookingWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val gameData: GameDataRepository,
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val sessions: SessionRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val recipeId = inputData.getString(KEY_RECIPE_ID) ?: return Result.failure()
        val staple = inputData.getString(KEY_STAPLE) ?: return Result.failure()
        val dish = gameData.recipes.find { it.id == recipeId } ?: return Result.failure()
        val slot = inputData.getInt(KEY_SLOT, 0)
        val dishGrade = inputData.getInt(KEY_DISH_GRADE, 0)

        var isDiscovery = false
        val paid = sessions.finishCooking(slot, id.toString()) {
            repeat(SERVINGS_PER_POT) { inventory.addPreparedFood(dish.id, dishGrade) }
            player.addCompost(gameData.garden.compostPerPot)
            isDiscovery = player.learnFromPot(dish, staple)
            player.addCookingXp(PlayerRepository.XP_COOK + if (isDiscovery) PlayerRepository.XP_COOK_DISCOVERY else 0)
        }
        if (paid) {
            val title = if (isDiscovery) "You worked out a new dish" else "Cooking complete"
            val quality = Grade.fromOrdinal(dishGrade).displayName
            val text = when (Care.valueOf(inputData.getString(KEY_CARE) ?: Care.NONE.name)) {
                Care.NONE -> "${dish.name} is ready."
                Care.WORKED -> "Your practice paid off. ${dish.name} came out $quality."
                Care.MISSED -> "Your practice didn't pay off this time. ${dish.name} came out $quality."
            }
            notify(title, text, NOTIFICATION_ID + slot)
        }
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
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not yet granted — notification skipped silently
        }
    }

    companion object {
        const val KEY_RECIPE_ID  = "recipeId"
        const val KEY_STAPLE     = "staple"
        const val KEY_SLOT       = "slot"
        const val KEY_DISH_GRADE = "dishGrade"
        const val KEY_CARE       = "care"
        const val NOTIFICATION_ID = 2

        fun buildRequest(
            recipeId: String, staple: String, durationMs: Long, slot: Int, dishGrade: Grade, care: Care
        ): OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<CookingWorker>()
                .setInputData(workDataOf(
                    KEY_RECIPE_ID  to recipeId,
                    KEY_STAPLE     to staple,
                    KEY_SLOT       to slot,
                    KEY_DISH_GRADE to dishGrade.ordinal,
                    KEY_CARE       to care.name
                ))
                .setInitialDelay(durationMs, TimeUnit.MILLISECONDS)
                .build()
    }
}
