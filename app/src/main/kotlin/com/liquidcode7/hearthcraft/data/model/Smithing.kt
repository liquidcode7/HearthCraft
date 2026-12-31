package com.liquidcode7.hearthcraft.data.model

import kotlin.math.min
import kotlin.random.Random
import kotlinx.serialization.Serializable

private const val FULL = 100f

@Serializable
enum class Heat { GLOWING, WARM, COOLING }

@Serializable
enum class SmithMove { SHAPE, REFINE, STEADY, REHEAT, DRAW_OUT }

/** The forge's rules, from forge.json. Lists by grade go from Crude to Pristine. */
@Serializable
data class ForgeRules(
    val shape: Float,                               // how much of Finished one Shape fills, warm
    val refine: Float,                              // and Quality, for one Refine at level 1
    val refinePerLevel: Float,                      // the share more for each level after that
    val bestHeat: Float,                            // how many times as much a move does at the heat it likes
    val worstHeat: Float,
    val drawOut: Float,                             // the share of each that Draw out does
    val movesByMeal: List<Int>,                     // by how good the smith's meal was
    val grades: List<Int>,                          // how much Quality has to count for Common, Fine, Superb and Pristine
    val nextHeat: Map<Heat, Map<Heat, Int>>,        // out of 100
    val opensAt: Map<SmithMove, Int>,               // the level a move opens at. The others are there from the start
    val opensWith: Map<GearSlot, String>,           // what has to be done before they can make one
    val xp: List<Int>,
    val quickXp: Int,
    val firstLevelXp: Int,
    val moreEachLevel: Int,
    val topLevel: Int,
    val anvilBareAfter: Int,                        // how many pieces until the covered anvil is empty
    val moves: Map<SmithMove, GuideEntry>,
    val guide: List<GuideEntry>
)

/** A piece that's being made. It's only what was done, so the app can close at any point and it comes back the same. */
@Serializable
data class Forging(val pattern: String, val seed: Long, val moves: Int, val level: Int, val done: List<SmithMove> = emptyList())

/** How it looks right now. */
data class Anvil(
    val finished: Float, val quality: Float, val heat: Heat, val movesLeft: Int,
    val isSteady: Boolean = false,                  // the next move does twice as much
    val hasReheated: Boolean = false
) {
    val isDone: Boolean get() = movesLeft == 0 || (finished >= FULL && quality >= FULL)
}

/** Something they've made. [wearer] is empty while nobody has it on. */
@Serializable
data class Gear(val id: Int, val pattern: String, val grade: Int, val wearer: String = "")

fun ForgeRules.smithing(xp: Int): LevelProgress {
    var level = 1
    var left = xp
    fun next() = firstLevelXp + (level - 1) * moreEachLevel
    while (level < topLevel && left >= next()) { left -= next(); level++ }
    return if (level == topLevel) LevelProgress(level, 0, 0) else LevelProgress(level, left, next())
}

fun ForgeRules.isKnown(move: SmithMove, level: Int): Boolean = level >= (opensAt[move] ?: 1)

fun ForgeRules.canDo(move: SmithMove, anvil: Anvil, level: Int): Boolean = !anvil.isDone && isKnown(move, level) && when (move) {
    SmithMove.STEADY -> !anvil.isSteady && anvil.movesLeft > 1
    SmithMove.REHEAT -> !anvil.hasReheated && anvil.heat != Heat.GLOWING
    else -> true
}

private fun ForgeRules.heatAfter(heat: Heat, roll: Int): Heat {
    var left = roll
    return nextHeat.getValue(heat).entries.first { (_, chance) -> left -= chance; left < 0 }.key
}

private fun ForgeRules.at(heat: Heat, best: Heat): Float = if (heat == best) bestHeat else if (heat == Heat.WARM) 1f else worstHeat

private fun ForgeRules.after(anvil: Anvil, move: SmithMove, level: Int, dice: Random): Anvil {
    if (move == SmithMove.REHEAT) return anvil.copy(heat = Heat.GLOWING, hasReheated = true)
    val times = if (anvil.isSteady) 2f else 1f
    val better = refine * (1f + refinePerLevel * (level - 1))
    val (shaped, refined) = when (move) {
        SmithMove.SHAPE -> shape * at(anvil.heat, Heat.GLOWING) * times to 0f
        SmithMove.REFINE -> 0f to better * at(anvil.heat, Heat.COOLING) * times
        SmithMove.DRAW_OUT -> shape * drawOut * times to better * drawOut * times
        else -> 0f to 0f
    }
    return anvil.copy(
        finished = min(FULL, anvil.finished + shaped), quality = min(FULL, anvil.quality + refined),
        heat = heatAfter(anvil.heat, dice.nextInt(100)), movesLeft = anvil.movesLeft - 1, isSteady = move == SmithMove.STEADY
    )
}

/** Works through everything that's been done to it so far. */
fun ForgeRules.anvil(piece: Forging): Anvil {
    val dice = Random(piece.seed)
    return piece.done.fold(Anvil(0f, 0f, Heat.GLOWING, piece.moves)) { now, move -> after(now, move, piece.level, dice) }
}

/** Quality counts as far as it's finished. */
fun ForgeRules.gradeOf(anvil: Anvil): Grade = (anvil.quality * anvil.finished / FULL).let { counts -> Grade.fromOrdinal(grades.count { counts >= it }) }

fun ForgeRules.isOpen(pattern: GearPattern, home: Household): Boolean =
    opensWith[pattern.slot].let { it == null || it in home.done } && smithing(home.smithingXp).level >= pattern.level

/** Once one has come out Superb, they can make a Fine one without thinking about it. */
fun Household.canMakeQuickly(pattern: GearPattern): Boolean = gear.any { it.pattern == pattern.id && it.grade >= Grade.SUPERB.ordinal }

/** Takes a new piece off the anvil. */
fun Household.making(pattern: String, grade: Grade, xp: Int, rules: ForgeRules): Household = copy(
    gear = gear + Gear(gear.size, pattern, grade.ordinal), forging = null, smithingXp = smithingXp + xp,
    learned = learned + FIRST_PIECE + (if (gear.size + 1 >= rules.anvilBareAfter) setOf(ANVIL_BARE) else emptySet())
)

/** Someone puts a piece on. Whatever they had there comes off, and so does this one if somebody else was wearing it. */
fun Household.wearing(memberId: String, gearId: Int, rules: GearRules): Household {
    val slot = gear.find { it.id == gearId }?.let { rules.pattern(it.pattern) }?.slot ?: return this
    return takingOff(memberId, slot, rules).let { home -> home.copy(gear = home.gear.map { if (it.id == gearId) it.copy(wearer = memberId) else it }) }
}

fun Household.takingOff(memberId: String, slot: GearSlot, rules: GearRules): Household =
    copy(gear = gear.map { if (it.wearer == memberId && rules.pattern(it.pattern)?.slot == slot) it.copy(wearer = "") else it })

fun Household.wornBy(memberId: String): List<Gear> = gear.filter { it.wearer == memberId }

fun GearRules.outfitOf(worn: List<Gear>): Outfit =
    outfit(worn.mapNotNull { piece -> pattern(piece.pattern)?.let { Worn(it, Grade.fromOrdinal(piece.grade)) } })
