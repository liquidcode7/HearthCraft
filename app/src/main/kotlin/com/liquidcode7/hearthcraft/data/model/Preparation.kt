package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.engine.Stance
import com.liquidcode7.hearthcraft.engine.with

/** How someone can fight, from stances.json. */
@kotlinx.serialization.Serializable
data class StanceInfo(val stance: Stance, val roles: List<String>, val name: String, val text: String)

fun List<StanceInfo>.of(role: String): List<StanceInfo> = filter { role.lowercase() in it.roles }

/** Everything that's settled about the next fight, by member. What they can't have, because there isn't enough, is left out. */
data class Preparation(
    val going: Set<String> = emptySet(),
    val meals: Map<String, Eaten> = emptyMap(),         // what each of them has eaten by then, new or not
    val newMeals: Set<String> = emptySet(),             // whose meal comes out of the pantry now
    val newAddIns: Map<String, AddIn> = emptyMap(),     // what comes off the spice shelf now
    val pipes: Map<String, Leaf> = emptyMap(),
    val drinking: Set<String> = emptySet(),             // whoever takes a draught now
    val warmed: Set<String> = emptySet(),               // whoever has had one, now or before they left
    val stances: Map<String, Stance> = emptyMap(),
    val conditions: Map<String, Condition> = emptyMap()
) {
    fun stanceOf(id: String): Stance = stances[id] ?: Stance.USUAL

    /** Someone as they go in. Their meal and level are already counted, but not what's in the meal. */
    fun ready(member: MemberInput, addIns: List<AddIn>): MemberInput {
        val was = conditions[member.id] ?: Condition()
        return member.with(addIns.find { it.id == meals[member.id]?.addInId }).copy(
            stance = stanceOf(member.id),
            startHealth = was.health,
            startWounds = was.wounds,
            warmth = if (member.id in warmed) 1f else 0f,
            comfort = pipes[member.id]?.comfort
        )
    }
}

/**
 * Works out what they really take. [fit] is everyone at home who could go, in the order they're served, and [plates] is
 * the new meal picked for each of them. On a trip, whoever is still standing goes on, with what they had before.
 */
fun Household.prepare(fit: List<String>, plates: Map<String, Eaten>, jars: List<LeafJar>, rules: PipeWeed, addIns: List<AddIn>): Preparation {
    val going = fit.filter { trip == null || it in trip.going }
    val fresh = plates.filterKeys { it in going }
    val extras = addInsFor(going.filter { it in fresh }, addIns)
    val drinking = if (trip != null) emptySet() else going.filter { it in drinking }.take(draughts).toSet()
    val smokers = going.mapNotNull { id -> pipes[id]?.let(rules::leaf)?.let { id to it } }
    return Preparation(
        going = going.toSet(),
        meals = (trip?.meals.orEmpty() + fresh.mapValues { (id, meal) -> meal.copy(addInId = extras[id]?.id.orEmpty()) }).filterKeys { it in going },
        newMeals = fresh.keys,
        newAddIns = extras,
        pipes = smokers.groupBy { it.second }.flatMap { (leaf, who) -> who.take(pipefulsOf(leaf.id, jars)) }.toMap(),
        drinking = drinking,
        warmed = trip?.warmed ?: drinking,
        stances = stances.filterKeys { it in going },
        conditions = going.associateWith { trip?.conditions?.get(it) ?: Condition() }
    )
}
