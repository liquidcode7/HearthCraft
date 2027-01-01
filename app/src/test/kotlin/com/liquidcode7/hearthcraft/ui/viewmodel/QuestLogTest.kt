package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.*
import com.liquidcode7.hearthcraft.ui.screen.Place
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val GOBLINS = "greycloaks_goblins"

/** The quest log, on the game's own data. */
class QuestLogTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val lands = landsFrom(listOf(read("land"), read("lone_lands"), read("trollshaws"), read("rivendell")))
    private val errands: List<Errand> = json.decodeFromString(read("errands"))
    private val inns: List<Inn> = json.decodeFromString(read("inns"))
    private val recipes: List<Recipe> = json.decodeFromString(read("recipes"))
    private val greatHouse: GreatHouse = json.decodeFromString(read("rivendell_house"))
    private val sources = QuestSources(errands, json.decodeFromString(read("house")), lands, inns, greatHouse, recipes, json.decodeFromString(read("ale")), nameOf = { it })
    private val lone = lands.first { it.id == LONE_LANDS }
    private val bree = recipes.filter { it.landId == BREE_LAND && it.recipeClass == FOOD_CLASS }

    private fun log(home: Household, pantry: Map<String, Int> = emptyMap(), spare: List<PreparedFoodDetail> = emptyList(), beds: List<LeafBed> = emptyList(), ale: AleStep = AleStep.NO_COMPETITION, now: Long = 0) =
        questLog(sources, PlayerState(chosenBandId = "greycloaks", household = home.saved(), aleProgress = ale.ordinal), Carried(pantry, spare), beds, now)
    private fun List<LogQuest>.get(id: String) = first { it.id == id }
    private fun meal(dish: Recipe, grade: Grade, count: Int = 1) = PreparedFoodDetail(dish.id, dish.name, count, grade.ordinal, landId = dish.landId)

    @Test
    fun `a new game has no quests, and nothing nobody has asked for is ever listed`() {
        assertEquals(emptyList<LogQuest>(), log(Household()))
        assertEquals(listOf("pedlar"), log(Household(asked = listOf("pedlar"))).map { it.id })
    }

    @Test
    fun `an open errand says who, where, what's left and what it's for`() {
        val barn = log(Household(asked = listOf("barn_raising"), given = mapOf("barn_raising" to List(4) { bree[0].id }))).get("barn_raising")
        assertEquals("The barn-raising", barn.title)
        assertEquals("An old hobbit from the edge of the Chetwood, the Prancing Pony", barn.giver)
        assertEquals("4 of 6", barn.progress)
        assertFalse(barn.isDone)
        val pedlar = log(Household(asked = listOf("pedlar"))).get("pedlar")
        assertTrue("it says what it lets them build", pedlar.opens.any { it.startsWith("Stable: ") })
    }

    @Test
    fun `it's ready only when what they carry would finish it`() {
        val asked = Household(asked = listOf("pedlar", "barn_raising", "staddle"))
        assertFalse(log(asked, pantry = mapOf("sage" to 3)).get("pedlar").isReady)
        assertTrue(log(asked, pantry = mapOf("sage" to 4)).get("pedlar").isReady)
        assertFalse("not good enough", log(asked, spare = listOf(meal(bree[0], Grade.CRUDE, 6))).get("barn_raising").isReady)
        assertTrue(log(asked, spare = listOf(meal(bree[0], Grade.FINE, 6))).get("barn_raising").isReady)
        assertFalse("they have to differ", log(asked, spare = listOf(meal(bree[0], Grade.FINE, 6))).get("staddle").isReady)
        assertTrue(log(asked, spare = bree.take(3).map { meal(it, Grade.FINE) }).get("staddle").isReady)
    }

    @Test
    fun `a finished errand keeps its story, its ending and what they got`() {
        val done = log(Household(helped = setOf("supper_thief"), built = setOf(PROPER_KITCHEN))).get("supper_thief")
        assertTrue(done.isDone && !done.isReady)
        assertEquals(2, done.story.size)
        assertTrue(done.ending.first().contains("horse trough"))
        assertTrue("even once it's built", done.reward.isNotEmpty())
    }

    @Test
    fun `quests in the Lone-lands wait for the inn to open, and can still be seen from Bree`() {
        assertTrue(log(Household(landId = LONE_LANDS)).isEmpty())
        val quests = log(Household(landId = BREE_LAND, wins = mapOf(GOBLINS to 1)))
        assertEquals(setOf("The old cook's supper", "What was it smoked over?", "The common room table"), quests.map { it.title }.toSet())
        assertTrue(quests.all { it.landId == LONE_LANDS && it.where == "The Forsaken Inn" })
    }

    @Test
    fun `a job counts up, then says it can be built, then is finished`() {
        val open = Household(landId = LONE_LANDS, wins = mapOf(GOBLINS to 1), learned = setOf("inn_field"))
        assertEquals("1 of 3", log(open.copy(superbMeals = mapOf(LONE_LANDS to 1))).get(INN_KITCHEN).progress)
        val ready = log(open.copy(superbMeals = mapOf(LONE_LANDS to 3))).get(INN_KITCHEN)
        assertTrue(ready.isReady && ready.place == Place.COOK)
        val built = log(open.copy(built = setOf(INN_KITCHEN))).get(INN_KITCHEN)
        assertTrue(built.isDone && built.ending.isNotEmpty())
    }

    @Test
    fun `a puzzle shows what's been tried and never the answer`() {
        val inn = inns.first { it.landId == LONE_LANDS }
        val puzzle = inn.puzzle!!
        val wrong = puzzle.tries.keys.first { it != puzzle.answer }
        val home = Household(wins = mapOf(GOBLINS to 1), inns = mapOf(inn.id to InnState(tried = listOf("gone_from_the_game", wrong))))
        val quest = log(home).get(puzzle.id)
        assertEquals("1 try", quest.progress)
        assertEquals(listOf(wrong to puzzle.tries.getValue(wrong)), quest.tried)
        val shown = quest.story + quest.reward + quest.opens + quest.tried.orEmpty().flatMap { it.toList() }
        assertTrue("nothing on its page names the answer", shown.none { puzzle.answer in it.lowercase() })
        assertFalse("the ending gives it away, so it's only for finished ones", quest.isDone)
    }

    @Test
    fun `the famous ale is a quest from the day they enter, and every ale they brew is a guess at it`() {
        val right = Mix("apple", "pale", "cool", "orchard")
        val close = right.copy(yeastId = "bakers")
        val home = Household(landId = LONE_LANDS, famousAle = right)
        fun quest(vararg mixes: Mix, now: Long = 10) = log(home.copy(aleBook = mixes.map { Brewed(it, BREE_LAND, jugAt = 5) }), ale = AleStep.ENTERED, now = now).get("famous_ale")
        assertTrue("not before the competition", log(home, ale = AleStep.COMPETITION).isEmpty())
        assertTrue("before the first cask there's nothing heard, and one ale to go", quest().heard.isEmpty() && quest().steps.single().of == 1)
        assertEquals("1 try", quest(close).progress)
        assertEquals(listOf("Pale apple ale, brewed cool with baker's yeast" to "3 of 4 choices are right."), quest(close).tried)
        assertEquals("the jug takes a while", "The jug isn't ready yet.", quest(close, now = 4).tried!!.single().second)
        assertEquals("heard from any land", 1, quest(close).heard.size)
        assertEquals("the next hint comes after three", 3, quest(close).steps.single().of)
        assertFalse(quest(right, now = 4).isDone)
        assertTrue(quest(right, now = 4).ending.isEmpty())
        assertEquals(listOf("You worked it out: pale apple ale, brewed cool with orchard yeast."), quest(right).ending)
        assertTrue(quest(right).isDone)
    }

    @Test
    fun `the patch is a quest once they say they'll help, and finished when there's a bed`() {
        val ground = lone.leafGround!!
        assertTrue(log(Household(leaves = setOf("x"))).isEmpty())
        val asked = Household(leaves = setOf("x"), learned = setOf(ground.id, ground.soil[0].id))
        assertEquals("1 of 3", log(asked).get(ground.id).progress)
        val mended = log(asked.copy(learned = setOf(ground.id) + ground.soil.map { it.id })).get(ground.id)
        assertFalse("still waiting for seedlings", mended.isReady || mended.isDone)
        assertTrue(ground.ready in mended.story && mended.place == Place.INN)
        assertTrue(log(asked, beds = listOf(LeafBed(9, landId = LONE_LANDS))).get(ground.id).isDone)
    }

    @Test
    fun `people in Rivendell ask once they've been visited`() {
        val forge = greatHouse.rooms.first { it.id == FORGE_ROOM }
        assertTrue(log(Household(landId = RIVENDELL)).isEmpty())
        val home = Household(landId = RIVENDELL, learned = setOf("smith_fed")).visiting(forge)
        val quests = log(home, pantry = mapOf("dwarf_iron" to 2))
        assertTrue(quests.get("smith_fed").isDone)
        assertEquals("2 of 6", quests.get("armor_open").progress)
        assertTrue("not asked for yet", quests.none { it.id == "cloaks_open" })
        assertTrue(log(home, pantry = mapOf("dwarf_iron" to 9)).get("armor_open").isReady)
    }

    @Test
    fun `the land they're in comes first, and whatever is ready comes first in it`() {
        val home = Household(landId = LONE_LANDS, wins = mapOf(GOBLINS to 1), asked = listOf("dwarf", "pedlar"))
        val lists = questsByLand(log(home, pantry = mapOf("sage" to 4)), lands, LONE_LANDS)
        assertEquals(listOf(lone.name, lands.first().name), lists.keys.toList())
        assertEquals(listOf("pedlar", "dwarf"), lists.getValue(lands.first().name).map { it.id })
    }

    @Test
    fun `every quest in the game has a title and a reward, and no two share a title`() {
        val built = lands.flatMap { it.builds }.mapNotNull { it.quest?.title }
        val titles = errands.map { it.title } + built + greatHouse.rooms.flatMap { it.quests }.map { it.title } + inns.mapNotNull { it.puzzle?.name } + inns.mapNotNull { it.oldSupper?.name }
        assertTrue(titles.none { it.isBlank() })
        assertEquals(titles.size, titles.toSet().size)
        assertTrue(errands.all { it.reward.isNotBlank() } && lands.mapNotNull { it.leafGround }.all { it.reward.isNotBlank() && it.who.isNotBlank() })
    }
}
