package com.liquidcode7.hearthcraft.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "combat_reports")
data class CombatReport(
    @PrimaryKey val bandId: String,
    val encounterId: String,
    val encounterName: String,
    val outcome: String,          // "VICTORY" | "DEFEAT" | "STALEMATE"
    val endedAtSec: Int,
    val durationSec: Int,
    val woundsJson: String,       // "memberId:wounds,memberId:wounds,..."
    val rescuesUsed: Int,
    val wardGuardsUsed: Int,
    val resolveRemainingFraction: Float,
    val createdAtMs: Long,
    val dpsJson: String = "",     // "memberId:damage,..." for all members
    val healJson: String = "",    // "memberId:healing,..." (keeper only populated)
    val presenceDamage: Float = 0f, // damage the others did only because the Captain stood with them
    val captainDownSec: Int = 0,
    val coldIds: String = "",       // comma-separated, whoever the cold slowed
    val darkHours: Int = 0,
    val inspired: String = "",      // comma-separated ids of the inspirations, in order
    val moneyGranted: Int = 0,
    val foundId: String = "",       // what they'll bring home if anything, settled when they were sent
    val foundCutting: Boolean = false,
    val foundRelicId: String = "",  // the relics they'll bring home, separated by commas, settled the same way
    val grimoireIdsGrantedJson: String = "", // comma-separated, usually empty
    val xpGranted: Int = 0,
    @ColumnInfo(defaultValue = "0") val fateDamage: Float = 0f,  // how much of the damage came from Fate
    @ColumnInfo(defaultValue = "0") val fateHits: Int = 0,       // how often it struck, healing included
    @ColumnInfo(defaultValue = "0") val fateBestRun: Int = 0,    // the most anyone had in a row
    @ColumnInfo(defaultValue = "0") val sharedRound: Boolean = false, // of ale. Its XP is in xpGranted already
    @ColumnInfo(defaultValue = "") val detailJson: String = ""      // read it as report.detail
)

val CombatReport.foundRelics: List<String> get() = foundRelicId.split(",").filter { it.isNotEmpty() }
