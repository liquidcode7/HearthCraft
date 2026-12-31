package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.HomeSkills
import com.liquidcode7.hearthcraft.data.model.Perks
import com.liquidcode7.hearthcraft.data.model.with
import com.liquidcode7.hearthcraft.data.model.StateWords
import com.liquidcode7.hearthcraft.data.model.TestStart
import com.liquidcode7.hearthcraft.data.model.landsFrom
import com.liquidcode7.hearthcraft.data.model.ForgeRules
import com.liquidcode7.hearthcraft.data.model.GearRules
import com.liquidcode7.hearthcraft.data.model.pairsOf
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.PatchNotes
import android.content.Context
import com.liquidcode7.hearthcraft.data.model.Band
import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.data.model.Ale
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import com.liquidcode7.hearthcraft.data.model.Draught
import com.liquidcode7.hearthcraft.data.model.Errand
import com.liquidcode7.hearthcraft.data.model.GreatHouse
import com.liquidcode7.hearthcraft.data.model.House
import com.liquidcode7.hearthcraft.data.model.PipeWeed
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.Garden
import com.liquidcode7.hearthcraft.data.model.Grimoire
import com.liquidcode7.hearthcraft.data.model.GrowthCurve
import com.liquidcode7.hearthcraft.data.model.GuideEntry
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.data.model.InspirationInfo
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.OddsGuide
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.Relic
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameDataRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }

    val bands: List<Band> by lazy { load("bands.json") }
    val bandMembers: List<BandMember> by lazy { load("band_members.json") }
    val ingredients: List<Ingredient> by lazy { load("ingredients.json") }
    /** Every dish and remedy, and every two dishes that go in one pot. */
    val recipes: List<Recipe> by lazy { load<Recipe>("recipes.json").let { it + pairsOf(it) } }
    val encounters: List<Encounter> by lazy { load("encounters.json") }
    val grimoires: List<Grimoire> by lazy { load("grimoires.json") }
    val growthCurves: List<GrowthCurve> by lazy { load("growth_curves.json") }

    val inns: List<Inn> by lazy { load("inns.json") }
    val inspirations: List<InspirationInfo> by lazy { load("inspirations.json") }
    val fightGuide: List<GuideEntry> by lazy { load("fight_guide.json") }
    val effectWords: List<StateWords> by lazy { load("effects.json") }
    val changelog: List<PatchNotes> by lazy { load("changelog.json") }
    val relics: List<Relic> by lazy { load("relics.json") }
    val greatHouse: GreatHouse by lazy { json.decodeFromString(readData("rivendell_house.json")) }
    val gear: GearRules by lazy { json.decodeFromString(readData("gear.json")) }
    val forge: ForgeRules by lazy { json.decodeFromString(readData("forge.json")) }
    val house: House by lazy { json.decodeFromString(readData("house.json")) }
    val errands: List<Errand> by lazy { load("errands.json") }
    val skills: SkillTrees by lazy { json.decodeFromString(readData("skills.json")) }
    val addIns: List<AddIn> by lazy { load("addins.json") }
    /** Everything that can be in a meal: one from the spice shelf, or two together. */
    val extras: List<AddIn> by lazy { addIns + load<AddIn>("mixes.json") }
    val homeSkills: HomeSkills by lazy { json.decodeFromString(readData("home_skills.json")) }
    val draughts: List<Draught> by lazy { load("draughts.json") }
    val cooking: Cooking by lazy { json.decodeFromString(readData("cooking.json")) }
    val garden: Garden by lazy { json.decodeFromString(readData("garden.json")) }
    val pipeWeed: PipeWeed by lazy { json.decodeFromString(readData("pipeweed.json")) }
    val ale: Ale by lazy { json.decodeFromString(readData("ale.json")) }
    val testStarts: List<TestStart> by lazy { load("test_starts.json") }
    val oddsGuide: OddsGuide by lazy { json.decodeFromString(readData("odds.json")) }
    /** Every land, in the order the Road goes. */
    val lands: List<Land> by lazy { landsFrom(listOf("land.json", "lone_lands.json", "trollshaws.json", "rivendell.json").map(::readData)) }
    val bree: Land get() = lands.first()

    /** What the player's own skills change. The rules below come with that worked in already. */
    fun perksOf(home: Household): Perks = homeSkills.perksOf(home)
    fun gardenOf(home: Household): Garden = garden.with(perksOf(home))
    fun pipeWeedOf(home: Household): PipeWeed = pipeWeed.with(perksOf(home))

    /** Where they are, or where they're going. */
    fun landOf(home: Household): Land = land(home.landId).with(perksOf(home))
    fun innOf(home: Household): Inn = innIn(landOf(home))
    fun innIn(land: Land): Inn = inns.first { it.landId == land.id }.with(land.perks)
    fun land(id: String): Land = lands.first { it.id == id }

    private val starterInventory: Map<String, List<StarterItem>> by lazy {
        json.decodeFromString(readData("starter_inventory.json"))
    }

    fun starterInventoryFor(bandId: String): List<Pair<String, Int>> =
        starterInventory[bandId]?.map { it.id to it.qty } ?: emptyList()

    private inline fun <reified T> load(filename: String): List<T> =
        json.decodeFromString(readData(filename))

    private fun readData(filename: String): String =
        context.assets.open("data/$filename").bufferedReader().readText()
}

/** Healing recipes come from books. Food is known from the start. */
fun isHealingKnown(recipe: Recipe, foundGrimoires: Set<String>): Boolean =
    recipe.recipeClass == "hoh" && "hoh_t${recipe.hohTier}" in foundGrimoires

@Serializable
private data class StarterItem(val id: String, val qty: Int)
