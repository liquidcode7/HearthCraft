package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.db.FightDetail
import com.liquidcode7.hearthcraft.data.db.saved
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.model.MapPoint
import com.liquidcode7.hearthcraft.engine.FIGHT_SPEED
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.EncounterDetail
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
        assertEquals("Still be standing when the time is up. They can't be beaten.", goalLine(stage(FightType.HOLD)))
        assertEquals("Hurt it enough before the time is up and it gives up. It hits very hard until then.", goalLine(stage(FightType.FEND_OFF)))
        assertEquals("Bring it down before it overwhelms you.", goalLine(stage(FightType.DEFEAT)))
        assertEquals(
            "Bring it down before it overwhelms you. It gets more dangerous the longer it lasts.",
            goalLine(stage(FightType.DEFEAT, growth = 10f))
        )
    }

    private fun fight(type: FightType) = EncounterDetail(
        encounterId = "e", name = "", difficulty = "", recLevel = 3, story = "", flavorLine = "", rewardMoneyMin = 5, rewardMoneyMax = 8, rewardMultiplier = 1,
        findLine = null, relicLine = null, stage = stage(type).copy(resolve = 96_000), enemyCategory = null, chargeLine = "", overrunLine = "", isUnlocked = true, at = MapPoint(0f, 0f)
    )

    @Test
    fun `the player is told the type, length and health of every fight`() {
        assertEquals(
            listOf("Type" to "Fend off", "Length" to "5m 0s at most", "Enemy health" to "96,000", "Level" to "3", "Reward" to "5 to 8 gold"),
            fightFacts(fight(FightType.FEND_OFF))
        )
        assertEquals(listOf("Hold", "5m 0s", "Can't be beaten"), fightFacts(fight(FightType.HOLD)).take(3).map { it.second })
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
    }

    @Test
    fun `the report only counts lost damage when there's something to kill`() {
        val detail = FightDetail(damageLostToCold = 5_000f, healingLostToCold = 700f, damageLostToSteel = 3_000f)
        val won = report("VICTORY", endedAtSec = 500).copy(detailJson = detail.saved())
        assertEquals(listOf("The cold cost them 700 healing."), costLines(won, FightType.HOLD))
        assertEquals(listOf("The cold cost them 5,000 damage and 700 healing.", "Steel does little to the dead. It cost them 3,000 damage."), costLines(won, FightType.DEFEAT))
        assertEquals(emptyList<String>(), costLines(won.copy(detailJson = ""), FightType.DEFEAT))
    }

    @Test
    fun `nobody rests at a campfire`() {
        val won = report(outcome = "VICTORY", endedAtSec = 100, durationSec = 1000).copy(woundsJson = "mira:2")
        assertEquals(listOf("mira" to "2 wounds"), afterTheFight(won, emptyList(), isAtCampfire = true))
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
        assertEquals("The Captain's presence added 4,210 damage to the others.", line)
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
    fun `a fight uses first names`() = assertEquals("Borin", firstName("Borin Ironmantle"))

    private fun person(id: String, name: String, role: String) = BandMemberWithState(id, name, "", "", "", role, isAlive = true)

    @Test
    fun `the report says who was wounded and who has to rest`() {
        val won = report(outcome = "VICTORY", endedAtSec = 100, durationSec = 1000).copy(woundsJson = "mira:2,cael:0,borin:1")
        assertEquals(listOf("mira" to "2 wounds, rests 10 minutes", "borin" to "1 wound, rests 10 minutes"), afterTheFight(won, emptyList()))
        val lost = won.copy(outcome = "DEFEAT", woundsJson = "mira:5,cael:0")
        assertEquals(listOf("mira" to "5 wounds, needs a long rest", "cael" to "Rests 30 minutes"), afterTheFight(lost, emptyList()))
    }

    @Test
    fun `shields and rescues are told on the line of whoever did them`() {
        val company = listOf(person("borin", "Borin", "warden"), person("cael", "Cael", "keeper"))
        val r = report(outcome = "VICTORY", endedAtSec = 100, durationSec = 1000, rescuesUsed = 1, wardGuardsUsed = 2).copy(woundsJson = "borin:1,cael:0")
        assertEquals(listOf("borin" to "Shielded Cael 2 times, 1 wound, rests 10 minutes", "cael" to "1 rescue"), afterTheFight(r, company))
        assertEquals(emptyList<Pair<String, String>>(), afterTheFight(r.copy(rescuesUsed = 0, wardGuardsUsed = 0, woundsJson = "borin:0,cael:0"), company))
    }
}
