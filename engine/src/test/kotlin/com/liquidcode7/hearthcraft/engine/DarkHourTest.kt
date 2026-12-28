package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** When a fight is nearly lost, one of the company may do something extraordinary. */
class DarkHourTest {
    private fun stage(drain: Float = 16f, resolve: Int = 1_000_000, type: FightType = FightType.DEFEAT, seconds: Int = 900) = Stage(
        stageId = "s", label = "s", type = "attrition", objective = type, durationSec = seconds,
        resolve = resolve, drain = drain, spike = 30f, spikeIntervalSec = 8, physMitPct = 0f
    )

    private fun person(role: String, grade: Grade? = Grade.PRISTINE, vitality: Float = 5f) =
        MemberInput(role, role, might = 5f, agility = 3f, vitality = vitality, will = 5f, fate = 0f, grade = grade)

    private fun band(grade: Grade? = Grade.PRISTINE) = listOf("warden", "fighter", "keeper", "captain").map { person(it, grade) }

    /** The Keeper outlives the others here but has little light, so he's usually there to answer. */
    private val lastLight = band().map { if (it.role == "keeper") it.copy(vitality = 40f, unfedVitality = 1f) else it }

    private fun fights(stage: Stage = stage(), band: List<MemberInput> = band(), count: Int = 300) =
        (1L..count).map { EncounterEngine.resolve(stage, band, it) }

    /** The moment [what] begins in the first fight that has it, with the moment before. */
    private fun starts(what: Inspiration, fights: List<EncounterResult>): Pair<TickSnapshot, TickSnapshot> =
        fights.first { what.id in it.inspired }.snapshots.zipWithNext().first { (before, now) -> what.id !in before.inspired && what.id in now.inspired }

    private fun up(at: TickSnapshot) = at.memberHp.filterValues { it > 0f }.keys

    @Test
    fun `an easy fight never has a Dark Hour`() =
        assertTrue(fights(stage(drain = 0.1f).copy(spike = 1f), count = 20).all { it.darkHours == 0 && it.inspired.isEmpty() })

    @Test
    fun `nobody is inspired before a Dark Hour`() {
        for (fight in fights().filter { it.inspired.isNotEmpty() && it.inspired.first() != "lightning" }) {
            assertTrue(fight.snapshots.first { it.darkHour }.tick <= fight.snapshots.first { it.inspired.isNotEmpty() }.tick)
        }
    }

    @Test
    fun `better food makes an answer more likely, and it stays under 80 percent`() {
        assertEquals(0.03f, inspirationChance(listOf(null, null)), 0.001f)
        assertEquals(0.18f, inspirationChance(listOf(Grade.CRUDE, Grade.PRISTINE)), 0.001f)
        fun answered(grade: Grade?) = fights(band = band(grade), count = 600).count { (it.inspired - "lightning").isNotEmpty() } / 600f
        val none = answered(null); val pristine = answered(Grade.PRISTINE)
        assertTrue("$none then $pristine", pristine > none + 0.1f)
        assertTrue("$pristine", pristine < 0.8f)
    }

    @Test
    fun `each person answers at most once in a fight`() {
        for (fight in fights()) {
            assertEquals(fight.inspired.distinct(), fight.inspired)
        }
    }

    @Test
    fun `Red Dawn heals the standing and doubles damage, but gets nobody up`() {
        val (before, now) = starts(Inspiration.RED_DAWN, fights())
        assertTrue("someone is still down", up(now).size < 4 && up(before).containsAll(up(now)))
        assertTrue(up(now).all { now.memberHp.getValue(it) > before.memberHp.getValue(it) })
        assertTrue("two wounds each", now.wounds.all { (id, wounds) -> wounds <= (before.wounds[id] ?: 0) - 1 })
    }

    @Test
    fun `the Light of Laurelin gets everyone up, and his healing costs nothing`() {
        val (before, now) = starts(Inspiration.LAURELIN, fights(band = lastLight))
        assertTrue(before.memberHp.values.any { it < 60f })
        assertEquals(4, up(now).size)
        val fight = fights(band = lastLight).first { "laurelin" in it.inspired }.snapshots
        val during = fight.filter { "laurelin" in it.inspired }
        assertEquals(during.first().light, during.last().light, 0.0001f)
        assertTrue(during.last().cumHeal.getValue("keeper") > during.first().cumHeal.getValue("keeper"))
    }

    @Test
    fun `lightning comes once the enemy is nearly beaten, even with nobody in trouble, and never in a Hold`() {
        val easy = fights(stage(drain = 0f, resolve = 40_000).copy(spike = 0f))
        val struck = easy.filter { "lightning" in it.inspired }
        assertEquals("the same chance as a Dark Hour's", 0.24f, struck.size.toFloat() / easy.size, 0.08f)
        assertTrue(struck.all { it.darkHours == 0 })
        for (fight in struck) assertEquals(0.25f, fight.snapshots.first { "lightning" in it.inspired }.bossResolve / 40_000, 0.03f)
        assertTrue(fights(stage(type = FightType.HOLD), lastLight).none { "lightning" in it.inspired })
    }

    @Test
    fun `lightning strikes in criticals of different sizes, about four times in five`() {
        val strikes = fights(stage(drain = 0f, resolve = 40_000).copy(spike = 0f))
            .flatMap { fight -> fight.snapshots.filter { "lightning" in it.inspired } }
        val crits = strikes.filter { it.critical > 0f }
        assertTrue("${strikes.size}", strikes.size > 500)
        assertEquals(0.8f, crits.size.toFloat() / strikes.size, 0.05f)
        assertTrue(crits.maxOf { it.critical } > crits.minOf { it.critical } * 2)
    }

    @Test
    fun `while Borin holds he can't go down, then he gives back what he took`() {
        val holds = fights().filter { "baruk_khazad" in it.inspired }.map { f -> f.snapshots.filter { "baruk_khazad" in it.inspired } to f.snapshots }
        assertTrue(holds.isNotEmpty())
        assertTrue(holds.all { (during, _) -> during.all { it.memberHp.getValue("warden") > 0f } })
        val gains = holds.mapNotNull { (during, all) ->
            val after = all.getOrNull(during.last().tick) ?: return@mapNotNull null
            after.cumDamage.getValue("warden") - during.last().cumDamage.getValue("warden")
        }
        assertTrue("$gains", gains.any { it > 500f })
    }

    @Test
    fun `the Black Arrow takes a quarter of the enemy's full health, or time off a Hold`() {
        val (before, now) = starts(Inspiration.BLACK_ARROW, fights())
        assertEquals(250_000f, before.bossResolve - now.bossResolve, 1_000f)
        val holds = listOf(60, 90, 120).flatMap { s -> fights(stage(type = FightType.HOLD, seconds = s)).map { s to it } }.filter { "black_arrow" in it.second.inspired && it.second.outcome == Outcome.VICTORY }
        assertTrue(holds.isNotEmpty())
        assertTrue(holds.any { (seconds, fight) -> fight.endedAtSec <= seconds * 0.86f })
    }

    @Test
    fun `being inspired by beauty makes inspirations much likelier, but never certain`() {
        fun answered(newStrength: Boolean): Float {
            // Only the first Dark Hour. An answer keeps them going long enough to meet another, so counting whole fights skews it.
            val firstDarkHours = (1L..1_000L).mapNotNull { seed ->
                EncounterEngine.resolve(stage(), band(grade = null), seed, newStrength = newStrength).snapshots.firstOrNull { it.darkHour }
            }
            return firstDarkHours.count { (it.inspired - "lightning").isNotEmpty() }.toFloat() / firstDarkHours.size
        }
        assertEquals(0.03f, answered(newStrength = false), 0.03f)
        assertEquals(0.53f, answered(newStrength = true), 0.06f)
    }

    @Test
    fun `being inspired by beauty counts for lightning too`() {
        val easy = stage(drain = 0.1f, resolve = 3_000).copy(spike = 1f)
        fun lightning(newStrength: Boolean) =
            (1L..1_000L).count { "lightning" in EncounterEngine.resolve(easy, band(grade = null), it, recordTicks = false, newStrength = newStrength).inspired } / 1_000f
        assertEquals(0.03f, lightning(newStrength = false), 0.03f)
        assertEquals(0.53f, lightning(newStrength = true), 0.06f)
    }

    @Test
    fun `lightning can be made likelier, and fighting first adds half again`() {
        val easy = stage(drain = 0f, resolve = 40_000).copy(spike = 0f)
        fun lightning(rules: FightRules, isFightingFirst: Boolean = false): Float {
            val party = band(Grade.SUPERB).map { if (it.role == "keeper") it.copy(otherStance = isFightingFirst) else it }
            return (1L..2_000L).count { "lightning" in EncounterEngine.resolve(easy, party, it, recordTicks = false, rules = rules).inspired } / 2_000f
        }
        val likelier = FightRules(lightningLikelier = 2f)
        assertEquals(0.21f, lightning(FightRules()), 0.03f)
        assertEquals(0.42f, lightning(likelier), 0.03f)
        assertEquals(0.63f, lightning(likelier, isFightingFirst = true), 0.03f)
    }
}
