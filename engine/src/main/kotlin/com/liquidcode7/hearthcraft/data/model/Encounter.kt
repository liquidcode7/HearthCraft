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
    @SerialName("fend_off") FEND_OFF,
    /** Last the night, and have it hurt enough by the end that the sun catches it. */
    @SerialName("until_dawn") UNTIL_DAWN
}

/** One band of several that come in turn, finished with the last one or not. */
@Serializable
data class Wave(val name: String, val resolve: Int, val spike: Float, val spikeIntervalSec: Int, val physMitPct: Float = 0f, val arrivesAtSec: Int = 0, val isHuge: Boolean = false)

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
    val steelLostPct: Float = 0f,      // the dead: how much of a plain weapon's damage does nothing. Light and relics get through
    val hasNoBlood: Boolean = false,   // it can't be made to bleed, though steel hurts it
    val growthPctPerMin: Float = 0f,   // how much harder it hits with each minute of the fight, as a share of where it started
    val charge: Float = 0f,            // one hit on everyone at the same moment. 0 = it never charges
    val chargeAtSec: Int = 0,          // when the first one comes
    val chargeEverySec: Int = 0,       // and how long until each one after it. 0 = there's only one
    val poison: Float = 0f,            // how much of it each blow that lands leaves in them. It takes no health, but they fall when it meets what they have left
    val poisonSpreadsPct: Float = 2f,  // how much more of it there is each second until it's healed, in percent
    val breaksAtPct: Float = 0f,       // Fend off: it gives up at this share of its health. Until dawn: it's caught at this or less
    val isHuge: Boolean = false,       // its blows drop anyone who's hurt, but never someone fed and nearly at full health
    val huntsHurt: Float = 0f,         // the share of its blows that go for whoever is worst off
    val lightHurtsPct: Float = 0f,     // how much more Light does to it
    val quarrelEverySec: Int = 0,      // how often they fall to arguing, and hit nobody. 0 = never
    val quarrelForSec: Int = 0,
    val waves: List<Wave> = emptyList(),    // bands that come in turn. Their health adds up to [resolve], and they have their own blows and armor
    val dread: Int = 0,                // how much of their health it could cover, in percent, with nothing to hold it back
    val dreadHeldPct: Float = 0f,      // how much of that someone else's courage holds back: the guest's, or what they left behind
    val dreadPerBlow: Float = 0f,      // how much more of it each blow that lands on someone leaves on them, counted the same way
    val dreadFades: Float = 0f,        // the share of that which goes each second, for someone with 60 Will. Less Will, less of it
    val guest: Guest? = null,          // someone fighting beside them who has to last until the end
    val shadow: Int = 0,
    val disease: Int = 0,
    val cold: Int = 0,                 // how much it slows the damage and healing of anyone without Warmth, in percent
    val heat: Int = 0,
    val wakefulness: Int = 0,
    val takesBlood: Float = 0f,        // how much health it gets back for each point a blow takes. Its health is counted in much bigger numbers
    val badBloodCosts: Float = 0f,     // how much health it loses for each point instead, when the blood was bad
    val stageFlavor: String = ""
) {
    /** The living do. The dead don't. */
    val canBleed: Boolean get() = !hasNoBlood && steelLostPct <= 0f

    fun isQuarrelingAt(second: Int): Boolean = quarrelEverySec > 0 && second >= quarrelEverySec && second % quarrelEverySec < quarrelForSec

    /** Whether it charges at this second of the fight. */
    fun chargesAt(second: Int): Boolean {
        val since = second - chargeAtSec
        return charge > 0f && (since == 0 || (chargeEverySec > 0 && since > 0 && since % chargeEverySec == 0))
    }
}

/** Someone who fights beside them for one fight. Nobody can heal them. While they stand, inspirations are [inspires] times as likely. */
@Serializable
data class Guest(val name: String, val health: Float, val inspires: Float = 1f)

/** Something they work out by fighting this enemy, win or lose. */
@Serializable
data class Lesson(
    val id: String,         // counts as done from then on, so it can open something
    val after: String,      // the fight they have to have won first
    val line: String        // what the report says, the one time it's learned
)

@Serializable
data class Encounter(
    val id: String,
    val bandId: String,
    val name: String,
    val region: String,
    val landId: String = BREE_LAND,             // whose map it's on
    val difficulty: String,         // "easy" | "medium" | "hard" | "boss"
    val recLevel: Int,
    val flavorIntro: String,
    val flavorLine: String,
    val rewardMoneyMin: Int,
    val rewardMoneyMax: Int,
    val rewardMultiplier: Int,
    val chargeLine: String = "",                // what the fight screen says when it charges
    val overrunLine: String = "",               // ends the sentence about the charge, after a loss to an enemy that charges
    val finds: List<String> = emptyList(),      // ingredients the band might come across after a win
    val cuttings: List<String> = emptyList(),   // plants they might bring back a cutting of, for the garden
    val spoils: Map<String, Int> = emptyMap(),  // what every win brings home, by ingredient
    val findOneIn: Int = 0,                     // the chance of finding one of those. 0 means never
    val enemyCategory: String? = null, // "orc"|"dragon"|"shadow"|"wraith"|"nature"|null — what a relic can be made for
    val grimoireDrops: List<String> = emptyList(),
    val grievousWoundSpecs: List<GrievousWoundSpec> = emptyList(), // wound infliction config
    val x: Float = 0f,                          // where it is on the map, from 0 at the left to 1 at the right
    val y: Float = 0f,                          // and from 0 at the top to 1 at the bottom
    val approach: String = "",                  // read before they set out, for somewhere with several fights in it
    val deeper: String = "",                    // the fight after this one, with a campfire in between
    val picture: String = "",                   // where it is, for somewhere with a look of its own
    val wonLine: String = "",                   // what winning changed, in place of the usual words
    val lostLine: String = "",
    val winXp: Int = 0,                         // what winning gives each of them. 0 = the usual
    val firstWinLine: String = "",               // what they came across there, the first time they won
    val lesson: Lesson? = null,
    val needs: String = "",                      // what has to be done before it's on the map at all
    val raisesToLevel: Int = 0,                 // winning brings anyone below this level up to it. 0 = it only gives the usual XP
    val parked: Boolean = false,                // kept for a later zone, and hidden from the player
    val stages: List<Stage>
)

/** What going into this fight now would teach them, or null. */
fun Encounter.lessonFor(done: Set<String>): Lesson? = lesson?.takeIf { it.after in done && it.id !in done }

/** A fight opens once the company reaches its level. */
fun Encounter.isOpenTo(bandLevel: Int): Boolean = bandLevel >= recLevel
