package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * A supper nobody at the inn can remember, from inns.json. It's one of [dishes] with one of [spices] in it, and each has
 * the one thing somebody does remember about it. Which pair it is differs from game to game.
 */
@Serializable
data class OldSupper(
    val name: String,
    val who: String,
    val story: String,
    val dishes: Map<String, String>,
    val spices: Map<String, String>,
    val rightDish: String,      // what's said when only the dish was right
    val rightSpice: String,
    val neither: String,
    val done: String,
    val reward: String,
    val gives: String           // what counts as done once it's been served
)

/** A supper that's been tried. */
@Serializable
data class Guess(val dishId: String, val spiceId: String)

/** What the supper was, in this game. It always gives the same answer, so nothing has to be saved. */
fun OldSupper.answer(home: Household): Guess {
    val luck = Random(home.growth?.seed ?: 0)
    return Guess(dishes.keys.random(luck), spices.keys.random(luck))
}

/** What they say about a supper that wasn't it. */
fun OldSupper.saidOf(guess: Guess, answer: Guess): String = when {
    guess.dishId == answer.dishId -> rightDish
    guess.spiceId == answer.spiceId -> rightSpice
    else -> neither
}
