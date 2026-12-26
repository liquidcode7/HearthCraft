package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the Company tab says someone can do has to be what the fight really uses. */
class StrengthsTest {
    private val warden = MemberInput("warden", "warden", 5f, 2f, 5f, 2f, 2f)
    private val stage = Stage("s", "s", "attrition", FightType.DEFEAT, durationSec = 30, resolve = 500, drain = 1f, spike = 0f, spikeIntervalSec = 10, physMitPct = 0f)

    @Test
    fun `the health shown is the health they have in the fight`() {
        val fight = EncounterEngine.resolve(stage, listOf(warden), seed = 1)
        assertEquals(fight.memberMaxHp.getValue("warden"), EncounterEngine.strengthsOf(warden).health, 0f)
    }

    @Test
    fun `each stat does what the guide says`() {
        val before = EncounterEngine.strengthsOf(warden)
        assertTrue(EncounterEngine.strengthsOf(warden.copy(might = 7f)).let { it.damage > before.damage && it.softens > before.softens })
        assertTrue(EncounterEngine.strengthsOf(warden.copy(agility = 4f)).avoids > before.avoids)
        assertTrue(EncounterEngine.strengthsOf(warden.copy(vitality = 7f)).health > before.health)
    }
}
