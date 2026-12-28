package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.GrievousWoundSpec
import com.liquidcode7.hearthcraft.data.model.GrowthCurve
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

private const val VETERAN_LEVEL = 15   // high enough that fights at rec level 1 to 9 play out differently
private const val STRONG_DRAUGHT = 65f // the better of the two potency draughts on the Missions screen
private val POINTS = listOf(6, 8, 10, 13, 16)   // what Bree-land's food added when these were recorded
private const val REST_BONUS = 1.2f    // a typical healing boost after the Houses of Healing

/**
 * Every fight, recorded blow by blow.
 * If this fails, the fight rules changed. That's a bug unless changing them was the point.
 *
 * The fights and people are frozen copies in resources/golden, so editing the game's
 * data files never breaks this. When a rule changes on purpose, copy the new recording
 * from the path in the failure message over golden/fights.txt.
 */
class GoldenFightsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun text(name: String) = javaClass.classLoader!!.getResourceAsStream("golden/$name")!!.bufferedReader().readText()

    private val encounters: List<Encounter> = json.decodeFromString(text("encounters.json"))
    private val members: List<BandMember> = json.decodeFromString(text("band_members.json"))
    private val curves: List<GrowthCurve> = json.decodeFromString(text("growth_curves.json"))

    private data class Plan(val name: String, val potency: Float, val restBonus: Float, val plateFor: (role: String, build: String) -> Plate?)

    private fun damagePlate(role: String, build: String) = Plate(
        boosts = listOf(when (role) { "warden" -> "mig"; "fighter" -> if (build == "melee") "mig" else "agi"; else -> "wil" }),
        points = POINTS, grade = Grade.FINE
    )

    private val plans = listOf(
        Plan("hungry", 0f, 1f) { _, _ -> null },
        Plan("damage", 0f, 1f, ::damagePlate),
        Plan("damage+draught+rested", STRONG_DRAUGHT, REST_BONUS, ::damagePlate),
        Plan("vitality", STRONG_DRAUGHT, 1f) { _, _ -> Plate(listOf("vit"), POINTS, Grade.PRISTINE) }
    )

    // No fight has wound types that need a roll, so give them some to cover that code too.
    private val woundSpecs = listOf(GrievousWoundSpec("physical", chance = 0.5f), GrievousWoundSpec("will", chance = 0.5f))

    // These were recorded when a melee Fighter was the same person with Might and Agility swapped.
    private fun meleeTwin(member: BandMember): BandMember =
        if (member.role.lowercase() != "fighter") member
        else member.copy(fighterBuild = "melee", startingMight = member.startingAgility, startingAgility = member.startingMight)

    private fun party(bandId: String, level: Int, build: String, plan: Plan): List<MemberInput> =
        partyOrder(members.filter { it.bandId == bandId }).map { if (build == "melee") meleeTwin(it) else it }.map { member ->
            memberInput(
                member, curves, level, plan.plateFor(member.role.lowercase(), build), plan.potency, plan.restBonus
            )
        }

    // What's needed for the barrows was added after these were recorded, and none of it touches these fights.
    private fun asRecorded(r: EncounterResult): String =
        r.copy(healthLeft = emptyMap(), manaLeft = 0f, damageLostToCold = 0f, healingLostToCold = 0f, damageLostToSteel = 0f, damageFromStance = emptyMap()).toString()
            .replace(", healthLeft={}, manaLeft=0.0, damageLostToCold=0.0, healingLostToCold=0.0, damageLostToSteel=0.0, damageFromStance={}, damageFromOpenings=0.0)", ")")

    // A readable summary, then a hash of everything the engine reported, every tick included.
    private fun describe(r: EncounterResult): String {
        val hash = MessageDigest.getInstance("SHA-256").digest(asRecorded(r).toByteArray())
            .take(8).joinToString("") { "%02x".format(it) }
        return "${r.outcome} at ${r.endedAtSec}s, ${r.resolveRemainingFraction} left, wounds ${r.woundsByMember.values}, $hash"
    }

    private fun record(): String = buildString {
        for (encounter in encounters) for (level in listOf(encounter.recLevel, VETERAN_LEVEL))
            for (build in listOf("ranged", "melee")) for (plan in plans) for (seed in 1L..2L) {
                val result = EncounterEngine.resolve(
                    encounter.stages.first(), party(encounter.bandId, level, build, plan), seed, woundSpecs
                )
                appendLine("${encounter.id} L$level $build ${plan.name} #$seed: ${describe(result)}")
            }
    }

    @Test
    fun `every fight plays out exactly as it was recorded`() {
        val now = record()
        val saved = File("build/golden-fights.txt").apply { parentFile.mkdirs(); writeText(now) }
        assertEquals("Fight rules changed. New recording: ${saved.absolutePath}", text("fights.txt"), now)
    }

    @Test
    fun `wounds show up when they happen, not before`() {
        for (encounter in encounters) {
            val hungry = EncounterEngine.resolve(
                encounter.stages.first(), party(encounter.bandId, encounter.recLevel, "ranged", plans[0]), 1L, woundSpecs
            )
            assertEquals(emptyMap<String, Int>(), hungry.snapshots.first().wounds)
            assertEquals(hungry.woundsByMember.filterValues { it > 0 }, hungry.snapshots.last().wounds)
        }
    }

    @Test
    fun `the longest replay fits in one saved row`() {
        // Android can't read a database row bigger than about 2 MB.
        val longest = encounters.maxOf { encounter ->
            val fight = EncounterEngine.resolve(
                encounter.stages.first(), party(encounter.bandId, VETERAN_LEVEL, "ranged", plans[3]), 1L, woundSpecs
            )
            val bytesPerTick = Json.encodeToString(fight.snapshots).length / fight.snapshots.size
            bytesPerTick * encounter.stages.first().durationSec
        }
        assertTrue("$longest bytes", longest < 1_500_000)
    }

    @Test
    fun `skipping the replay doesn't change the fight`() {
        for (encounter in encounters) {
            val stage = encounter.stages.first()
            val party = party(encounter.bandId, encounter.recLevel, "ranged", plans[1])
            val watched = EncounterEngine.resolve(stage, party, 1L, woundSpecs)
            val unwatched = EncounterEngine.resolve(stage, party, 1L, woundSpecs, recordTicks = false)
            assertEquals(watched.copy(snapshots = emptyList()), unwatched)
        }
    }
}
