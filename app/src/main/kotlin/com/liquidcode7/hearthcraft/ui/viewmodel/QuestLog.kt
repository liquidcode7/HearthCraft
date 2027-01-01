package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.*
import com.liquidcode7.hearthcraft.data.repository.isReady
import com.liquidcode7.hearthcraft.ui.screen.Place

private const val FAMOUS_ALE = "famous_ale"

/** One thing a quest needs. There's nothing to count when [of] is 1. */
data class QuestStep(val words: String, val soFar: Int, val of: Int = 1)

/** A quest someone has given them, open or finished. */
data class LogQuest(
    val id: String,
    val title: String,
    val who: String,                    // empty when it was nobody's idea but theirs
    val where: String,
    val landId: String,
    val story: List<String>,
    val reward: String,
    val place: Place,                   // where it's worked on, or handed over
    val isDone: Boolean,
    val isReady: Boolean = false,       // they have everything it takes to finish it
    val steps: List<QuestStep> = emptyList(),
    val tried: List<Pair<String, String>>? = null,  // for a puzzle: each guess, and what was said
    val heard: List<String> = emptyList(),          // what people have remembered so far
    val opens: List<String> = emptyList(),          // what it lets them build, and what that's for
    val ending: List<String> = emptyList()
) {
    val giver: String get() = if (who.isEmpty()) where else "$who, ${where.replaceFirst("The ", "the ")}"

    /** How far along it is, in a word or two. */
    val progress: String get() = when {
        isReady -> "Ready"
        tried != null -> if (tried.isEmpty()) "" else if (tried.size == 1) "1 try" else "${tried.size} tries"
        steps.size > 1 -> "${steps.count { it.soFar >= it.of }} of ${steps.size}"
        else -> steps.singleOrNull()?.takeIf { it.of > 1 }?.let { "${it.soFar} of ${it.of}" }.orEmpty()
    }
}

/** Everything in the game that can be a quest. */
class QuestSources(val errands: List<Errand>, val house: House, val lands: List<Land>, val inns: List<Inn>, val greatHouse: GreatHouse, val recipes: List<Recipe>, val ale: Ale, val nameOf: (String) -> String)

/** What they have on them. [spare] is the meals nobody has packed. */
class Carried(val pantry: Map<String, Int>, val spare: List<PreparedFoodDetail>)

/**
 * Every quest they've been given, in every land. One nobody has told them about isn't here at all.
 * It only reads what's already saved, so it can never disagree with the inn or the rooms.
 */
fun questLog(from: QuestSources, state: PlayerState, carried: Carried, beds: List<LeafBed>, now: Long): List<LogQuest> =
    errandsIn(from, state.home, carried) + listOfNotNull(famousAleQuest(from, state, now)) +
        from.lands.flatMap { land -> innQuests(from, land, state) + buildQuests(from, land, state) + listOfNotNull(groundQuest(from, land, state.home, beds)) } +
        roomQuests(from, state.home, carried)

/** Quests under the name of their land. The one they're in comes first, and a land with none isn't there. */
fun questsByLand(quests: List<LogQuest>, lands: List<Land>, hereId: String): Map<String, List<LogQuest>> =
    lands.sortedBy { it.id != hereId }.associate { land -> land.name to quests.filter { it.landId == land.id }.sortedBy { !it.isReady } }.filterValues { it.isNotEmpty() }

private fun paragraphs(words: String): List<String> = words.split("\n\n").filter { it.isNotBlank() }

private fun whatOpens(builds: List<HomeBuild>, questId: String): List<String> = builds.filter { questId in it.needs }.map { "${it.name}: ${it.note}" }

/** Everyone who asks for help with an errand is in Bree. */
private fun errandsIn(from: QuestSources, home: Household, carried: Carried): List<LogQuest> {
    val where = from.inns.first { it.landId == BREE_LAND }.name
    return (home.asked + home.helped.filter { it !in home.asked }).mapNotNull { id -> from.errands.find { it.id == id } }.map { errand ->
        val isDone = errand.id in home.helped
        LogQuest(
            errand.id, errand.title, errand.who, where, BREE_LAND, paragraphs(errand.story),
            reward = if (isDone) errand.reward else errand.rewardFor(home),
            place = Place.INN, isDone = isDone,
            isReady = !isDone && errand.canFinish(home, carried),
            steps = listOf(errand.step(home, carried)),
            opens = whatOpens(from.house.builds, errand.id),
            ending = paragraphs(errand.done)
        )
    }
}

private fun Errand.step(home: Household, carried: Carried): QuestStep = when {
    meals > 0    -> QuestStep(wants, home.given[id].orEmpty().size, meals)
    quantity > 0 -> QuestStep(wants, (carried.pantry[ingredientId] ?: 0).coerceAtMost(quantity), quantity)
    else         -> QuestStep(wants, if (fightId in home.wins) 1 else 0)
}

/** Whether what they're carrying would finish it, on top of what's been handed over. */
private fun Errand.canFinish(home: Household, carried: Carried): Boolean {
    val have = carried.pantry[ingredientId] ?: 0
    if (isReady(home, have)) return true
    if (meals == 0) return false
    if (heat.isNotEmpty()) return carried.spare.isNotEmpty() && heat.any { it in home.addIns || (carried.pantry[it] ?: 0) > 0 }
    val given = home.given[id].orEmpty()
    val right = carried.spare.filter { takes(it.recipeId, it.grade, given) }
    return given.size + (if (mustDiffer) right.distinctBy { it.recipeId }.size else right.sumOf { it.quantity }) >= meals
}

/** The ale people still talk about, from when they have a recipe of their own. Every cask is a guess at it. */
private fun famousAleQuest(from: QuestSources, state: PlayerState, now: Long): LogQuest? {
    if (state.aleStep < AleStep.ENTERED) return null
    val ale = from.ale
    val famous = ale.famous
    val home = state.home.copy(landId = famous.landId)      // it can be read about from anywhere
    val brewed = home.aleBook.filter { it.landId == famous.landId }
    val isFound = ale.hasFoundFamous(home, now)
    val nextHint = famous.hints.map { it.afterAles }.filter { it > brewed.size }.minOrNull()
    return LogQuest(
        FAMOUS_ALE, famous.name, famous.who, from.inns.first { it.landId == famous.landId }.name, famous.landId, paragraphs(famous.story), famous.reward,
        place = Place.COOK, isDone = isFound,
        steps = if (isFound || nextHint == null) emptyList() else listOf(QuestStep("Different ales brewed, before somebody remembers more", brewed.size, nextHint)),
        tried = brewed.map { line ->
            val right = ale.choicesRight(line.mix, home)
            ale.inWords(line.mix) to if (line.jugAt > now) "The jug isn't ready yet." else "$right of $CHOICES_IN_A_MIX choices are right."
        },
        heard = ale.hintsHeard(home, now),
        ending = listOf("You worked it out: ${ale.inWords(ale.famousMix(home)).replaceFirstChar { it.lowercase() }}.").filter { isFound }
    )
}

/** All four choices: "Pale apple ale, brewed cool with orchard yeast". */
private fun Ale.inWords(mix: Mix): String =
    "${kindOf(mix)}, brewed ${brews.first { it.id == mix.brewId }.name.lowercase()} with ${yeasts.first { it.id == mix.yeastId }.name.replaceFirstChar { it.lowercase() }}"

/** What people at the inn can't work out or remember. Nobody has told them while the door is shut. */
private fun innQuests(from: QuestSources, land: Land, state: PlayerState): List<LogQuest> {
    val home = state.home
    val inn = from.inns.find { it.landId == land.id } ?: return emptyList()
    if (!inn.isOpen(land, home.done)) return emptyList()
    val here = state.at(inn)
    val puzzle = inn.puzzle?.let { puzzle ->
        LogQuest(
            puzzle.id, puzzle.name, puzzle.who, inn.name, land.id, paragraphs(puzzle.story), puzzle.reward, Place.INN, isDone = puzzle.id in home.done,
            tried = here.tried.mapNotNull { id -> puzzle.tries[id]?.let { said -> from.nameOf(id) to said } },
            opens = whatOpens(land.builds, puzzle.id),
            ending = paragraphs(puzzle.tries.getValue(puzzle.answer))
        )
    }
    val supper = inn.oldSupper?.let { supper ->
        val answer = supper.answer(home)
        LogQuest(
            supper.gives, supper.name, supper.who, inn.name, land.id,
            paragraphs(supper.story) + supper.dishes.getValue(answer.dishId) + supper.spices.getValue(answer.spiceId),
            supper.reward, Place.INN, isDone = supper.gives in home.done,
            tried = here.guesses.map { "${from.nameOf(it.dishId)} with ${from.nameOf(it.spiceId).lowercase()}" to supper.saidOf(it, answer) },
            ending = paragraphs(supper.done)
        )
    }
    return listOfNotNull(puzzle, supper)
}

/** Jobs that have to be done before something can be built. */
private fun buildQuests(from: QuestSources, land: Land, state: PlayerState): List<LogQuest> {
    val inn = from.inns.find { it.landId == land.id } ?: return emptyList()
    val done = doneSoFar(state, land)
    return land.builds.mapNotNull { build ->
        val quest = build.quest ?: return@mapNotNull null
        val isBuilt = build.id in state.home.built
        if (!isBuilt && !done.containsAll(build.needs)) return@mapNotNull null
        val isReady = !isBuilt && build.isOpen(done) && build.isJobDone(state, land, inn)
        val price = if (isBuilt || build.price == 0) "" else " It costs ${build.price} gold to build."
        LogQuest(
            build.id, quest.title, quest.who, inn.name, land.id, quest.words, "${build.name}. ${build.note}$price",
            place = when {
                isReady -> if (build.page == BuildPage.COOK) Place.COOK else Place.HOUSE
                build.job?.kind == JobKind.COOK_SUPERB -> Place.COOK
                else -> Place.INN
            },
            isDone = isBuilt, isReady = isReady,
            steps = listOf(QuestStep(quest.counts, build.jobSoFar(state, land, inn), build.job?.count ?: 1)),
            ending = paragraphs(build.builtWords)
        )
    }
}

/** The pipe-weed patch, from when they say they'll help until something can be planted in it. */
private fun groundQuest(from: QuestSources, land: Land, home: Household, beds: List<LeafBed>): LogQuest? {
    val ground = land.leafGround?.takeIf { it.isAsked(home) } ?: return null
    val isDone = beds.any { it.landId == land.id }
    val isMended = ground.isMended(home)
    return LogQuest(
        ground.id, ground.name, ground.who, from.inns.find { it.landId == land.id }?.name.orEmpty(), land.id,
        paragraphs(ground.story) + listOfNotNull(ground.ready.takeIf { isMended && !isDone }), ground.reward,
        // With the ground ready, all that's left is for somebody to walk to Bree for the seedlings.
        place = if (isMended) Place.INN else Place.GARDEN,
        isDone = isDone,
        isReady = !isDone && ground.soil.any { !it.isDugIn(home) } && ground.soil.all { it.isDugIn(home) || it.isEnough(home) },
        steps = ground.soil.map { QuestStep(if (it.isDugIn(home)) it.name else "${it.name}. ${it.from}", if (it.isDugIn(home)) it.count else it.soFar(home), it.count) },
        ending = ground.soil.map { it.after }
    )
}

/** What people in a great house want. They ask the first time somebody walks into the room. */
private fun roomQuests(from: QuestSources, home: Household, carried: Carried): List<LogQuest> = from.greatHouse.rooms.filterNot { it.isNewTo(home) }.flatMap { room ->
    room.quests.filter { it.id in home.done || it.isOpen(home.done) }.map { quest ->
        val meals = if (quest.meals == 0) emptyList() else listOf(QuestStep(quest.wants, quest.mealsSoFar(carried.spare.associate { it.serving to it.quantity }, from.recipes).size, quest.meals))
        val steps = meals + quest.takes.map { (id, count) -> QuestStep("$count ${from.nameOf(id)}", (carried.pantry[id] ?: 0).coerceAtMost(count), count) }
        val isDone = quest.id in home.done
        LogQuest(
            quest.id, quest.title, quest.who, room.name, from.greatHouse.landId, paragraphs(quest.words), quest.gives, Place.HOUSE, isDone,
            isReady = !isDone && steps.all { it.soFar >= it.of }, steps = steps, ending = paragraphs(quest.thanks)
        )
    }
}
