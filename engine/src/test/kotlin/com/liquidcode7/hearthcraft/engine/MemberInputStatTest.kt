package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.data.model.Grade
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

private val POINTS = listOf(6, 8, 10, 13, 16)

class MemberInputStatTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val members: List<BandMember> =
        json.decodeFromString(javaClass.classLoader!!.getResourceAsStream("golden/band_members.json")!!.bufferedReader().readText())

    private fun plate(grade: Grade, vararg boosts: String) = Plate(boosts.toList(), POINTS, grade)
    private fun points(grade: Grade) = pointsGained(0f, plate(grade, "mig").boostFor("mig"))

    @Test
    fun `better cooking adds more points, and they're the ones on the dish`() =
        Grade.entries.forEach { assertEquals("$it", POINTS[it.ordinal].toFloat(), points(it), 0.001f) }

    @Test
    fun `a meal adds the same whoever eats it, at any level`() {
        for (member in members) for (level in listOf(1, 10, 30)) {
            val hungry = memberInput(member, emptyList(), level, plate = null)
            val fed = memberInput(member, emptyList(), level, plate(Grade.FINE, "mig"))
            assertEquals("${member.id} at $level", 10f, pointsGained(hungry.might, fed.might), 0.001f)
        }
    }

    @Test
    fun `food only touches the stats it's for`() = assertEquals(0f, plate(Grade.PRISTINE, "mig").boostFor("wil"), 0f)

    @Test
    fun `the second stat on a plate gets half`() {
        val plate = plate(Grade.FINE, "mig", "vit")
        assertEquals(plate.boostFor("mig") / 2, plate.boostFor("vit"), 0.001f)
    }
}
