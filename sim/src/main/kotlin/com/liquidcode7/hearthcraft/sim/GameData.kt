package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.GearRules
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.GrowthCurve
import com.liquidcode7.hearthcraft.data.model.InspirationInfo
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File

/** The same data files the app ships with. */
class GameData(
    val fights: List<Encounter>,
    val members: List<BandMember>,
    val curves: List<GrowthCurve>,
    val recipes: List<Recipe>,
    val inspirations: List<InspirationInfo>,
    val relics: List<Relic>,
    val addIns: List<AddIn>,
    val skills: SkillTrees,
    val gear: GearRules
) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        private inline fun <reified T> read(folder: File, name: String): T {
            val file = File(folder, name)
            if (!file.isFile) throw BadSetup("Can't find ${file.path}. Run this from the HearthCraft folder.")
            try {
                return json.decodeFromString(file.readText())
            } catch (e: SerializationException) {
                throw BadSetup("There's a mistake in $name: ${e.message?.lineSequence()?.first()}")
            }
        }

        fun load(folder: File) = GameData(
            fights  = read(folder, "encounters.json"),
            members = read(folder, "band_members.json"),
            curves  = read(folder, "growth_curves.json"),
            recipes = read(folder, "recipes.json"),
            inspirations = read(folder, "inspirations.json"),
            relics = read(folder, "relics.json"),
            addIns = read<List<AddIn>>(folder, "addins.json") + read<List<AddIn>>(folder, "mixes.json"),
            skills = read(folder, "skills.json"),
            gear = read(folder, "gear.json")
        )
    }
}
