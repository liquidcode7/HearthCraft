package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val STEW = "barley_stew"
private const val WOLVES = "greycloaks_wolves"
private const val WOLF_MASTER = "greycloaks_wolf_master"
private const val HIS_YEAST = "old_hobbit"

/** The old hobbit by the Chetwood, his barn, and the yeast he gives them for it. */
class OldHobbitTest {
    private inline fun <reified T> read(name: String): T = Json { ignoreUnknownKeys = true }.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    )

    private val ale: Ale = read("ale")
    private val errands: List<Errand> = read("errands")
    private val land: Land = read("land")
    private val trust = read<List<Inn>>("inns").first().visitsToTrust
    private val farm = errands.first { it.id == "old_hobbit" }
    private val barn = errands.first { it.id == "barn_raising" }

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao().apply { state = PlayerState() }
    private val player = PlayerRepository(dao)
    private val asking = ErrandRepository(store.inventory, player, store.transactions)
    private val state get() = dao.state!!

    private suspend fun win(fightId: String) = asking.won(fightId, errands, land, trust)
    private suspend fun finish(errand: Errand) = asking.finish(errand, errands, land, trust)
    private suspend fun feed(count: Int, grade: Grade = Grade.FINE): Int {
        store.inventory.let { pantry -> repeat(count) { pantry.addPreparedFood(STEW, grade.ordinal) } }
        return (1..count).count { asking.giveMeal(barn, Serving(STEW, grade.ordinal)) }
    }

    @Test
    fun `he comes in after the wolves, and needs the Wolf-Master beaten before he builds`() = runBlocking {
        assertFalse(farm.id in state.home.askedNow(errands, trust).asked)
        win(WOLVES)
        assertTrue(farm.id in state.home.asked)
        assertFalse(finish(farm))
        win(WOLF_MASTER)
        assertFalse(barn.id in state.home.asked)
        assertTrue(finish(farm))
        assertTrue(barn.id in state.home.asked)
        assertEquals("no yeast yet", "", state.yeastIds)
    }

    @Test
    fun `feeding the barn-raising gives them his yeast, once`() = runBlocking {
        dao.state = PlayerState(yeastIds = "orchard", household = Household(asked = listOf(barn.id)).saved())
        assertEquals("Common won't do", 0, feed(1, Grade.COMMON))
        assertEquals(barn.meals - 1, feed(barn.meals - 1))
        assertFalse(finish(barn))
        assertEquals("no more than it needs", 1, feed(2))
        assertTrue(finish(barn))
        assertFalse(finish(barn))
        assertEquals("orchard,$HIS_YEAST", state.yeastIds)
        assertEquals(Grade.PRISTINE, ale.yeastsOf(state).last().best)
    }

    @Test
    fun `it waits for them if they get it before they brew, and it doesn't stop them finding orchard yeast`() {
        val early = PlayerState(yeastIds = HIS_YEAST, aleProgress = AleStep.ENTERED.ordinal)
        assertEquals(listOf("bakers", HIS_YEAST), ale.yeastsOf(early).map { it.id })
        assertEquals("orchard", ale.nextYeast(early)?.id)
    }

    @Test
    fun `an old save keeps its honey yeast, and isn't sent looking for more`() {
        val old = PlayerState(yeastIds = "orchard,honey", aleProgress = AleStep.ENTERED.ordinal)
        assertEquals(listOf("bakers", "orchard", "honey"), ale.yeastsOf(old).map { it.id })
        assertNull(ale.nextYeast(old))
    }

    @Test
    fun `a famous ale settled on honey can be made with his yeast, and the other way around`() {
        val honey = Mix("apple", "pale", "cool", "honey")
        val his = honey.copy(yeastId = HIS_YEAST)
        for (answer in listOf(honey, his)) for (made in listOf(honey, his)) {
            val home = Household(famousAle = answer).writtenDown(ale, made, now = 0)
            assertEquals(CHOICES_IN_A_MIX, ale.choicesRight(made, home))
            assertTrue(ale.isFamous(made, home))
            assertEquals(ale.famous.name, ale.nameOf(made, home, now = 2 * HOUR_MS))
        }
        val halfway = Household(famousAle = honey, aleBook = (1..7).map { Brewed(his.copy(yeastId = "bakers"), BREE_LAND, 0) })
        assertEquals("every choice still has its hint", CHOICES_IN_A_MIX, ale.hintsHeard(halfway, now = HOUR_MS).size)
        assertFalse(ale.isFamous(his.copy(yeastId = "orchard"), halfway))
    }

    @Test
    fun `a new game's famous ale never needs honey yeast, since nobody can find it now`() {
        val answers = (1L..400L).map { ale.famousMix(Household(growth = Growth(it))).yeastId }.toSet()
        assertEquals(setOf("orchard", HIS_YEAST), answers)
    }
}
