package com.liquidcode7.hearthcraft.worker

import java.util.UUID
import com.liquidcode7.hearthcraft.data.db.xpFromPractice
import com.liquidcode7.hearthcraft.data.db.OLD_BATCH_TAUGHT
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
        val dish = gameData.recipes.find { it.id == recipeId } ?: return Result.failure()
        val slot = inputData.getInt(KEY_SLOT, 0)
        val dishGrade = inputData.getInt(KEY_DISH_GRADE, 0)

        val paid = sessions.finishCooking(slot, id.toString()) {
            repeat(SERVINGS_PER_POT) { inventory.addPreparedFood(dish.id, dishGrade) }
            player.learn(dish.id, inputData.getInt(KEY_XP, xpFromOlderVersion()))
            player.potIsDone(dish.id, dishGrade)
        }
        if (paid) {
            val quality = Grade.fromOrdinal(dishGrade).displayName
            notify("Cooking complete", "${dish.name} came out $quality.", NOTIFICATION_ID + slot)
        }
        return Result.success()
    }

    /** For a batch that was already cooking when the game was updated. */
    private fun xpFromOlderVersion(): Int =
        xpFromPractice(inputData.getInt(KEY_LEARNED, inputData.getInt(KEY_OLD_PRACTICE, 0) * OLD_BATCH_TAUGHT))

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
        // Android won't hand back what a waiting job was given, only its tags. Test mode needs these to finish a batch early.
        private const val GRADE_TAG = "grade:"
        private const val XP_TAG    = "xp:"

        /** The quality and XP a waiting batch will come out with, or null for one started before it was tagged. */
        fun promised(tags: Set<String>): Pair<Grade, Int>? {
            fun number(tag: String) = tags.firstNotNullOfOrNull { it.removePrefix(tag).takeIf { rest -> rest != it }?.toIntOrNull() }
            return Grade.fromOrdinal(number(GRADE_TAG) ?: return null) to (number(XP_TAG) ?: return null)
        }

        const val KEY_RECIPE_ID  = "recipeId"
        const val KEY_SLOT       = "slot"
        const val KEY_DISH_GRADE = "dishGrade"
        const val KEY_XP         = "xp"
        const val KEY_LEARNED    = "learned"    // what 0.32 sent: practice
        const val KEY_OLD_PRACTICE = "practice" // what came before that: how many batches it counted as
        const val NOTIFICATION_ID = 2

        /** [id] is only given to change a batch that's already cooking. */
        fun buildRequest(
            recipeId: String, durationMs: Long, slot: Int, dishGrade: Grade, xp: Int, id: UUID = UUID.randomUUID()
        ): OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<CookingWorker>()
                .setId(id)
                .addTag("$GRADE_TAG${dishGrade.ordinal}")
                .addTag("$XP_TAG$xp")
                .setInputData(workDataOf(
                    KEY_RECIPE_ID  to recipeId,
                    KEY_SLOT       to slot,
                    KEY_DISH_GRADE to dishGrade.ordinal,
                    KEY_XP         to xp
                ))
                .setInitialDelay(durationMs, TimeUnit.MILLISECONDS)
                .build()
    }
}
