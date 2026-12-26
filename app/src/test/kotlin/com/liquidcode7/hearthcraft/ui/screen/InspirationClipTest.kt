package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.engine.Inspiration
import com.liquidcode7.hearthcraft.engine.TickSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InspirationClipTest {

    /** A fight of [length] ticks, with each inspiration under way on the ticks given. */
    private fun fight(length: Int, vararg underWay: Pair<Inspiration, IntRange>) = (0 until length).map { tick ->
        TickSnapshot(tick, 100f, emptyMap(), inspired = underWay.filter { tick in it.second }.map { it.first.id }.toSet())
    }

    // The arrow comes on tick 5 and is on screen until tick 9.
    private val arrow = fight(13, Inspiration.BLACK_ARROW to 5..9)

    @Test
    fun `an inspiration plays from the tick it came on, for as long as it lasts`() {
        assertEquals(listOf(null, 5, 5, 5, null), listOf(4, 5, 7, 9, 10).map { sceneAt(arrow, it, hasBow = true)?.startsAt })
    }

    @Test
    fun `the enemy isn't hurt on screen until the arrow has crossed it`() {
        assertEquals(listOf(4, 4, 4, 4, 8, 9), (4..9).map { tickBeforeBlowLands(it, sceneAt(arrow, it, hasBow = true)) })
    }

    @Test
    fun `a blow on the very first tick doesn't look back past the start`() =
        assertEquals(0, tickBeforeBlowLands(0, Scene(Inspiration.BLACK_ARROW, Clip.ARROW, 0)))

    @Test
    fun `the melee fighter swings when the archer would shoot`() {
        assertEquals(Clip.ARROW, sceneAt(arrow, 6, hasBow = true)?.clip)
        assertEquals(Clip.FIVE_IRON, sceneAt(arrow, 6, hasBow = false)?.clip)
    }

    @Test
    fun `only the one great blow holds the numbers back`() {
        val dawn = fight(10, Inspiration.RED_DAWN to 2..9)
        assertEquals(3, tickBeforeBlowLands(3, sceneAt(dawn, 3, hasBow = true)))
    }

    @Test
    fun `the newest inspiration plays, then the older one comes back`() {
        val both = fight(40, Inspiration.RED_DAWN to 5..39, Inspiration.BLACK_ARROW to 20..25)
        assertEquals(listOf(Clip.DAWN, Clip.ARROW, Clip.DAWN), listOf(19, 20, 26).map { sceneAt(both, it, hasBow = true)?.clip })
        assertEquals("the sun doesn't rise twice", 5, sceneAt(both, 26, hasBow = true)?.startsAt)
    }

    @Test
    fun `the warden takes blows until his time is up, then strikes back`() {
        val held = fight(60, Inspiration.BARUK_KHAZAD to 10..39)
        assertEquals(Clip.SHIELD, sceneAt(held, 38, hasBow = true)?.clip)
        val strike = sceneAt(held, 40, hasBow = true)    // the tick the enemy pays for it
        assertEquals(Clip.STRIKE_BACK, strike?.clip)
        assertEquals("his axe is already falling", 39, strike?.startsAt)
        assertNull(sceneAt(held, 39 + LAST_LOOK_TICKS, hasBow = true))
    }

    @Test
    fun `his strike back shows even over something newer`() {
        val both = fight(60, Inspiration.BARUK_KHAZAD to 10..39, Inspiration.RED_DAWN to 30..59)
        assertEquals(listOf(Clip.DAWN, Clip.STRIKE_BACK), listOf(38, 40).map { sceneAt(both, it, hasBow = true)?.clip })
    }

    @Test
    fun `a clip plays once and holds its last picture`() =
        assertEquals(listOf(0, 1, 59, 59), listOf(0L, 50L, 2_950L, 60_000L).map { Clip.DAWN.frameAt(it) })

    @Test
    fun `lightning keeps striking`() {
        assertEquals(59, Clip.LIGHTNING.frameAt(2_950))
        assertEquals(26, Clip.LIGHTNING.frameAt(3_000))
    }

    @Test
    fun `the fight waits for a killing arrow to be seen`() {
        val killed = fight(6, Inspiration.BLACK_ARROW to 5..5)
        val watched = withLastLook(killed)
        assertEquals(5 + LAST_LOOK_TICKS, watched.size)
        assertEquals("nothing more happens in it", setOf(killed.last()), watched.drop(5).toSet())
        assertEquals(5, sceneAt(watched, watched.lastIndex, hasBow = true)?.startsAt)
        assertEquals("the enemy's last health shows once it lands", watched.lastIndex, tickBeforeBlowLands(watched.lastIndex, sceneAt(watched, watched.lastIndex, hasBow = true)))
    }

    @Test
    fun `the fight waits for a killing strike back too`() {
        val killed = fight(41, Inspiration.BARUK_KHAZAD to 10..39)
        val watched = withLastLook(killed)
        assertEquals(39 + LAST_LOOK_TICKS, watched.size)
        assertEquals(Clip.STRIKE_BACK, sceneAt(watched, watched.lastIndex, hasBow = true)?.clip)
    }

    @Test
    fun `any other ending doesn't wait`() {
        val quiet = fight(30)
        val dawn = fight(30, Inspiration.RED_DAWN to 28..29)
        val longAgo = fight(30, Inspiration.BLACK_ARROW to 3..14)
        listOf(quiet, dawn, longAgo, emptyList()).forEach { assertEquals(it, withLastLook(it)) }
    }
}
