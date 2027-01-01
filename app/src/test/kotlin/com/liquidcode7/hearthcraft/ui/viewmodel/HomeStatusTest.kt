package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Yeast
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Ale
import com.liquidcode7.hearthcraft.data.model.AleAge
import com.liquidcode7.hearthcraft.data.model.BrewWay
import com.liquidcode7.hearthcraft.data.model.FamousAle
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.db.BandMemberState
import com.liquidcode7.hearthcraft.data.db.GardenBed
import com.liquidcode7.hearthcraft.ui.screen.Place
import com.liquidcode7.hearthcraft.ui.screen.Section
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeStatusTest {

    private val trout = PreparedFoodDetail("trout", "Buttered Trout", quantity = 2)
    private val boar = PreparedFoodDetail("boar", "Boar with Apples", quantity = 3)

    @Test
    fun `the Pony gets a dot only when you have what the guest wants`() {
        assertEquals(Notice("Nobody waiting"), ponyNotice(null, listOf(trout)))
        assertEquals(Notice("Guest waiting"), ponyNotice("trout", listOf(boar)))
        assertEquals(Notice("Guest waiting", needsYou = true), ponyNotice("trout", listOf(boar, trout)))
    }

    @Test
    fun `the garden counts what is ready before what is growing`() {
        val bare = GardenBed(0)
        val growing = GardenBed(1, "sage", readyAt = 90_000)
        val ready = GardenBed(2, "sage", readyAt = 5_000)
        assertEquals(Notice("Nothing planted"), gardenNotice(listOf(bare), now = 5_000))
        assertEquals(Notice("Ready in 2 min"), gardenNotice(listOf(bare, growing), now = 5_000))
        assertEquals(Notice("Ready in 1 min"), gardenNotice(listOf(growing), now = 89_000))
        assertEquals(Notice("1 bed ready", needsYou = true), gardenNotice(listOf(growing, ready), now = 5_000))
        assertEquals(Notice("2 beds ready", needsYou = true), gardenNotice(listOf(growing, ready), now = 90_000))
    }

    @Test
    fun `healing gets a dot only when a remedy would treat a wound that has not been treated`() {
        val rested = BandMemberState("mira")
        val hurt = BandMemberState("mira", woundStatus = "wounded")
        val grievous = BandMemberState("borin", woundStatus = "grievously_wounded", woundTypes = "physical")
        assertEquals(Notice("All well"), healingNotice(listOf(rested), setOf("physical")))
        assertEquals(Notice("1 recovering"), healingNotice(listOf(hurt), setOf("physical")))
        assertEquals(Notice("1 recovering"), healingNotice(listOf(grievous), emptySet()))
        assertEquals(Notice("1 recovering"), healingNotice(listOf(grievous), setOf("poison")))
        assertEquals(Notice("1 recovering"), healingNotice(listOf(grievous), setOf("physical"), mapOf("borin" to setOf("physical"))))
        val twice = grievous.copy(woundTypes = "physical,poison")
        assertEquals(
            Notice("1 recovering", needsYou = true),
            healingNotice(listOf(twice), setOf("physical", "poison"), mapOf("borin" to setOf("physical")))
        )
        assertEquals(Notice("2 recovering", needsYou = true), healingNotice(listOf(hurt, grievous), setOf("physical")))
    }

    @Test
    fun `the dead are not recovering`() {
        assertEquals(Notice("All well"), healingNotice(listOf(BandMemberState("mira", isAlive = false, woundStatus = "wounded")), emptySet()))
    }

    private fun running(place: Place, endsAt: Long) = Running(place.name, "", startedAtMs = 0, durationMs = endsAt, place = place)

    @Test
    fun `a fight takes the ring, and after that whatever finishes first`() {
        val pot = running(Place.COOK, endsAt = 500)
        val remedy = running(Place.HEALING, endsAt = 300)
        val fight = running(Place.MISSIONS, endsAt = 900)
        assertEquals(listOf(remedy, pot), inOrder(listOf(pot, remedy)))
        assertEquals(listOf(fight, remedy, pot), inOrder(listOf(pot, remedy, fight)))
    }

    @Test
    fun `a dot on the bar means something behind that button is waiting`() {
        val quiet = HomeStatus()
        assertTrue(Section.entries.none(quiet::isWaiting))

        val waiting = Notice("", needsYou = true)
        assertTrue(quiet.copy(pony = waiting).isWaiting(Section.HOME))
        assertTrue(quiet.copy(doneDishes = listOf("Buttered Trout")).isWaiting(Section.KITCHEN))
        assertTrue(quiet.copy(garden = waiting).isWaiting(Section.MAP))
        assertTrue(quiet.copy(isHaulWaiting = true).isWaiting(Section.MAP))
        assertTrue(quiet.copy(healing = waiting).isWaiting(Section.COMPANY))
        assertTrue(quiet.copy(isReportWaiting = true).isWaiting(Section.MISSIONS))
        assertFalse(quiet.copy(pony = waiting).isWaiting(Section.KITCHEN))
        assertTrue(quiet.copy(ready = listOf(Need("Orchard: ready", Place.GARDEN))).isWaiting(Section.MAP))
    }

    private fun batch(name: String, hearth: Int) = Running("Hearth ${hearth + 1}", name, 0, 100, Place.COOK, hearth)

    @Test fun `each hearth keeps its own place, whichever finishes first`() {
        val shown = bothHearths(listOf(batch("Trout", 1), batch("Mutton", 0)), doneDishes = emptyList())
        assertEquals(listOf("Mutton", "Trout"), shown.map { it.cooking?.name })
    }

    @Test fun `a finished dish shows on the free hearth`() {
        val shown = bothHearths(listOf(batch("Mutton", 0)), doneDishes = listOf("Trout"))
        assertEquals(listOf(null, "Trout"), shown.map { it.doneDish })
    }

    @Test fun `a hearth with nothing on it is cold`() {
        assertEquals(listOf(HearthOnHome(), HearthOnHome()), bothHearths(emptyList(), emptyList()))
    }

    private val ale = Ale(
        "barley", quantity = 6, barrelPrices = listOf(1), prize = 1, roundsInACask = 1, orderDays = 3, orderPercent = 50, roundXpPercent = 10,
        jugHours = 1, weak = AleAge(Grade.COMMON, 1, 1, 1, tapPercent = 100),
        ages = listOf(AleAge(Grade.FINE, 1, 5, 25, tapPercent = 100), AleAge(Grade.PRISTINE, 3, 9, 90, tapPercent = 100)),
        flavors = emptyList(), malts = emptyList(), brews = listOf(BrewWay("cool", "Cool", "")), famous = FamousAle("", "bree_land", who = "", story = "", reward = "", orderTimes = 1, hints = emptyList()),
        yeasts = listOf(Yeast("bakers", "Baker's yeast", Grade.FINE, isFromStart = true), Yeast("honey", "Honey yeast", Grade.PRISTINE, findChance = 1))
    )

    @Test fun `the Pony gets a dot for the competition, but a guest comes first`() {
        val open = PlayerState(hasSecondFire = true)
        assertEquals(Notice("Ale competition", needsYou = true), withAle(Notice(), open, ale, now = 0))
        val guest = Notice("Guest waiting", needsYou = true)
        assertEquals(guest, withAle(guest, open, ale, now = 0))
    }

    @Test fun `ale is ready once it's as good as its yeast can make it`() {
        fun aging(yeastId: String) = PlayerState(aleProgress = AleStep.ENTERED.ordinal, casks = "$yeastId:1")
        val ready = Notice("The ale is ready", needsYou = true)
        assertEquals(ready, withAle(Notice(), aging("bakers"), ale, now = 1 + 2 * HOUR_MS))
        assertEquals(Notice(), withAle(Notice(), aging("honey"), ale, now = 1 + 2 * HOUR_MS))
    }
}
