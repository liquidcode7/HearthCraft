package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.model.Wave
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val HEALTH = 100_000
private const val CRUSHING = 5_000f     // far more than anyone has

/** What's new in the Trollshaws: huge blows, enemies that hunt the hurt, bands that come in turn, and trolls caught by the dawn. */
class TrollshawsTest {
    private fun stage(
        objective: FightType = FightType.DEFEAT, seconds: Int = 200, health: Int = HEALTH, spike: Float = 0f, every: Int = 10, isHuge: Boolean = false,
        huntsHurt: Float = 0f, light: Float = 0f, breaksAt: Float = 0f, quarrelEvery: Int = 0, quarrelFor: Int = 0, waves: List<Wave> = emptyList()
    ) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = objective, durationSec = seconds, resolve = health, drain = 0f, spike = spike, spikeIntervalSec = every,
        physMitPct = 0f, isHuge = isHuge, huntsHurt = huntsHurt, lightHurtsPct = light, breaksAtPct = breaksAt, quarrelEverySec = quarrelEvery, quarrelForSec = quarrelFor, waves = waves
    )

    // No fate, so no luck. No agility, so no dodging.
    private fun person(id: String, role: String = "fighter", might: Float = 10f, grade: Grade? = Grade.FINE, health: Float = 1f) =
        MemberInput(id, role, might, 0f, 20f, 10f, fate = 0f, grade = grade, startHealth = health)

    private fun fight(stage: Stage, vararg who: MemberInput, seed: Long = 1L) = EncounterEngine.resolve(stage, who.toList(), seed)
    private fun hits(result: EncounterResult, id: String) = result.snapshots.map { it.memberHp.getValue(id) }.zipWithNext().count { (before, after) -> after < before }

    // ── Huge blows ──

    @Test
    fun `a huge blow can't drop someone who's healthy and fed, but the next one can`() {
        val result = fight(stage(spike = CRUSHING, isHuge = true), person("a"))
        val health = result.snapshots.map { it.memberHp.getValue("a") }
        val afterFirst = health.first { it < health.first() }
        assertTrue("left with $afterFirst", afterFirst > 0f)
        assertEquals(0f, health.last(), 0f)
        assertEquals(1, result.woundsByMember.getValue("a"))
    }

    @Test
    fun `a huge blow drops someone who's hungry or already hurt`() {
        for (who in listOf(person("a", grade = null), person("a", health = 0.8f)))
            assertEquals(1, hits(fight(stage(spike = CRUSHING, isHuge = true), who), "a"))
    }

    @Test
    fun `an ordinary blow that hard drops anyone`() =
        assertEquals(1, hits(fight(stage(spike = CRUSHING), person("a")), "a"))

    // ── Hunting the hurt ──

    @Test
    fun `an enemy that hunts goes for whoever is worst off`() {
        val result = fight(stage(seconds = 60, spike = 5f, every = 4, huntsHurt = 1f), person("well"), person("hurt", health = 0.9f))
        assertEquals(0, hits(result, "well"))
        assertTrue(hits(result, "hurt") > 5)
    }

    // ── Light ──

    @Test
    fun `Light hurts a troll more and steel doesn't`() {
        fun done(role: String, light: Float) = fight(stage(light = light, seconds = 60), person("a", role)).damageByMember.getValue("a")
        assertEquals(done("fighter", 0f), done("fighter", 25f), 0.01f)
        assertEquals(done("keeper", 0f) * 1.25f, done("keeper", 25f), 1f)
        assertTrue(done("captain", 25f) in done("captain", 0f) * 1.1f..done("captain", 0f) * 1.15f)     // half of his is Light
    }

    // ── Until dawn ──

    @Test
    fun `dawn wins it only if the trolls were hurt enough, and not a second sooner`() {
        val done = fight(stage(FightType.UNTIL_DAWN, breaksAt = 40f), person("a")).damageByMember.getValue("a").toInt()
        val hurtEnough = fight(stage(FightType.UNTIL_DAWN, breaksAt = 40f, health = done), person("a"))
        // Killing them outright ends it too, so give them a bit more than that.
        val alive = fight(stage(FightType.UNTIL_DAWN, breaksAt = 40f, health = done * 5 / 4), person("a"))
        val tooMuchLeft = fight(stage(FightType.UNTIL_DAWN, breaksAt = 40f, health = done * 3), person("a"))
        assertEquals(Outcome.VICTORY, hurtEnough.outcome)
        assertEquals(Outcome.VICTORY, alive.outcome)
        assertEquals(200, alive.endedAtSec)
        assertEquals(Outcome.STALEMATE, tooMuchLeft.outcome)
    }

    @Test
    fun `nobody left standing at dawn is a loss, however hurt the trolls are`() =
        assertEquals(Outcome.DEFEAT, fight(stage(FightType.UNTIL_DAWN, breaksAt = 99f, spike = CRUSHING), person("a")).outcome)

    @Test
    fun `no blows land while they quarrel`() {
        val quarrels = stage(seconds = 300, spike = 3f, every = 3, quarrelEvery = 60, quarrelFor = 20)
        val health = fight(quarrels, person("a")).snapshots.map { it.memberHp.getValue("a") }
        for (start in listOf(60, 120, 180, 240)) assertEquals("from $start", health[start - 2], health[start + 18], 0f)
        assertTrue(health.last() < health.first())
    }

    // ── Bands ──

    private fun wave(name: String, at: Int, health: Int = 1000, spike: Float = 0f, armor: Float = 0f) = Wave(name, health, spike, 5, armor, at)
    private fun bands(vararg waves: Wave, seconds: Int = 400) = stage(seconds = seconds, health = waves.sumOf { it.resolve }, waves = waves.toList())

    @Test
    fun `there's nobody to hit until the next band comes`() {
        val result = fight(bands(wave("first", 0, 500), wave("second", 100, 500)), person("a"))
        val left = result.snapshots.map { it.bossResolve }
        assertEquals(500f, left[60], 0.01f)
        assertEquals(500f, left[98], 0.01f)
        assertEquals(Outcome.VICTORY, result.outcome)
        assertTrue(result.endedAtSec > 100)
        // The blow that finishes a band counts in full, as it does for any enemy.
        assertTrue(result.damageByMember.getValue("a") in 1000f..1200f)
    }

    @Test
    fun `a band that isn't finished in time is still there with the next one`() {
        fun hitsBy(second: Int) = fight(bands(wave("first", 0, 90_000, spike = 1f), wave("second", second, 90_000, spike = 1f), seconds = 200), person("a")).let { hits(it, "a") }
        assertTrue(hitsBy(10) > hitsBy(199) * 1.5f)
    }

    @Test
    fun `each band has its own armor`() {
        val result = fight(bands(wave("bare", 0, 500), wave("iron", 100, 100_000, armor = 50f), seconds = 300), person("a"))
        val left = result.snapshots.map { it.bossResolve }
        val bare = left[0] - left[8]
        val iron = left[150] - left[158]
        assertTrue("bare $bare, iron $iron", iron in bare * 0.4f..bare * 0.6f)
    }

    @Test
    fun `the fight says which band is in front`() {
        val result = fight(bands(wave("first", 0, 500), wave("second", 100, 500)), person("a"))
        val band = effectsOver(result.snapshots).map { now -> now[ENEMY].orEmpty().find { it.id == State.BAND.name }?.amount }
        assertEquals(1, band[0])
        assertEquals(null, band[80])
        assertEquals(2, band[100])
    }

    @Test
    fun `bands never strike before they arrive`() =
        assertFalse(fight(bands(wave("first", 0, 500), wave("second", 100, 500, spike = 50f)), person("a")).snapshots.take(99).any { it.memberHp.getValue("a") < it.memberHp.values.max() })
}
