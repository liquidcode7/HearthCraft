package com.liquidcode7.hearthcraft.worker

import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import java.util.UUID
import com.liquidcode7.hearthcraft.data.db.xpFromPractice
import com.liquidcode7.hearthcraft.data.db.OLD_BATCH_TAUGHT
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
import com.liquidcode7.hearthcraft.data.model.ashFrom
import com.liquidcode7.hearthcraft.data.model.cooked
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.withSoil
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.SessionRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/** Every batch made this many before 0.37. One could still be cooking. */
const val SERVINGS_BEFORE = 2

/** How a batch will turn out. It's settled the moment it goes on, so restarting the app can't roll it again. */
data class Promised(val grade: Grade, val xp: Int, val servings: Int)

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

        val servings = inputData.getInt(KEY_SERVINGS, SERVINGS_BEFORE)
        val paid = sessions.finishCooking(slot, id.toString()) { batch ->
            repeat(servings) { inventory.addPreparedFood(dish.id, dishGrade, batch.extras) }
            val extra = gameData.extras.find { it.id == batch.extras }
            if (extra != null) player.changeHome { it.cooked(extra) }
            player.learn(dish.id, inputData.getInt(KEY_XP, xpFromOlderVersion()))
            player.potIsDone(dish.id, dishGrade, servings, batch.extras)
            if (dishGrade >= Grade.SUPERB.ordinal && dish.recipeClass == FOOD_CLASS) player.cookedSuperb(dish.landId, servings)
            player.get()?.home?.let { home ->
                val ash = gameData.landOf(home).leafGround?.ashFrom(home).orEmpty()
                if (ash.isNotEmpty() && dish.recipeClass == FOOD_CLASS) player.changeHome { it.withSoil(ash) }
            }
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
        private const val SERVINGS_TAG = "servings:"

        /** What a waiting batch will come out as, or null for one started before it was tagged. */
        fun promised(tags: Set<String>): Promised? {
            fun number(tag: String) = tags.firstNotNullOfOrNull { it.removePrefix(tag).takeIf { rest -> rest != it }?.toIntOrNull() }
            return Promised(
                Grade.fromOrdinal(number(GRADE_TAG) ?: return null), number(XP_TAG) ?: return null, number(SERVINGS_TAG) ?: SERVINGS_BEFORE
            )
        }

        const val KEY_RECIPE_ID  = "recipeId"
        const val KEY_SLOT       = "slot"
        const val KEY_DISH_GRADE = "dishGrade"
        const val KEY_XP         = "xp"
        const val KEY_SERVINGS   = "servings"
        const val KEY_LEARNED    = "learned"    // what 0.32 sent: practice
        const val KEY_OLD_PRACTICE = "practice" // what came before that: how many batches it counted as
        const val NOTIFICATION_ID = 2

        /** [id] is only given to change a batch that's already cooking. */
        fun buildRequest(
            recipeId: String, durationMs: Long, slot: Int, promised: Promised, id: UUID = UUID.randomUUID()
        ): OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<CookingWorker>()
                .setId(id)
                .addTag("$GRADE_TAG${promised.grade.ordinal}")
                .addTag("$XP_TAG${promised.xp}")
                .addTag("$SERVINGS_TAG${promised.servings}")
                .setInputData(workDataOf(
                    KEY_RECIPE_ID  to recipeId,
                    KEY_SLOT       to slot,
                    KEY_DISH_GRADE to promised.grade.ordinal,
                    KEY_XP         to promised.xp,
                    KEY_SERVINGS   to promised.servings
                ))
                .setInitialDelay(durationMs, TimeUnit.MILLISECONDS)
                .build()
    }
}
