package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.FightDetail
import org.junit.Assert.assertEquals
import org.junit.Test

class BloodLinesTest {
    @Test
    fun `the report says how much they healed, and what bad blood cost them`() = assertEquals(
        listOf("The enemy healed 900 from the wounds it gave.", "Bad blood cost the enemy 450."),
        bloodReport(FightDetail(bloodTaken = 900f, badBloodDamage = 450f))
    )

    @Test
    fun `it says nothing about any other fight`() = assertEquals(emptyList<String>(), bloodReport(FightDetail()))
}
