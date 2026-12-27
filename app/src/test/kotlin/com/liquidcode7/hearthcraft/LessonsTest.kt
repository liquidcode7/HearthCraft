package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.db.practiceFromBatches
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.model.lessonWorth
import com.liquidcode7.hearthcraft.data.model.lessonsWaiting
import com.liquidcode7.hearthcraft.data.model.practiceFrom
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DAY = 20_000L

class LessonsTest {
    private val rules: Cooking = Json.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/cooking.json")!!.bufferedReader().readText()
    )
    private val dishes = listOf("trout", "roast")
    private val dao = FakePlayerStateDao().apply { state = PlayerState() }
    private val player = PlayerRepository(dao)

    private suspend fun use(dish: String, day: Long) = player.useLesson(rules, dish, dishes, day)
    private fun waiting(dish: String, day: Long) = lessonsWaiting(rules, dao.state, dish, day)

    @Test
    fun `a dish runs out for the day, and the others don't`() = runBlocking {
        repeat(rules.lessonsPerDay) { assertTrue(use("trout", DAY)) }
        assertFalse(use("trout", DAY))
        assertEquals(0, waiting("trout", DAY))
        assertEquals(rules.lessonsPerDay, waiting("roast", DAY))
    }

    @Test
    fun `a new day brings more, and they save up only so far`() = runBlocking {
        repeat(rules.lessonsPerDay) { use("trout", DAY) }
        assertEquals(rules.lessonsPerDay, waiting("trout", DAY + 1))
        assertEquals(rules.lessonsPerDay * rules.lessonDaysSaved, waiting("trout", DAY + 100))
    }

    @Test
    fun `cooking one dish doesn't lose what another has saved up`() = runBlocking {
        use("trout", DAY)
        use("trout", DAY + 1)
        assertEquals(rules.lessonsPerDay * 2, waiting("roast", DAY + 1))
    }

    @Test
    fun `turning the clock back gives nothing`() = runBlocking {
        repeat(rules.lessonsPerDay) { use("trout", DAY) }
        assertEquals(0, waiting("trout", DAY - 5))
        assertFalse(use("trout", DAY - 5))
        use("roast", DAY - 5)
        assertEquals(0, waiting("trout", DAY))
    }

    @Test
    fun `better food teaches more, and even Common is worth cooking`() {
        val worth = listOf(Grade.COMMON, Grade.FINE, Grade.SUPERB, Grade.PRISTINE).map { lessonWorth(rules, it) }
        assertEquals(worth.sorted().distinct(), worth)
        assertTrue(worth.first() > 0)
    }

    @Test
    fun `an old save keeps exactly the practice it had`() {
        val now = countsFrom(practiceFromBatches("trout:10,roast:40"))
        assertEquals(15, practiceFrom(rules, now.getValue("trout")))
        assertEquals(rules.mostPractice, practiceFrom(rules, now.getValue("roast")))
        assertEquals("", practiceFromBatches(""))
    }
}
