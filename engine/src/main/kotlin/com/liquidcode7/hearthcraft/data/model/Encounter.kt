package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

@Serializable
data class GrievousWoundSpec(
    val woundType: String,
    val guaranteed: Boolean = false,
    val chance: Float = 0f
)

@Serializable
data class Stage(
    val stageId: String,
    val label: String,
    val type: String,           // "attrition" | "survival"
    val objective: String,      // "kill" | "survive" | "retrieve"
    val durationSec: Int,
    val resolve: Int = 0,
    val drain: Float,
    val spike: Float,
    val spikeIntervalSec: Int,
    val physMitPct: Float,
    val dread: Int = 0,
    val shadow: Int = 0,
    val disease: Int = 0,
    val cold: Int = 0,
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
    val finds: List<String> = emptyList(),      // ingredients the band might come across after a win
    val cuttings: List<String> = emptyList(),   // plants they might bring back a cutting of, for the garden
    val findOneIn: Int = 0,                     // the chance of finding one of those. 0 means never
    val enemyCategory: String? = null, // "orc"|"dragon"|"shadow"|"wraith"|"nature"|null — bane-affinity target, inert until weapons exist (master-design.md §6.9)
    val grimoireDrops: List<String> = emptyList(),
    val grievousWoundSpecs: List<GrievousWoundSpec> = emptyList(), // wound infliction config
    val stages: List<Stage>
)
