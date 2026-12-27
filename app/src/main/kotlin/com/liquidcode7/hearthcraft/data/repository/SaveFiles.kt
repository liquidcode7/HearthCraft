package com.liquidcode7.hearthcraft.data.repository

import java.io.File

val SAVES = 1..3
private const val TIMERS_FILE = "androidx.work.workdb"      // what WorkManager calls the file with its jobs in it

/** Where each save keeps its game and its timers. Save 1 is where the game has always kept them. */
internal class SaveFiles(private val databases: File, private val timers: File) {

    fun database(save: Int): File = File(databases, databaseName(save))

    /** Each save has its own timers, so a batch in one can't finish in another. */
    fun timersFolder(save: Int): File = if (save == 1) timers else File(timers, "save_$save")

    fun isStarted(save: Int): Boolean = database(save).exists()

    /** Only safe while the save isn't open. */
    fun clear(save: Int) {
        // SQLite keeps "-wal" and "-shm" files beside each of these.
        listOf(File(timersFolder(save), TIMERS_FILE), database(save)).forEach { file ->
            file.parentFile?.listFiles { found -> found.name == file.name || found.name.startsWith("${file.name}-") }
                .orEmpty().forEach { it.delete() }
        }
    }
}

internal fun databaseName(save: Int): String = if (save == 1) "hearthcraft.db" else "hearthcraft_$save.db"
