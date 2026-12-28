package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val WITH_HIM = 1.15f / 0.7f     // his presence adds 15%, and losing heart takes 30%
private const val ENDLESS = 100_000_000   // more health than anyone could get through

/** What each stat does in a fight, and what the Captain brings to it. */
class StatEffectsTest {
    private fun stage(drain: Float = 0f, spike: Float = 0f, every: Int = 5, seconds: Int = 600) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = FightType.DEFEAT, durationSec = seconds,
        resolve = ENDLESS, drain = drain, spike = spike, spikeIntervalSec = every, physMitPct = 0f
    )

    private fun member(role: String, might: Float = 0f, agility: Float = 0f, vitality: Float = 50f, will: Float = 0f) =
        MemberInput(role, role, might, agility, vitality, will, fate = 0f)

    private fun healthLost(member: MemberInput, stage: Stage, seed: Long = 1L): Float {
        val r = EncounterEngine.resolve(stage, listOf(member), seed)
        return r.memberMaxHp.getValue(member.id) - r.snapshots.last().memberHp.getValue(member.id)
    }

    @Test
    fun `without the Captain the others hit softer and everything hurts them more`() {
        val steady = stage(drain = 0.4f)
        val fighter = member("fighter", agility = 5f)
        val led = EncounterEngine.resolve(steady, listOf(fighter, member("captain")), 1L)      // no Might, so no bonus to muddy it
        val alone = EncounterEngine.resolve(steady, listOf(fighter), 1L)
        fun lost(r: EncounterResult) = r.memberMaxHp.getValue("fighter") - r.snapshots.last().memberHp.getValue("fighter")
        assertEquals(led.damageByMember.getValue("fighter") * 0.7f, alone.damageByMember.getValue("fighter"), 60f)
        assertEquals(lost(led) * 1.25f, lost(alone), 0.5f)
    }

    // ── Might and Agility ────────────────────────────────────────────────────

    @Test
    fun `might makes every hit hurt a little less`() {
        val hits = stage(spike = 10f)
        val soft = healthLost(member("warden"), hits)
        val tough = healthLost(member("warden", might = 5f), hits)
        assertTrue("$tough should be below $soft", tough < soft)
        assertTrue("only a little: $tough of $soft", tough > soft * 0.85f)
    }

    @Test
    fun `agility avoids some hits completely`() {
        val hits = stage(spike = 10f)
        val slow = (1L..50L).map { healthLost(member("warden"), hits, it) }.average()
        val quick = (1L..50L).map { healthLost(member("warden", agility = 5f), hits, it) }.average()
        assertTrue("$quick should be well below $slow", quick < slow * 0.95)
    }

    @Test
    fun `neither one helps against a steady drain`() {
        val drain = stage(drain = 2f)
        assertEquals(healthLost(member("warden"), drain), healthLost(member("warden", might = 20f, agility = 20f), drain), 0.01f)
    }

    @Test
    fun `eating for health protects better than eating for toughness or dodge`() {
        fun lasts(m: MemberInput) = (1L..100L).map {
            EncounterEngine.resolve(stage(spike = 40f, seconds = 3000), listOf(m), it, recordTicks = false).endedAtSec
        }.average()
        val hungry = member("warden", might = 5f, agility = 5f, vitality = 5f)
        val health = lasts(hungry.copy(vitality = 7f)) - lasts(hungry)
        assertTrue(lasts(hungry.copy(might = 7f)) - lasts(hungry) < health / 2)
        assertTrue(lasts(hungry.copy(agility = 7f)) - lasts(hungry) < health / 2)
    }

    // ── Damage ───────────────────────────────────────────────────────────────

    @Test
    fun `both Fighters hit equally hard, and only their own stat counts`() {
        val ranged = member("fighter", might = 3f, agility = 5f)
        val melee = member("fighter", might = 5f, agility = 3f)
        assertEquals(EncounterEngine.rawDps(ranged), EncounterEngine.rawDps(melee), 0.001f)
        assertEquals(EncounterEngine.rawDps(ranged), EncounterEngine.rawDps(ranged.copy(might = 4f)), 0.001f)
    }

    // ── The Captain ──────────────────────────────────────────────────────────

    private val warden = member("warden", might = 5f)
    private fun captain(might: Float = 4f, vitality: Float = 50f) = member("captain", might, vitality = vitality, will = 4f)
    private fun damage(party: List<MemberInput>, id: String, stage: Stage = stage()) =
        EncounterEngine.resolve(stage, party, 1L).damageByMember.getValue(id)

    @Test
    fun `the others hit much harder while the Captain stands`() {
        val alone = damage(listOf(warden), "warden")
        assertEquals(WITH_HIM, damage(listOf(warden, captain()), "warden") / alone, 0.02f)
    }

    @Test
    fun `his Might makes it stronger`() {
        assertTrue(damage(listOf(warden, captain(might = 6f)), "warden") > damage(listOf(warden, captain()), "warden"))
    }

    @Test
    fun `it doesn't raise his own damage`() {
        val ratio = damage(listOf(warden, captain()), "captain") / damage(listOf(captain()), "captain")
        assertEquals(1f, ratio, 0.01f)
    }

    @Test
    fun `when he falls it stops, and the report knows how much he gave and for how long he was down`() {
        // Same drain on both, but he has far less health, so he goes first and nobody can pick him up.
        val r = EncounterEngine.resolve(stage(drain = 16f), listOf(warden, captain(vitality = 2f)), 1L)
        val fellAt = r.snapshots.indexOfFirst { it.memberHp.getValue("captain") <= 0f }
        assertTrue(fellAt > 0)
        // How hard the Warden's blows were, on average.
        fun wardenBlows(from: Int, to: Int) = r.snapshots.subList(from, to + 1).zipWithNext { a, b -> b.cumDamage.getValue("warden") - a.cumDamage.getValue("warden") }.filter { it > 0f }.average().toFloat()
        assertEquals(WITH_HIM, wardenBlows(0, fellAt) / wardenBlows(fellAt, r.snapshots.lastIndex), 0.08f)
        assertEquals(r.endedAtSec - (fellAt + 1), r.captainDownSec)
        val whileStanding = r.snapshots[fellAt].cumDamage.getValue("warden")
        assertEquals(whileStanding * (1 - 1 / 1.15f), r.presenceDamage, whileStanding * 0.01f)
    }

    @Test
    fun `without him there's no presence to report`() {
        val r = EncounterEngine.resolve(stage(), listOf(warden), 1L)
        assertEquals(0f, r.presenceDamage, 0f)
        assertEquals(0, r.captainDownSec)
    }

    @Test
    fun `his Will makes his healing stronger`() {
        fun healed(will: Float) = EncounterEngine.resolve(
            stage(drain = 12f), listOf(warden, captain().copy(will = will)), 1L
        ).healingByMember.getValue("captain")
        assertTrue(healed(6f) > healed(4f) * 1.4f)
    }
}
