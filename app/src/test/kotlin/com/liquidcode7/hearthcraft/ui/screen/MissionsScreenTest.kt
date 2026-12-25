package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.engine.FIGHT_SPEED
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import org.junit.Assert.assertEquals
import org.junit.Test

class MissionsScreenTest {

    private fun report(
        outcome: String,
        endedAtSec: Int,
        durationSec: Int = 1000,
        rescuesUsed: Int = 0,
        wardGuardsUsed: Int = 0,
        resolveRemainingFraction: Float = 0f
    ) = CombatReport(
        bandId = "b",
        encounterId = "e",
        encounterName = "Goblin Assault on the Outer Gate",
        outcome = outcome,
        endedAtSec = endedAtSec,
        durationSec = durationSec,
        woundsJson = "",
        rescuesUsed = rescuesUsed,
        wardGuardsUsed = wardGuardsUsed,
        resolveRemainingFraction = resolveRemainingFraction,
        createdAtMs = 0L
    )

    private fun stage(type: FightType, growth: Float = 0f) = Stage(
        stageId = "main", label = "", type = "attrition", objective = type, durationSec = 300 * FIGHT_SPEED,
        drain = 0f, spike = 0f, spikeIntervalSec = 1, physMitPct = 0f, growthPctPerMin = growth
    )

    @Test
    fun `the player is told how each type is won`() {
        assertEquals("Hold: be standing when 5m 0s is up. It can't be beaten.", goalLine(stage(FightType.HOLD)))
        assertEquals("Fend off: hurt it enough within 5m 0s and it gives up. It hits very hard until then.", goalLine(stage(FightType.FEND_OFF)))
        assertEquals("Defeat: bring it down before it overwhelms you.", goalLine(stage(FightType.DEFEAT)))
        assertEquals(
            "Defeat: bring it down before it overwhelms you. It gets more dangerous the longer it lasts.",
            goalLine(stage(FightType.DEFEAT, growth = 10f))
        )
    }

    private fun member(name: String, role: String, wounds: String = "healthy") =
        BandMemberWithState(name.lowercase(), name, "", "", "", role, isAlive = true, woundStatus = wounds)

    @Test
    fun `the player is warned about who has to stay home`() {
        val aldric = member("Aldric", "Captain")
        val mira = member("Mira", "Fighter")
        val cael = member("Cael", "Keeper")
        val hurt = "wounded"
        assertEquals(null, shortHandedWarning(listOf(aldric, mira, cael)))
        assertEquals(
            "Mira is wounded and will stay home. The others can go, but it will be much harder.",
            shortHandedWarning(listOf(aldric, mira.copy(woundStatus = hurt), cael))
        )
        assertEquals(
            "Aldric and Cael are wounded and will stay home. The others can go, but it will be much harder. " +
                "Without the Captain they will lose heart, and few come through that.",
            shortHandedWarning(listOf(aldric.copy(woundStatus = hurt), mira, cael.copy(woundStatus = "grievously_wounded")))
        )
        assertEquals("Mira is wounded. Nobody is fit to go until someone recovers.", shortHandedWarning(listOf(mira.copy(woundStatus = hurt))))
    }

    @Test
    fun `the report names whoever the cold got into`() {
        val cold = report("DEFEAT", endedAtSec = 500).copy(coldIds = "borin,mira,cael")
        val named = { id: String -> id.replaceFirstChar { it.uppercase() } }
        assertEquals("The cold got into Borin, Mira and Cael. It slowed everything they did by 25%.", coldReport(cold, 25, named))
        assertEquals("The cold got into Borin. It slowed everything they did by 25%.", coldReport(cold.copy(coldIds = "borin"), 25, named))
        assertEquals(null, coldReport(cold.copy(coldIds = ""), 25, named))
        assertEquals(null, coldLine(stage(FightType.DEFEAT)))
    }

    @Test
    fun `a win reads differently for each type`() {
        val win = report(outcome = "VICTORY", endedAtSec = 1000, durationSec = 1000)
        val stories = FightType.entries.map { buildCombatNarrative(win, totalWounds = 0, type = it) }
        assertEquals(stories.size, stories.toSet().size)
        assertEquals("They held. When it was over, the band was still standing.", buildCombatNarrative(win, 0, FightType.HOLD))
    }

    @Test
    fun `clean fast victory`() {
        val r = report(outcome = "VICTORY", endedAtSec = 100, durationSec = 1000)
        assertEquals(
            "The fight was swift — victory, and hardly tested.",
            buildCombatNarrative(r, totalWounds = 0)
        )
    }

    @Test
    fun `clean hard-fought victory`() {
        val r = report(outcome = "VICTORY", endedAtSec = 600, durationSec = 1000)
        assertEquals(
            "A hard-fought victory. The band held until the enemy could hold no longer.",
            buildCombatNarrative(r, totalWounds = 0)
        )
    }

    @Test
    fun `close call victory via rescues overrides fast timing`() {
        val r = report(outcome = "VICTORY", endedAtSec = 100, durationSec = 1000, rescuesUsed = 1)
        assertEquals(
            "A close call — the band nearly broke before the enemy did. Victory, but a near thing.",
            buildCombatNarrative(r, totalWounds = 0)
        )
    }

    @Test
    fun `close call victory via ward guards`() {
        val r = report(outcome = "VICTORY", endedAtSec = 600, durationSec = 1000, wardGuardsUsed = 1)
        assertEquals(
            "A close call — the band nearly broke before the enemy did. Victory, but a near thing.",
            buildCombatNarrative(r, totalWounds = 0)
        )
    }

    @Test
    fun `close call victory via heavy wounds`() {
        val r = report(outcome = "VICTORY", endedAtSec = 100, durationSec = 1000)
        assertEquals(
            "A close call — the band nearly broke before the enemy did. Victory, but a near thing.",
            buildCombatNarrative(r, totalWounds = 3)
        )
    }

    @Test
    fun `quick collapse defeat`() {
        val r = report(outcome = "DEFEAT", endedAtSec = 100, durationSec = 1000)
        assertEquals(
            "The band fell quickly, overwhelmed before they found their footing.",
            buildCombatNarrative(r, totalWounds = 5)
        )
    }

    @Test
    fun `worn-down defeat with rescue note`() {
        val r = report(outcome = "DEFEAT", endedAtSec = 600, durationSec = 1000, rescuesUsed = 2)
        assertEquals(
            "Wound by wound, the band was worn down until none remained standing. The band fell. The Keeper fought to the last, pulling 2 from the edge — but it was not enough.",
            buildCombatNarrative(r, totalWounds = 5)
        )
    }

    @Test
    fun `the report says how much the Captain's presence added`() {
        val line = presenceLine(report("VICTORY", 600).copy(presenceDamage = 4210.7f))
        assertEquals("The Captain's presence added 4210 damage to the others.", line)
    }

    @Test
    fun `the report says when his presence stopped`() {
        val line = presenceLine(report("DEFEAT", 600).copy(presenceDamage = 900f, captainDownSec = 130 * FIGHT_SPEED))
        assertEquals("The Captain's presence added 900 damage to the others. He was down for 2m 10s, and they lost heart.", line)
    }

    @Test
    fun `nothing is said when he wasn't there`() {
        assertEquals(null, presenceLine(report("VICTORY", 600)))
    }

    @Test
    fun `everyone who healed gets their own number`() {
        val names = mapOf("cael" to "Cael", "aldric" to "Aldric")
        assertEquals("Healing: Cael 599 and Aldric 206.", healingLine(mapOf("aldric" to 206.4f, "cael" to 599f, "mira" to 0f), names::getValue))
        assertEquals(null, healingLine(mapOf("cael" to 0f), names::getValue))
    }

    @Test
    fun `a fight uses first names`() = assertEquals("Borin", firstName("Borin Ironmantle"))
}
