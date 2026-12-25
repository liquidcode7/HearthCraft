package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.GrievousWoundSpec
import com.liquidcode7.hearthcraft.data.model.GrowthCurve
import com.liquidcode7.hearthcraft.data.model.gradeMultiplier
import com.liquidcode7.hearthcraft.data.model.growthCurveKeyForRole
import com.liquidcode7.hearthcraft.data.model.memberStatsAtLevel
import com.liquidcode7.hearthcraft.data.repository.BandRepository
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.security.MessageDigest

private const val VETERAN_LEVEL = 15   // high enough that fights at rec level 1 to 9 play out differently
private const val STRONG_DRAUGHT = 65f // the better of the two potency draughts on the Missions screen
private const val REST_BONUS = 1.2f    // a typical healing boost after the Houses of Healing

/**
 * Every fight, recorded blow by blow in December 2026 before the redesign changed any rules.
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

    private data class Plate(val stat: String, val boost: Int, val grade: Grade)
    private data class Plan(val name: String, val potency: Float, val restBonus: Float, val plateFor: (role: String, build: String) -> Plate?)

    private fun damagePlate(role: String, build: String) = Plate(
        stat = when (role) { "warden" -> "mig"; "fighter" -> if (build == "melee") "mig" else "agi"; else -> "wil" },
        boost = 2, grade = Grade.FINE
    )

    private val plans = listOf(
        Plan("hungry", 0f, 1f) { _, _ -> null },
        Plan("damage", 0f, 1f, ::damagePlate),
        Plan("damage+draught+rested", STRONG_DRAUGHT, REST_BONUS, ::damagePlate),
        Plan("vitality", STRONG_DRAUGHT, 1f) { _, _ -> Plate("vit", 4, Grade.PRISTINE) }
    )

    // No fight has wound types that need a roll, so give them some to cover that code too.
    private val woundSpecs = listOf(GrievousWoundSpec("physical", chance = 0.5f), GrievousWoundSpec("will", chance = 0.5f))

    private fun party(bandId: String, level: Int, build: String, plan: Plan): List<MemberInput> {
        val roleOrder = listOf("warden", "fighter", "keeper", "captain")
        return members.filter { it.bandId == bandId }.sortedBy { roleOrder.indexOf(it.role.lowercase()) }.map { member ->
            val curve = curves.find { it.role == growthCurveKeyForRole(member.role, build) }
            val stats = memberStatsAtLevel(member, curve, level, build)
            val plate = plan.plateFor(member.role.lowercase(), build)
            fun bonus(stat: String) =
                if (plate == null) 0f
                else BandRepository.statBonusFor(stat, plate.stat, plate.boost, null, 0) * gradeMultiplier(plate.grade)
            MemberInput(
                id = member.id, role = member.role.lowercase(),
                might = stats.might + bonus("mig"), agility = stats.agility + bonus("agi"),
                vitality = stats.vitality + bonus("vit"), will = stats.will + bonus("wil"), fate = stats.fate,
                draughtPotency = plan.potency, recoveryBuffMult = plan.restBonus
            )
        }
    }

    // A readable summary, then a hash of everything the engine reported, every tick included.
    private fun describe(r: EncounterResult): String {
        val hash = MessageDigest.getInstance("SHA-256").digest(r.toString().toByteArray())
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
}
