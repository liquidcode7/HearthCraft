package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Everyone strikes real blows, and what each of the Fighter's skills does to them. */
class BlowsAndSkillsTest {
    // Nothing hurts anyone unless a test asks for it.
    private fun stage(drain: Float = 0f, spike: Float = 0f, every: Int = 10, seconds: Int = 240, steelLost: Float = 0f, growth: Float = 0f, type: FightType = FightType.DEFEAT) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = type, durationSec = seconds, resolve = 1_000_000,
        drain = drain, spike = spike, spikeIntervalSec = every, physMitPct = 0f, steelLostPct = steelLost, growthPctPerMin = growth
    )

    // No fate, so no luck, unless a test gives them some.
    private fun person(role: String, vararg skills: Pair<SkillEffect, Float>) = MemberInput(role, role, 10f, 0f, 20f, 10f, fate = 0f, skills = mapOf(*skills))
    private fun fight(stage: Stage, vararg people: MemberInput, seed: Long = 1L) = EncounterEngine.resolve(stage, people.toList(), seed)
    private fun EncounterResult.damageOf(id: String) = damageByMember.getValue(id)
    private fun EncounterResult.did(effect: SkillEffect, id: String = "fighter") = fromSkills[id]?.get(effect) ?: 0f

    /** The seconds someone did damage in. */
    private fun EncounterResult.blowsOf(id: String): List<Int> =
        snapshots.zipWithNext().filter { (a, b) -> b.cumDamage.getValue(id) > a.cumDamage.getValue(id) }.map { it.second.tick }

    @Test
    fun `everyone strikes in a rhythm, the Fighter faster than the rest`() {
        val everyone = fight(stage(), person("warden"), person("fighter"), person("keeper"), person("captain"))
        assertEquals(setOf(4), everyone.blowsOf("fighter").zipWithNext { a, b -> b - a }.toSet())
        for (id in listOf("warden", "keeper", "captain")) assertEquals(id, setOf(6), everyone.blowsOf(id).zipWithNext { a, b -> b - a }.toSet())
    }

    @Test
    fun `a blow is worth the seconds between them`() {
        val fighter = person("fighter")
        val done = fight(stage(), fighter).damageOf("fighter")
        val heartless = 0.7f        // the Captain isn't there
        assertEquals(EncounterEngine.rawDps(fighter) * 240 * heartless, done, done / 50)
    }

    @Test
    fun `luck waits for the next blow, and makes it twice as hard for the Fighter`() {
        val fight = fight(stage(seconds = 900), person("fighter").copy(fate = 10f))
        val struck = fight.snapshots.flatMap { it.fateHits }
        assertTrue("${struck.size}", struck.isNotEmpty())
        assertTrue("only on a blow", fight.snapshots.filter { it.fateHits.isNotEmpty() && it.tick > 1 }.all { it.tick in fight.blowsOf("fighter") })
        val plain = EncounterEngine.rawDps(person("fighter")) * 4 * 0.7f
        for (hit in struck) assertEquals(plain * 2, hit.amount, plain * 0.25f)     // a blow varies by a tenth
    }

    @Test
    fun `a pipe can make the first three blows lucky ones`() {
        val fight = fight(stage(), person("fighter").copy(comfort = Comfort.LUCKY_START))
        assertEquals(3, fight.fateHits)
        assertEquals(fight.blowsOf("fighter").take(3), fight.snapshots.filter { it.fateHits.isNotEmpty() }.map { it.tick })
    }

    @Test
    fun `hits a little harder`() {
        val usual = fight(stage(), person("fighter")).damageOf("fighter")
        val harder = fight(stage(), person("fighter", SkillEffect.HITS_HARDER to 0.05f))
        assertEquals(usual * 1.05f, harder.damageOf("fighter"), 1f)
        assertEquals("and the report knows", usual * 0.05f, harder.did(SkillEffect.HITS_HARDER), 1f)
    }

    @Test
    fun `lucky hits come more often`() {
        fun hits(vararg skills: Pair<SkillEffect, Float>) = (1L..60L).sumOf { fight(stage(), person("fighter", *skills).copy(fate = 5f), seed = it).fateHits }
        assertTrue(hits(SkillEffect.LUCKIER to 0.5f) > hits() * 1.2)
    }

    @Test
    fun `a lucky hit is followed by another, and that one by nothing`() {
        val lucky = person("fighter", SkillEffect.LUCK_FOLLOWS to 1f).copy(comfort = Comfort.LUCKY_START)
        val fight = fight(stage(), lucky)
        assertEquals("three from the pipe, and one more", 4, fight.fateHits)
        assertEquals(fight.blowsOf("fighter").take(4), fight.snapshots.filter { it.fateHits.isNotEmpty() }.map { it.tick })
        assertTrue(fight.did(SkillEffect.LUCK_FOLLOWS) > 0f)
    }

    @Test
    fun `blows leave the enemy bleeding, and the dead don't bleed`() {
        val bleeding = person("fighter", SkillEffect.BLEEDING to 0.1f)
        val usual = fight(stage(), person("fighter")).damageOf("fighter")
        val fight = fight(stage(), bleeding)
        assertEquals(usual * 1.1f, fight.damageOf("fighter"), usual / 50)
        assertEquals(fight.damageOf("fighter") - usual, fight.did(SkillEffect.BLEEDING), 1f)
        assertTrue(fight.snapshots[20].isBleeding)
        val dead = fight(stage(steelLost = 50f), bleeding)
        assertEquals(fight(stage(steelLost = 50f), person("fighter")).damageOf("fighter"), dead.damageOf("fighter"), 0.01f)
        assertFalse(dead.snapshots.any { it.isBleeding })
    }

    @Test
    fun `the bleeding gets worse the longer they keep at it`() {
        val fight = fight(stage(seconds = 480), person("fighter", SkillEffect.BLEEDING to 0.1f, SkillEffect.BLEEDING_GROWS to 0.3f))
        fun between(from: Int, to: Int) = fight.snapshots[to].cumDamage.getValue("fighter") - fight.snapshots[from].cumDamage.getValue("fighter")
        assertTrue(between(359, 479) > between(0, 120) * 1.15f)
    }

    @Test
    fun `takes a little less damage`() {
        fun lost(vararg skills: Pair<SkillEffect, Float>) = 1f - fight(stage(drain = 8f), person("fighter", *skills)).healthLeft.getValue("fighter")
        assertEquals(lost() * 0.95f, lost(SkillEffect.TAKES_LESS to 0.05f), 0.01f)
    }

    @Test
    fun `gets up once, and leaves the Keeper's rescues for the others`() {
        val strong = person("fighter", SkillEffect.GETS_UP to 0.5f).copy(startHealth = 0.02f)
        // Vitality keeps the Keeper on his feet, and he has nothing to heal with.
        val keeper = person("keeper").copy(vitality = 2_000f, unfedVitality = 0f, will = 0f)
        val fight = fight(stage(drain = 30f, seconds = 30), strong, keeper)
        assertEquals("on their own", 0, fight.rescuesUsed)
        assertEquals(1, fight.woundsByMember.getValue("fighter"))
        assertEquals(1f, fight.did(SkillEffect.GETS_UP), 0f)
        val most = fight.memberMaxHp.getValue("fighter")
        val health = fight.snapshots.map { it.memberHp.getValue("fighter") / most }
        val fell = health.indexOfFirst { it == 0f }
        val rose = health.withIndex().first { it.index > fell && it.value > 0f }
        assertEquals("they're down for a moment first", 5, rose.index - fell)
        assertEquals(0.5f, rose.value, 0.05f)
        val longer = fight(stage(drain = 400f, seconds = 60), strong, keeper)
        assertTrue("only once", longer.rescuesUsed > 0)
        assertEquals(1f, longer.did(SkillEffect.GETS_UP), 0f)
    }

    @Test
    fun `the last one to fall can still get up, and a Hold isn't won lying down`() {
        val last = person("fighter", SkillEffect.GETS_UP to 0.5f).copy(startHealth = 0.02f)
        val fight = fight(stage(drain = 30f, seconds = 200), last)
        assertEquals(Outcome.DEFEAT, fight.outcome)
        assertEquals("they fell twice", 2, fight.woundsByMember.getValue("fighter"))
        val plain = fight(stage(drain = 30f, seconds = 200), last.copy(skills = emptyMap()))
        assertTrue(fight.endedAtSec > plain.endedAtSec + 20)
        // The time runs out while they're still on the ground.
        val hold = fight(stage(drain = 30f, seconds = plain.endedAtSec + 2, type = FightType.HOLD), last)
        assertEquals(Outcome.DEFEAT, hold.outcome)
    }

    @Test
    fun `dodges more often, and answers with a harder blow`() {
        val quick = person("fighter", SkillEffect.DODGES to 0.3f)
        fun left(who: MemberInput) = (1L..40L).sumOf { fight(stage(spike = 40f), who, seed = it).healthLeft.getValue("fighter").toDouble() }
        assertTrue(left(quick) > left(person("fighter")) * 1.05)
        val answers = fight(stage(spike = 1f), person("fighter", SkillEffect.DODGES to 1f, SkillEffect.ANSWERS_DODGE to 1f))
        assertTrue(answers.did(SkillEffect.ANSWERS_DODGE) > 0f)
        assertEquals("nothing to dodge", 0f, fight(stage(), person("fighter", SkillEffect.DODGES to 1f, SkillEffect.ANSWERS_DODGE to 1f)).did(SkillEffect.ANSWERS_DODGE), 0f)
    }

    @Test
    fun `a lucky hit leaves an opening for the next friend, or for all of them`() {
        fun added(vararg skills: Pair<SkillEffect, Float>): Float {
            fun one(seed: Long, vararg skills: Pair<SkillEffect, Float>) = fight(stage(), person("warden"), person("fighter", *skills).copy(fate = 5f), person("captain"), seed = seed)
            // A fight with a single lucky blow in it, early enough for both of the others to follow.
            val seed = (1L..5000L).first { seed -> one(seed).let { it.fateHits == 1 && it.snapshots.first { now -> now.fateHits.isNotEmpty() }.tick < 30 } }
            val fight = one(seed, *skills)
            val plain = one(seed)
            val more = listOf("warden", "captain").map { fight.damageOf(it) - plain.damageOf(it) }
            assertEquals(more.sum(), fight.did(SkillEffect.OPENING), 1f)
            return more.count { it > 1f }.toFloat()
        }
        assertEquals("one of them", 1f, added(SkillEffect.OPENING to 0.5f), 0f)
        assertEquals("both", 2f, added(SkillEffect.OPENING to 0.5f, SkillEffect.OPENING_FOR_ALL to 1f), 0f)
    }

    @Test
    fun `their own inspiration is likelier, and nobody else's is`() {
        // Two are nearly down and nobody can get anyone up, so it's a Dark Hour at once.
        fun arrows(vararg skills: Pair<SkillEffect, Float>): Pair<Int, Int> {
            val came = (1L..3_000L).flatMap { seed ->
                EncounterEngine.resolve(stage(seconds = 2), listOf(person("fighter", *skills), person("warden")).map { it.copy(startHealth = 0.2f) }, seed, recordTicks = false).inspired
            }
            return came.count { it == Inspiration.BLACK_ARROW.id } to came.count { it != Inspiration.BLACK_ARROW.id }
        }
        val (usual, others) = arrows()
        val (likelier, stillOthers) = arrows(SkillEffect.INSPIRED to 1f)
        assertEquals(2f, likelier.toFloat() / usual, 0.25f)
        assertEquals(1f, stillOthers.toFloat() / others, 0.15f)
    }

    @Test
    fun `the enemy grows more slowly, and takes more damage, while they stand`() {
        val stage = stage(drain = 4f, growth = 40f)
        val usual = fight(stage, person("fighter"), person("warden"))
        val slowed = fight(stage, person("fighter", SkillEffect.GROWS_SLOWER to 0.5f), person("warden"))
        assertTrue(slowed.healthLeft.getValue("warden") > usual.healthLeft.getValue("warden"))
        val weak = fight(stage(), person("fighter", SkillEffect.ENEMY_TAKES_MORE to 0.1f), person("warden"))
        val plain = fight(stage(), person("fighter"), person("warden"))
        assertEquals(plain.damageOf("warden") * 1.1f, weak.damageOf("warden"), 1f)
        assertEquals(plain.damageByMember.values.sum() * 0.1f, weak.did(SkillEffect.ENEMY_TAKES_MORE), 2f)
        // Only the strongest one counts.
        val both = fight(stage(), person("fighter", SkillEffect.ENEMY_TAKES_MORE to 0.1f), person("warden", SkillEffect.ENEMY_TAKES_MORE to 0.05f))
        assertEquals(weak.damageOf("warden"), both.damageOf("warden"), 1f)
    }

    @Test
    fun `whoever has no skills has nothing in the report`() {
        assertNull(fight(stage(), person("fighter")).fromSkills["fighter"])
    }
}
