package com.liquidcode7.hearthcraft.data.db

import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.SkillEffect
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The rest of a fight's report, kept together in one column. Everything by member. */
@Serializable
data class FightDetail(
    val skills: Map<String, Set<String>> = emptyMap(),          // the ids of what they'd chosen
    val fromSkills: Map<String, Map<SkillEffect, Float>> = emptyMap(),
    val inMeals: Map<String, String> = emptyMap(),              // the two things in each of their meals, by the id of the pair
    val fromMeals: Map<String, Map<SkillEffect, Float>> = emptyMap(),   // and what those did
    val damageLostToCold: Float = 0f,
    val healingLostToCold: Float = 0f,
    val damageLostToSteel: Float = 0f,
    val drunk: Map<String, String> = emptyMap(),                // the draught each of them had
    val fellToPoison: Map<String, Int> = emptyMap(),            // how often it brought each of them down
    val poisonCleared: Map<String, Float> = emptyMap(),         // how much each of them healed away
    val bloodTaken: Float = 0f,                                 // health the enemy got back by feeding on them
    val badBloodDamage: Float = 0f,                             // and what bad blood cost it instead
    val frozenFor: Map<String, Int> = emptyMap(),               // seconds of the fight each of them couldn't act for dread
    val guestFell: String = "",                                 // who they were fighting beside, if that's how it was lost
    val spoils: Map<String, Int> = emptyMap(),                  // what winning always brings home, by ingredient
    val lesson: String = "",                                    // what they worked out in this fight, in words
    val manaLeft: Float? = null,                                // null when the Keeper wasn't there
    val woundTypes: Map<String, List<String>> = emptyMap(),     // for whoever is badly hurt
    val afterRest: Map<String, Condition> = emptyMap()          // how they'd be after a campfire, if there is one
)

private val json = Json { ignoreUnknownKeys = true }

fun FightDetail.saved(): String = json.encodeToString(this)
val CombatReport.detail: FightDetail get() = if (detailJson.isEmpty()) FightDetail() else json.decodeFromString(detailJson)
