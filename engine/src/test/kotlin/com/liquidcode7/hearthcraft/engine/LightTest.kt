package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Keeper heals by giving of his own light. When he has given all he can, he can only fight. */
class LightTest {
    private fun stage(drain: Float = 0f, spike: Float = 0f, seconds: Int = 1500) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = FightType.HOLD, durationSec = seconds,
        drain = drain, spike = spike, spikeIntervalSec = 10, physMitPct = 0f
    )

    private fun keeper(vitality: Float = 3f, unfed: Float = vitality, will: Float = 5f) =
        MemberInput("keeper", "keeper", 0f, 0f, vitality, will, fate = 0f, unfedVitality = unfed)
    private fun friend(vitality: Float = 60f, rest: Float = 1f) =
        MemberInput("warden", "warden", 0f, 0f, vitality, 0f, fate = 0f, recoveryBuffMult = rest)

    // He only has to stand there, so nobody loses heart and the light is all that matters.
    private val captain = MemberInput("captain", "captain", 0f, 0f, 200f, 0f, fate = 0f)

    private fun healed(keeper: MemberInput, friend: MemberInput = friend()) =
        EncounterEngine.resolve(stage(drain = 10f), listOf(friend, keeper, captain.copy(recoveryBuffMult = friend.recoveryBuffMult)), 1L).healingByMember.getValue("keeper")

    @Test
    fun `his light only ever goes down, and healing stops when it's gone`() {
        val fight = EncounterEngine.resolve(stage(drain = 10f), listOf(friend(), keeper(), captain), 1L).snapshots
        assertEquals(1f, fight.first().light, 0.05f)
        assertTrue(fight.zipWithNext().all { (before, after) -> after.light <= before.light })
        val faded = fight.first { it.light <= 0f }
        assertEquals(faded.cumHeal["keeper"], fight.last().cumHeal["keeper"])
        assertTrue("he still fights", fight.last().cumDamage.getValue("keeper") > faded.cumDamage.getValue("keeper"))
    }

    @Test
    fun `nobody hurt means no light given`() {
        val fight = EncounterEngine.resolve(stage(), listOf(friend(), keeper()), 1L)
        assertEquals(1f, fight.snapshots.last().light, 0f)
        assertEquals(0, fight.keeperHealTicks)
    }

    @Test
    fun `he fights until someone is below half health, and only then heals`() {
        val fight = EncounterEngine.resolve(stage(drain = 10f), listOf(friend(), keeper(), captain), 1L).snapshots
        val healthiest = fight.first().memberHp
        val firstHeal = fight.indexOfFirst { it.light < 1f }
        assertTrue("he never healed", firstHeal > 0)
        val before = fight[firstHeal - 1].memberHp
        assertTrue("someone was hurt before that", before.any { (id, hp) -> hp < healthiest.getValue(id) * 0.9f })
        assertTrue("he healed before anyone was near half", before.any { (id, hp) -> hp < healthiest.getValue(id) * 0.55f })
        assertEquals("he fought the whole time", 0f, fight[firstHeal - 1].cumHeal["keeper"] ?: 0f, 0f)
    }

    @Test
    fun `more Will heals faster but gives no more in all`() =
        assertEquals(healed(keeper(will = 5f)), healed(keeper(will = 8f)), 1f)

    @Test
    fun `a Vitality meal adds to his light, but most of it is always there`() {
        val unfed = healed(keeper(vitality = 3f))
        val fed = healed(keeper(vitality = 4.5f, unfed = 3f))
        assertTrue("$fed after $unfed", fed > unfed)
        assertTrue("half again the Vitality gives much less than half again the light", fed < unfed * 1.25f)
    }

    @Test
    fun `someone well rested gets more from the same light`() =
        assertEquals(healed(keeper()) * 1.2f, healed(keeper().copy(recoveryBuffMult = 1.2f), friend(rest = 1.2f)), 2f)

    @Test
    fun `he can get someone up three times, and it takes none of his light`() {
        // Nothing heals here but the rescues, because one hit always brings his friend down.
        val fights = (1L..40L).map { EncounterEngine.resolve(stage(spike = 60f), listOf(friend(vitality = 0.5f), keeper(vitality = 60f)), it) }
        assertEquals(RESCUES, fights.maxOf { it.rescuesUsed })
        val fight = fights.first { it.rescuesUsed == RESCUES }
        assertEquals(RESCUES, fight.snapshots.first().rescuesLeft)
        assertTrue("nobody has a skill to thank", fights.all { it.fromSkills.isEmpty() })
        assertEquals(0, fight.snapshots.last().rescuesLeft)
        fight.snapshots.zipWithNext().filter { (before, after) -> after.rescuesLeft!! < before.rescuesLeft!! }.also { assertEquals(RESCUES, it.size) }
            .forEach { (before, after) -> assertTrue("a rescue took light", before.light - after.light < 0.05f) }
    }

    @Test
    fun `when the Captain and someone else fall together, he gets the Captain up first`() {
        // The same health and a steady drain, so both go down in the same second.
        val frail = friend(vitality = 1f)
        val fight = EncounterEngine.resolve(
            stage(drain = 100f), listOf(frail, keeper(vitality = 60f, will = 0f), captain.copy(vitality = 1f)), 1L
        ).snapshots
        val fell = fight.first { it.wounds.isNotEmpty() }
        assertEquals(setOf("warden", "captain"), fell.wounds.keys)
        assertTrue("the Captain is up", fell.memberHp.getValue("captain") > 0f)
        assertEquals("the other waits", 0f, fell.memberHp.getValue("warden"), 0f)
    }
}
