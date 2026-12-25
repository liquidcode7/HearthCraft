package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.Grade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Neighboring qualities can be a point apart near 100%. This many fights keeps luck
// from putting them in the wrong order.
private const val FIGHTS = 3000

/** Better food and better draughts have to help, using the real fights and dishes. */
class BalanceTest {
    // A dish suited to each person's job.
    private val dishFor = mapOf(
        "warden" to "goodmans_stew", "fighter" to "hedgerow_hand_pie",
        "keeper" to "brookcress_bannock", "captain" to "brookcress_bannock"
    )

    private fun winRate(fightId: String, level: Int, grade: Grade, potency: Float = 0f): Float {
        val setup = FightSetup(fightId, level, dishFor.mapValues { Meal(it.value, grade) }, potency)
        return runMany(prepare(realData, setup), FIGHTS, seed = 0).winPct
    }

    private fun assertNeverDrops(what: String, rates: List<Float>) =
        assertTrue("$what should never lower the win rate: $rates", rates.zipWithNext().all { (worse, better) -> better >= worse })

    @Test
    fun `better cooking helps against the neekerbreekers`() =
        assertNeverDrops("Better cooking", Grade.entries.map { winRate("greycloaks_neekerbreekers", 1, it) })

    @Test
    fun `better cooking helps against the wolves`() =
        assertNeverDrops("Better cooking", Grade.entries.map { winRate("greycloaks_wolves", 3, it) })

    @Test
    fun `better cooking helps against the goblins`() =
        assertNeverDrops("Better cooking", Grade.entries.map { winRate("greycloaks_goblins", 5, it) })

    @Test
    fun `a stronger draught helps against the goblins' armor`() =
        assertNeverDrops("A stronger draught", listOf(0f, 45f, 65f).map { winRate("greycloaks_goblins", 5, Grade.COMMON, it) })

    @Test
    fun `over a fight the Keeper and Captain do about 75 to the Fighter's 100, and the Warden 35`() {
        for (build in listOf("ranged", "melee")) {
            // Hits soft enough that nobody goes down, so this measures damage and nothing else.
            val setup = FightSetup("greycloaks_wolves", level = 1, fighterBuild = build, changes = EnemyChanges(drain = 1f, spike = 5f))
            val damage = runMany(prepare(realData, setup), 200, seed = 0).members.associate { it.role to it.avgDamage }
            fun share(role: String) = 100f * damage.getValue(role) / damage.getValue("fighter")
            assertEquals(75f, share("keeper"), 3f)
            assertEquals(75f, share("captain"), 3f)
            assertEquals(35f, share("warden"), 3f)
        }
    }
}
