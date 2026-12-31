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

private val FORGE_MATERIALS = setOf("dwarf_iron", "old_silver", "stag_hide", "mountain_wool", "white_crystal", "green_beryl")

/** Rivendell: a house to walk around in, people to help there, and materials outside instead of new food. */
class RivendellTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val lands = landsFrom(listOf(read("land"), read("lone_lands"), read("trollshaws"), read("rivendell")))
    private val land = lands.last()
    private val inn = json.decodeFromString<List<Inn>>(read("inns")).first { it.landId == RIVENDELL }
    private val house: GreatHouse = json.decodeFromString(read("rivendell_house"))
    private val ingredients: List<Ingredient> = json.decodeFromString(read("ingredients"))
    private val recipes: List<Recipe> = json.decodeFromString(read("recipes"))

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao()
    private val player = PlayerRepository(dao)
    private val rooms = RoomRepository(store.inventory, player, store.transactions)
    private val home get() = dao.state!!.home

    private fun starting(home: Household = Household()) {
        dao.state = PlayerState(chosenBandId = "greycloaks", household = home.copy(landId = RIVENDELL).saved())
    }
    private fun quest(id: String) = house.rooms.flatMap { it.quests }.first { it.id == id }

    @Test
    fun `the Road goes on there once the trolls' fire is out`() {
        assertEquals("greycloaks_troll_band", land.opensWith)
        assertFalse(land.canGoThere(emptySet()))
        assertEquals("an hour from the Trollshaws", 60, roadMinutes(lands, TROLLSHAWS, RIVENDELL))
    }

    @Test
    fun `the kitchen, both fires and the oven have always been there, and so has the hall`() {
        starting()
        assertTrue(hasKitchenAt(dao.state!!, now = 0))
        assertEquals(cookingPlaces(hasSecondHearth = true, hasOven = true), cookingPlacesAt(dao.state!!, now = 0))
        assertTrue(inn.isOpen(land, emptySet()))
    }

    @Test
    fun `everything for the forge grows or lies somewhere out there, and so does every dish from the Trollshaws`() {
        val here = land.places.flatMap { it.ingredientIds }.toSet()
        assertTrue(here.containsAll(FORGE_MATERIALS))
        assertTrue(ingredients.map { it.id }.containsAll(here))
        for (dish in recipes.filter { it.landId == TROLLSHAWS && it.recipeClass == FOOD_CLASS }) assertTrue(dish.id, here.containsAll(dish.ingredients.map { it.id }))
        assertTrue("no new dishes", recipes.none { it.landId == RIVENDELL } && land.teaches.isEmpty())
        assertTrue(land.places.all { it.ingredientIds.size in 2..4 && it.lines.size == 3 })
        assertEquals("every place can be reached", land.places.map { it.id }.toSet(), (land.startingPlaces + land.directions.flatMap { it.finds }.filter { it.isNotEmpty() }).toSet())
        assertTrue(land.directions.flatMap { it.brings }.all { it in here })
        assertTrue("food from before turns up on the spice shelf", land.addInsHere.isNotEmpty())
    }

    @Test
    fun `people in the hall ask for dishes from the Trollshaws`() = runBlocking {
        starting()
        player.discoverRecipes(recipes.filter { it.recipeClass == FOOD_CLASS }.map { it.id })
        repeat(20) {
            player.change { it.with(inn, InnState()) }
            InnRepository(store.inventory, player, store.transactions).welcomeGuest(inn, recipes)
            val dish = dao.state!!.at(inn).guest!!.dishId
            assertEquals(TROLLSHAWS, recipes.first { it.id == dish }.landId)
        }
        assertTrue(inn.guests.all { inn.lines.getValue(it).size == 3 })
    }

    // ── The rooms ──

    @Test
    fun `every room can be tapped on the picture, clear of the others`() {
        assertEquals(setOf("forge", "library", "kitchens", "hall"), house.rooms.map { it.id }.toSet())
        for (room in house.rooms) {
            assertTrue(room.id, room.area.left < room.area.right && room.area.top < room.area.bottom && room.guide.isNotEmpty())
            for (other in house.rooms) if (other.id != room.id) assertTrue("${room.id} and ${other.id}",
                room.area.right <= other.area.left || other.area.right <= room.area.left || room.area.bottom <= other.area.top || other.area.bottom <= room.area.top)
        }
    }

    @Test
    fun `a room always has something to say, however far they are`() {
        val stages = listOf(emptySet(), setOf("first_piece"), setOf("first_piece", "anvil_bare"))
        for (room in house.rooms) for (done in stages) assertTrue("${room.id} $done", room.looksNow(done).isNotEmpty())
    }

    @Test
    fun `the first visit is remembered, so the guide only opens by itself once`() = runBlocking {
        starting()
        val forge = house.rooms.first { it.id == "forge" }
        assertTrue(forge.isNewTo(home))
        rooms.visit(forge)
        assertFalse(forge.isNewTo(home))
    }

    @Test
    fun `each thing someone wants opens the next, and only the first is asked at once`() {
        val forge = house.rooms.first { it.id == "forge" }
        assertEquals(listOf("smith_fed"), forge.questsNow(emptySet()).map { it.id })
        assertEquals(listOf("armor_open"), forge.questsNow(setOf("smith_fed")).map { it.id })
        assertTrue("nothing until they've made something", forge.questsNow(setOf("smith_fed", "armor_open")).isEmpty())
        assertEquals(listOf("cloaks_open"), forge.questsNow(setOf("smith_fed", "armor_open", "first_piece")).map { it.id })
    }

    @Test
    fun `whatever someone wants for the forge can be found by then`() {
        val here = land.places.flatMap { it.ingredientIds }
        for (quest in house.rooms.flatMap { it.quests }) assertTrue(quest.id, quest.takes.keys.all { it in here } && (quest.takes.isNotEmpty() || quest.meals > 0))
    }

    @Test
    fun `a supper is given from the plainest meal that will do, and just once`() = runBlocking {
        starting()
        val quest = quest("smith_fed")
        val spare = mapOf(Serving("goose_and_crab_apples", 2) to 3, Serving("goose_and_crab_apples", 4) to 1, Serving("buttered_trout", 3) to 1, Serving("mushroom_supper", 3, "dark_honey") to 1)
        val meals = quest.mealsFrom(spare, recipes)!!
        assertEquals(listOf(Serving("buttered_trout", 3)), meals)
        spare.keys.forEach { store.inventory.addPreparedFood(it.recipeId, it.grade, it.extras) }
        assertFalse("not good enough", rooms.give(quest, listOf(Serving("goose_and_crab_apples", 2)), recipes))
        assertTrue(rooms.give(quest, meals, recipes))
        assertTrue(quest.id in home.done)
        assertEquals(0, store.inventory.preparedFoodQty("buttered_trout"))
        store.inventory.addPreparedFood("buttered_trout", 3)
        assertFalse(rooms.give(quest, meals, recipes))
        assertEquals("the second one is still theirs", 1, store.inventory.preparedFoodQty("buttered_trout"))
    }

    @Test
    fun `two dishes means two different ones, from the Trollshaws`() {
        val quest = quest("two_dishes")
        assertNull(quest.mealsFrom(mapOf(Serving("goose_and_crab_apples", 3) to 5, Serving("buttered_trout", 4) to 5), recipes))
        assertEquals(
            listOf("goose_and_crab_apples", "perch_in_sorrel_broth"),
            quest.mealsFrom(mapOf(Serving("goose_and_crab_apples", 2) to 1, Serving("perch_in_sorrel_broth", 3) to 1), recipes)!!.map { it.recipeId }.sorted()
        )
    }

    @Test
    fun `iron is handed over all at once or not at all, and not before it's asked for`() = runBlocking {
        starting()
        val quest = quest("armor_open")
        val count = quest.takes.getValue("dwarf_iron")
        store.inventory.addIngredient("dwarf_iron", count - 1)
        player.changeHome { it.copy(learned = setOf("smith_fed")) }
        assertFalse(rooms.give(quest, emptyList(), recipes))
        assertEquals(count - 1, store.inventory.ingredientQty("dwarf_iron"))
        store.inventory.addIngredient("dwarf_iron", 2)
        player.changeHome { it.copy(learned = emptySet()) }
        assertFalse("he hasn't asked", rooms.give(quest, emptyList(), recipes))
        player.changeHome { it.copy(learned = setOf("smith_fed")) }
        assertTrue(rooms.give(quest, emptyList(), recipes))
        assertEquals(1, store.inventory.ingredientQty("dwarf_iron"))
    }
}
