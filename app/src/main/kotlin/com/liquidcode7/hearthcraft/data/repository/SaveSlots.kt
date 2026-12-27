package com.liquidcode7.hearthcraft.data.repository

import android.annotation.SuppressLint
import android.app.job.JobScheduler
import android.content.Context
import android.content.Intent
import com.liquidcode7.hearthcraft.MainActivity
import com.liquidcode7.hearthcraft.data.model.levelForCombatXp
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.system.exitProcess

private const val OPEN = "open"
private const val TO_CLEAR = "to_clear"

/** One line of the list of saves. [note] says where the game had got to, and is null for the open one. */
data class SaveSlot(val number: Int, val isOpen: Boolean, val isStarted: Boolean, val note: String?)

private fun settings(context: Context) = context.getSharedPreferences("saves", Context.MODE_PRIVATE)

/** Which save the game opens. It can only change by starting the game again. */
fun openSave(context: Context): Int = settings(context).getInt(OPEN, 1).takeIf { it in SAVES } ?: 1

/** [timers] is the phone's own folder for them, before a save has its say. */
internal fun saveFiles(context: Context, timers: File) = SaveFiles(context.getDatabasePath(databaseName(1)).parentFile!!, timers)

/** Clears the save that was open when the player asked. It has to happen before anything opens it again. */
@SuppressLint("ApplySharedPref")    // it has to be written down before the save is opened
internal fun clearIfAsked(context: Context, files: SaveFiles) {
    val save = settings(context).getInt(TO_CLEAR, 0)
    if (save !in SAVES) return
    files.clear(save)
    settings(context).edit().remove(TO_CLEAR).commit()
}

/** Three separate games. Changing between them starts the app again, because everything in it reads from the open one. */
@Singleton
class SaveSlots @Inject constructor(
    @ApplicationContext private val context: Context,
    private val player: PlayerRepository,
    private val band: BandRepository
) {
    private val open = openSave(context)
    private val settings = settings(context)

    // The open save's timers are in its own folder, and the others are found from the top one.
    private val files = saveFiles(context, context.noBackupFilesDir.let { if (open == 1) it else it.parentFile!! })

    fun all(): List<SaveSlot> = SAVES.map { SaveSlot(it, it == open, files.isStarted(it), settings.getString("note_$it", null).takeIf { _ -> it != open }) }

    /** Opens another save, or starts a new game if it's empty. */
    @SuppressLint("ApplySharedPref")    // the app closes on the next line
    suspend fun open(save: Int) {
        if (save !in SAVES || save == open) return
        settings.edit().putInt(OPEN, save).putString("note_$open", noteOnThisGame()).commit()
        startAgain()
    }

    @SuppressLint("ApplySharedPref")
    fun clear(save: Int) {
        if (save !in SAVES) return
        if (save != open) {
            files.clear(save)
            settings.edit().remove("note_$save").commit()
            return
        }
        settings.edit().putInt(TO_CLEAR, save).commit()
        startAgain()
    }

    private suspend fun noteOnThisGame(): String {
        val level = band.observeMemberStates().first().maxOfOrNull { levelForCombatXp(it.combatXp) } ?: 1
        return "Level $level, ${player.get()?.money ?: 0} gold"
    }

    /** Android forgets this save's jobs, and WorkManager asks for them again when the save is next opened. */
    private fun startAgain() {
        context.getSystemService(JobScheduler::class.java).cancelAll()
        context.startActivity(Intent.makeRestartActivityTask(Intent(context, MainActivity::class.java).component))
        exitProcess(0)
    }
}
