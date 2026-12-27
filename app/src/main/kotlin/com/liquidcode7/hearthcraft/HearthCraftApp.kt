package com.liquidcode7.hearthcraft

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.liquidcode7.hearthcraft.data.repository.clearIfAsked
import com.liquidcode7.hearthcraft.data.repository.openSave
import com.liquidcode7.hearthcraft.data.repository.saveFiles
import dagger.hilt.android.HiltAndroidApp
import java.io.File
import javax.inject.Inject

@HiltAndroidApp
class HearthCraftApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    private val save by lazy { openSave(this) }

    /** Android's folder for things that don't get backed up. WorkManager keeps its timers here, so each save gets its own. */
    override fun getNoBackupFilesDir(): File =
        saveFiles(this, super.getNoBackupFilesDir()).timersFolder(save).apply { mkdirs() }

    override fun onCreate() {
        clearIfAsked(this, saveFiles(this, super.getNoBackupFilesDir()))
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Session Updates",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifies when gathering, cooking, or missions complete"
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "hearthcraft_sessions"
    }
}
