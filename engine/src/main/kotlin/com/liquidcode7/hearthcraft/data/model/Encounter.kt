package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GrievousWoundSpec(
    val woundType: String,
    val guaranteed: Boolean = false,
    val chance: Float = 0f
)

/** How a fight is won. */
@Serializable
enum class FightType {
    /** Bring it down before it overwhelms you. */
    @SerialName("kill") DEFEAT,
    /** Still be standing when time runs out. It can't be beaten. */
    @SerialName("hold") HOLD,
    /** Hurt it enough and it gives up, with health to spare. */
    @SerialName("fend_off") FEND_OFF
}

@Serializable
data class Stage(
    val stageId: String,
    val label: String,
    val type: String,           // "attrition" | "survival"
    val objective: FightType,
    val durationSec: Int,
    val resolve: Int = 0,              // the enemy's health. A Hold has none, because it can't be beaten
    val drain: Float,
    val spike: Float,
    val spikeIntervalSec: Int,
    val physMitPct: Float,
    val growthPctPerMin: Float = 0f,   // how much harder it hits with each minute of the fight, as a share of where it started
    val charge: Float = 0f,            // one hit on everyone at the same moment. 0 = it never charges
    val chargeAtSec: Int = 0,          // when that is
    val breaksAtPct: Float = 0f,       // Fend off only: it gives up at this share of its health
    val dread: Int = 0,
    val shadow: Int = 0,
    val disease: Int = 0,
    val cold: Int = 0,                 // how much it slows the damage and healing of anyone without Warmth, in percent
    val heat: Int = 0,
    val wakefulness: Int = 0,
    val siphonDamage: Float = 0f,      // damage dealt to a random member per siphon tick
    val siphonRefill: Float = 0f,      // resolve added back to boss per siphon tick (independent of damage)
    val siphonIntervalSec: Int = 0,    // 0 = siphon disabled
    val stageFlavor: String = ""
)

@Serializable
data class Encounter(
    val id: String,
    val bandId: String,
    val name: String,
    val region: String,
    val difficulty: String,         // "easy" | "medium" | "hard" | "boss"
    val recLevel: Int,
    val requiredCookingLevel: Int,
    val flavorIntro: String,
    val flavorLine: String,
    val rewardMoneyMin: Int,
    val rewardMoneyMax: Int,
    val rewardMultiplier: Int,
    val coldClue: String = "",                  // said after the cold gets into them, until the player works out Warmth
    val chargeLine: String = "",                // what the fight screen says when it charges
    val overrunLine: String = "",               // ends the sentence about the charge, after a loss to an enemy that charges
    val finds: List<String> = emptyList(),      // ingredients the band might come across after a win
    val cuttings: List<String> = emptyList(),   // plants they might bring back a cutting of, for the garden
    val findOneIn: Int = 0,                     // the chance of finding one of those. 0 means never
    val enemyCategory: String? = null, // "orc"|"dragon"|"shadow"|"wraith"|"nature"|null — what a relic can be made for
    val grimoireDrops: List<String> = emptyList(),
    val grievousWoundSpecs: List<GrievousWoundSpec> = emptyList(), // wound infliction config
    val parked: Boolean = false,                // kept for a later zone, and hidden from the player
    val stages: List<Stage>
)

/** A fight opens once the company and the cook have both reached its level. */
fun Encounter.isOpenTo(bandLevel: Int, cookingLevel: Int): Boolean =
    bandLevel >= recLevel && cookingLevel >= requiredCookingLevel
