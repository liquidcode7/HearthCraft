package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.engine.Comfort
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.engine.with

/** Everything that's settled about the next fight, by member. What they can't have, because there isn't enough, is left out. */
data class Preparation(
    val going: Set<String> = emptySet(),
    val meals: Map<String, Eaten> = emptyMap(),         // what each of them has eaten by then, new or not
    val newMeals: Set<String> = emptySet(),             // whose meal comes out of the pantry now
    val newAddIns: Map<String, AddIn> = emptyMap(),     // what comes off the spice shelf now
    val pipes: Map<String, Leaf> = emptyMap(),
    val hasFireNext: Boolean = false,                   // whether there's a campfire after the fight
    val newDrinks: Map<String, String> = emptyMap(),    // the draughts that come off the shelf now
    val drunk: Map<String, String> = emptyMap(),        // what each of them has had, now or before they left
    val skills: Map<String, Set<String>> = emptyMap(),  // the ids of what they've chosen
    val unrested: Set<String> = emptySet(),             // whoever gave up a skill at the campfire, so it does nothing for them
    val conditions: Map<String, Condition> = emptyMap()
) {
    /** Someone as they go in. Their meal and level are already counted, but not what's in the meal. */
    fun ready(member: MemberInput, addIns: List<AddIn>, trees: SkillTrees, draughts: List<Draught>): MemberInput {
        val draught = draughts.find { it.id == drunk[member.id] }
        val was = conditions[member.id] ?: Condition()
        return member.with(addIns.find { it.id == meals[member.id]?.addInId }).copy(
            skills = trees.of(member.role)?.effectsOf(skills[member.id].orEmpty()).orEmpty(),
            startHealth = was.health,
            startWounds = was.wounds,
            warmth = draught?.warmth ?: 0f,
            hope = draught?.hope ?: 0f,
            draughtPotency = draught?.potency ?: 0f,
            hasBadBlood = (draught?.badBlood ?: 0f) > 0f,
            startPoison = draught?.badBlood ?: 0f,
            woundPoison = draught?.woundPoison ?: 0f,
            comfort = pipes[member.id]?.comfort
        )
    }
}

/**
 * Works out what they really take. [fit] is everyone at home who could go, in the order they're served, and [plates] is
 * the new meal picked for each of them. On a trip, whoever is still standing goes on, with what they had before.
 */
fun Household.prepare(fit: List<String>, plates: Map<String, Eaten>, jars: List<LeafJar>, rules: PipeWeed, addIns: List<AddIn>, draughts: List<Draught>, hasFireNext: Boolean): Preparation {
    val going = fit.filter { trip == null || it in trip.going }
    val fresh = plates.filterKeys { it in going }
    val extras = addInsFor(going.filter { it in fresh }, addIns)
    val newDrinks = if (trip != null) emptyMap() else drinksFor(going, draughts)
    // They keep the leaf for a rest at the fire until there's a fire to come, so it's never wasted.
    val smokers = going.mapNotNull { id -> pipes[id]?.let(rules::leaf)?.takeIf { it.comfort != Comfort.GOOD_REST || hasFireNext }?.let { id to it } }
    // Something new is free, but giving anything up at a campfire takes their time there.
    val unrested = trip?.skills.orEmpty().filter { (id, worn) -> id in going && !skills[id].orEmpty().containsAll(worn) }.keys
    return Preparation(
        going = going.toSet(),
        meals = (trip?.meals.orEmpty() + fresh.mapValues { (id, meal) -> meal.copy(addInId = extras[id]?.id.orEmpty()) }).filterKeys { it in going },
        newMeals = fresh.keys,
        newAddIns = extras,
        pipes = smokers.groupBy { it.second }.flatMap { (leaf, who) -> who.take(pipefulsOf(leaf.id, jars)) }.toMap(),
        hasFireNext = hasFireNext,
        newDrinks = newDrinks,
        drunk = trip?.drunk ?: newDrinks,
        skills = skills.filterKeys { it in going },
        unrested = unrested,
        conditions = going.associateWith { id -> (trip?.conditions?.get(id) ?: Condition()).let { if (id in unrested) it.withoutRest() else it } }
    )
}
