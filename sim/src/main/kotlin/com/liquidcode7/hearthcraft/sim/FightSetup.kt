package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.outfit
import com.liquidcode7.hearthcraft.data.model.Worn
import com.liquidcode7.hearthcraft.data.model.Outfit
import com.liquidcode7.hearthcraft.data.model.pairsOf
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.data.model.COMBAT_MAX_LEVEL
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Growth
import com.liquidcode7.hearthcraft.data.model.GrievousWoundSpec
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.data.model.SkillTree
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.model.canBeCarriedBy
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import com.liquidcode7.hearthcraft.data.model.coldKeptOut
import com.liquidcode7.hearthcraft.engine.Comfort
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.engine.plate
import com.liquidcode7.hearthcraft.engine.memberInput
import com.liquidcode7.hearthcraft.engine.partyOrder
import com.liquidcode7.hearthcraft.engine.with
import kotlinx.serialization.Serializable

private const val MAX_SECONDS = 7200   // two hours of fighting. Longer is a typo

/** Something about the request doesn't make sense. The message is written for a person. */
class BadSetup(message: String) : Exception(message)

@Serializable
data class Meal(val dish: String, val grade: Grade = Grade.FINE)

/** Enemy numbers to try instead of the ones in the data file. Null means leave it alone. */
@Serializable
data class EnemyChanges(
    val resolve: Int? = null,
    val drain: Float? = null,
    val spike: Float? = null,
    val spikeIntervalSec: Int? = null,
    val physMitPct: Float? = null,
    val growthPctPerMin: Float? = null,
    val breaksAtPct: Float? = null,
    val durationSec: Int? = null,
    val cold: Int? = null,
    val charge: Float? = null,
    val chargeAtSec: Int? = null,
    val chargeEverySec: Int? = null,
    val poison: Float? = null,
    val poisonSpreadsPct: Float? = null,
    val takesBlood: Float? = null
)

/** Everything needed to run a fight. People are named by role: "warden", "captain" and so on. */
@Serializable
data class FightSetup(
    val fightId: String,
    val level: Int,
    val food: Map<String, Meal> = emptyMap(),
    val warmth: Map<String, Grade> = emptyMap(),   // who has Warmth against the cold, and how good it is
    val relics: Map<String, String> = emptyMap(),  // who carries which relic
    val gear: Map<String, Meal> = emptyMap(),      // who wears both pieces of which set, and how good they are
    val addIns: Map<String, String> = emptyMap(),  // what's in whose meal from the spice shelf
    val potency: Map<String, Float> = emptyMap(),  // who drank a draught against armor, and how strong it is
    val hope: Map<String, Float> = emptyMap(),     // who drank a draught against dread, and the share of it that holds back
    val badBlood: Map<String, Float> = emptyMap(), // who drank the bad blood draught, and the share of their health that starts poisoned
    val woundPoison: Float = 0f,                   // the share of their health each blow poisons, for whoever drank it
    val pipes: Map<String, Comfort> = emptyMap(),  // what's in whose pipe
    val skills: Map<String, Set<String>> = emptyMap(), // what each of them has chosen, however many points that takes
    val missing: Set<String> = emptySet(),
    val luck: Long? = null,         // one playthrough's rolls for everyone's levels. Without it they're exactly average
    val fighterBuild: String = "ranged",
    val changes: EnemyChanges = EnemyChanges()
)

/** A setup turned into what the engine takes. */
class PreparedFight(val stage: Stage, val party: List<MemberInput>, val woundSpecs: List<GrievousWoundSpec>)

private fun check(ok: Boolean, problem: () -> String) { if (!ok) throw BadSetup(problem()) }

fun findFight(data: GameData, id: String): Encounter =
    data.fights.find { it.id == id } ?: throw BadSetup("There's no fight called \"$id\".")

fun rolesIn(data: GameData, bandId: String): List<String> =
    partyOrder(data.members.filter { it.bandId == bandId }).map { it.role.lowercase() }.distinct()   // two Fighters, one place

/** The dishes a band can eat: everyone's, plus its own. */
fun dishesFor(data: GameData, bandId: String): List<Recipe> =
    data.recipes.filter { it.recipeClass == "food" && it.band in listOf("all", bandId) }

private fun findDish(data: GameData, bandId: String, id: String): Recipe =
    dishesFor(data, bandId).let { it + pairsOf(it) }.find { it.id == id } ?: throw BadSetup("This band has no dish called \"$id\".")

private fun findRelic(data: GameData, id: String): Relic =
    data.relics.find { it.id == id } ?: throw BadSetup("There's no relic called \"$id\". There's: ${data.relics.joinToString { it.id }}.")

private fun relicFor(member: BandMember, data: GameData, id: String): Relic {
    val relic = findRelic(data, id)
    check(relic.canBeCarriedBy(member.role, member.fighterBuild)) {
        "${member.name} can't use the ${relic.name}. It's for: ${relic.carriedBy}."
    }
    return relic
}

private fun outfitFor(data: GameData, both: Meal): Outfit {
    val pieces = data.gear.patterns.filter { it.set.lowercase() == both.dish }
    check(pieces.isNotEmpty()) { "There's no gear called \"${both.dish}\". There's: ${data.gear.patterns.map { it.set.lowercase() }.distinct().joinToString()}." }
    return data.gear.outfit(pieces.map { Worn(it, both.grade) })
}

private fun findAddIn(data: GameData, id: String): AddIn =
    data.addIns.find { it.id == id } ?: throw BadSetup("There's no add-in called \"$id\". There's: ${data.addIns.joinToString { it.id }}.")

private fun treeFor(data: GameData, role: String): SkillTree =
    data.skills.of(role) ?: throw BadSetup("The ${role.lowercase()} has no skills yet.")

/** Each one needs the ones before it, and only one side of a color can be open. */
private fun checkSkills(tree: SkillTree, chosen: Set<String>) {
    val unknown = chosen.firstOrNull { id -> tree.skills.none { it.id == id } }
    check(unknown == null) { "There's no skill called \"$unknown\". There's: ${tree.skills.joinToString { it.id }}." }
    val inOrder = chosen.sortedBy { id -> tree.skills.indexOfFirst { it.id == id } }.fold(emptySet<String>()) { now, id -> tree.tapped(id, now, chosen.size) }
    check(inOrder == chosen) { "Those skills don't go together. Each needs the ones before it, on one side of its color." }
}

fun prepare(data: GameData, setup: FightSetup): PreparedFight {
    val fight = findFight(data, setup.fightId)
    checkParty(rolesIn(data, fight.bandId), setup)
    setup.skills.forEach { (role, chosen) -> checkSkills(treeFor(data, role), chosen) }
    val party = partyOrder(chosenMembers(data.members, fight.bandId, setup.fighterBuild))
        .filter { it.role.lowercase() !in setup.missing }
        .map { member ->
            val plate = setup.food[member.role.lowercase()]?.let { findDish(data, fight.bandId, it.dish).plate(it.grade) }
            memberInput(
                member, data.curves, setup.level, plate, setup.potency[member.role.lowercase()] ?: 0f,
                warmth = setup.warmth[member.role.lowercase()]?.let(::coldKeptOut) ?: 0f,
                relic = setup.relics[member.role.lowercase()]?.let { relicFor(member, data, it) },
                enemyCategory = fight.enemyCategory,
                growth = setup.luck?.let(::Growth),
                outfit = setup.gear[member.role.lowercase()]?.let { outfitFor(data, it) } ?: Outfit()
            ).with(setup.addIns[member.role.lowercase()]?.let { findAddIn(data, it) }).copy(
                skills = setup.skills[member.role.lowercase()]?.let { treeFor(data, member.role).effectsOf(it) }.orEmpty(),
                comfort = setup.pipes[member.role.lowercase()],
                hope = setup.hope[member.role.lowercase()] ?: 0f,
                hasBadBlood = member.role.lowercase() in setup.badBlood,
                startPoison = setup.badBlood[member.role.lowercase()] ?: 0f,
                woundPoison = if (member.role.lowercase() in setup.badBlood) setup.woundPoison else 0f
            )
        }
    return PreparedFight(changed(fight.stages.first(), setup.changes), party, fight.grievousWoundSpecs)
}

private fun checkParty(roles: List<String>, setup: FightSetup) {
    check(setup.level in 1..COMBAT_MAX_LEVEL) { "The level has to be 1 to $COMBAT_MAX_LEVEL." }
    check(setup.fighterBuild in listOf("ranged", "melee")) { "The fighter is ranged or melee, not \"${setup.fighterBuild}\"." }
    check(setup.potency.values.all { it.isFinite() && it >= 0f }) { "The draught's potency can't be below 0." }
    check(setup.hope.values.all { it in 0f..1f }) { "Hope holds back 0 to 1 of the dread." }
    check(setup.badBlood.values.all { it in 0f..1f }) { "Bad blood starts 0 to 1 of their health poisoned." }
    check(setup.woundPoison in 0f..1f) { "Each blow poisons 0 to 1 of their health." }
    val unknown = (setup.food.keys + setup.warmth.keys + setup.potency.keys + setup.hope.keys + setup.badBlood.keys + setup.relics.keys + setup.addIns.keys + setup.pipes.keys + setup.skills.keys + setup.missing).firstOrNull { it !in roles }
    check(unknown == null) { "There's no \"$unknown\" in this band. It has: ${roles.joinToString()}." }
    check(!setup.missing.containsAll(roles)) { "Then nobody is fighting." }
    val absentEater = setup.food.keys.firstOrNull { it in setup.missing }
    check(absentEater == null) { "The $absentEater is missing, so they can't eat." }
    val absentDrinker = (setup.warmth.keys + setup.potency.keys + setup.hope.keys + setup.badBlood.keys).firstOrNull { it in setup.missing }
    check(absentDrinker == null) { "The $absentDrinker is missing, so they can't drink." }
    val wrongPipe = setup.pipes.entries.firstOrNull { (role, comfort) -> !comfort.suits(role, hasFireNext = true) }
    check(wrongPipe == null) { "${wrongPipe?.value?.name?.lowercase()} does nothing for the ${wrongPipe?.key}." }
    val unfed = setup.addIns.keys.firstOrNull { it !in setup.food }
    check(unfed == null) { "The $unfed has no meal to put it in." }
    val absentBearer = setup.relics.keys.firstOrNull { it in setup.missing }
    check(absentBearer == null) { "The $absentBearer is missing, so they can't carry anything." }
}

private fun changed(stage: Stage, changes: EnemyChanges): Stage {
    val result = stage.copy(
        resolve = changes.resolve ?: stage.resolve,
        drain = changes.drain ?: stage.drain,
        spike = changes.spike ?: stage.spike,
        spikeIntervalSec = changes.spikeIntervalSec ?: stage.spikeIntervalSec,
        physMitPct = changes.physMitPct ?: stage.physMitPct,
        growthPctPerMin = changes.growthPctPerMin ?: stage.growthPctPerMin,
        breaksAtPct = changes.breaksAtPct ?: stage.breaksAtPct,
        durationSec = changes.durationSec ?: stage.durationSec,
        cold = changes.cold ?: stage.cold,
        poison = changes.poison ?: stage.poison,
        poisonSpreadsPct = changes.poisonSpreadsPct ?: stage.poisonSpreadsPct,
        takesBlood = changes.takesBlood ?: stage.takesBlood,
        charge = changes.charge ?: stage.charge,
        chargeAtSec = changes.chargeAtSec ?: stage.chargeAtSec,
        chargeEverySec = changes.chargeEverySec ?: stage.chargeEverySec
    )
    check(result.resolve > 0 || result.objective == FightType.HOLD) { "The enemy's health has to be above 0." }
    check(result.drain.isFinite() && result.drain >= 0f) { "The drain can't be below 0." }
    check(result.spike.isFinite() && result.spike >= 0f) { "The size of the hits can't be below 0." }
    check(result.spikeIntervalSec > 0) { "The time between hits has to be at least 1 second." }
    check(result.physMitPct in 0f..100f) { "The armor has to be 0 to 100." }
    check(result.growthPctPerMin.isFinite() && result.growthPctPerMin >= 0f) { "The growth can't be below 0." }
    check(result.breaksAtPct in 0f..99f) { "The health it gives up at has to be 0 to 99." }
    check(result.charge.isFinite() && result.charge >= 0f) { "The charge can't be below 0." }
    check(result.charge == 0f || result.chargeAtSec in 1..result.durationSec) { "The charge has to come during the fight." }
    check(result.chargeEverySec >= 0) { "The time between charges can't be below 0." }
    check(result.poison.isFinite() && result.poison >= 0f) { "The poison can't be below 0." }
    check(result.takesBlood.isFinite() && result.takesBlood >= 0f) { "The blood it takes can't be below 0." }
    check(result.poisonSpreadsPct in 0f..100f) { "The poison has to spread by 0 to 100." }
    check(result.cold in 0..100) { "The cold has to be 0 to 100." }
    check(result.durationSec in 1..MAX_SECONDS) { "The length has to be 1 to $MAX_SECONDS seconds." }
    return result
}
