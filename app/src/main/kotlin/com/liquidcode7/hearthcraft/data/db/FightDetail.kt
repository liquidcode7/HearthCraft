package com.liquidcode7.hearthcraft.data.db

import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.Stance
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The rest of a fight's report, kept together in one column. Everything by member. */
@Serializable
data class FightDetail(
    val stances: Map<String, Stance> = emptyMap(),
    val damageFromStance: Map<String, Float> = emptyMap(),
    val damageFromOpenings: Float = 0f,
    val damageLostToCold: Float = 0f,
    val healingLostToCold: Float = 0f,
    val damageLostToSteel: Float = 0f,
    val manaLeft: Float? = null,                                // null when the Keeper wasn't there
    val woundTypes: Map<String, List<String>> = emptyMap(),     // for whoever is badly hurt
    val afterRest: Map<String, Condition> = emptyMap()          // how they'd be after a campfire, if there is one
)

private val json = Json { ignoreUnknownKeys = true }

fun FightDetail.saved(): String = json.encodeToString(this)
val CombatReport.detail: FightDetail get() = if (detailJson.isEmpty()) FightDetail() else json.decodeFromString(detailJson)
