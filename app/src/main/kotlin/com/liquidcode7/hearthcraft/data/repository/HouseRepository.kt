package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.picking
import com.liquidcode7.hearthcraft.data.model.hasForThePot
import com.liquidcode7.hearthcraft.data.model.takenForThePot
import com.liquidcode7.hearthcraft.data.model.askedNow
import com.liquidcode7.hearthcraft.data.model.Errand
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.HiddenPlace
import com.liquidcode7.hearthcraft.data.model.HomeBuild
import com.liquidcode7.hearthcraft.data.model.naming
import com.liquidcode7.hearthcraft.data.model.House
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.data.model.isJobDone
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.doneSoFar
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.isOpen
import com.liquidcode7.hearthcraft.data.model.linedUp
import com.liquidcode7.hearthcraft.data.model.lit
import com.liquidcode7.hearthcraft.data.model.isTheirs
import com.liquidcode7.hearthcraft.data.model.plus
import com.liquidcode7.hearthcraft.data.model.Shelf
import com.liquidcode7.hearthcraft.data.model.SkillTree
import com.liquidcode7.hearthcraft.engine.Outcome
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil

/** Building up the house, what it makes, and the add-ins on its shelf. Every change is one save. */
// The clearing draught, for saves from Full-18 to Full-20.
private const val OLD_DRAUGHT = "clearing_draught"
private const val OLD_STILL = "inn_still_clearing"
private const val OLD_BATCH = 3f
private const val OLD_BATCH_TOOK = 4

@Singleton
class HouseRepository @Inject constructor(
    private val inventory: InventoryRepository,
    private val player: PlayerRepository,
    private val combat: CombatRepository,
    private val transactions: Transactions
) {
    /** [firstWaitMs] is how long until something that starts itself is first ready. */
    suspend fun build(build: HomeBuild, land: Land, inn: Inn, firstWaitMs: Long, now: Long = System.currentTimeMillis()): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        if (!build.isJobDone(state, land, inn)) return@run false
        if (!build.isOpen(doneSoFar(state, land)) || !player.buildAtHome(build.id, build.price)) return@run false
        player.openPlaces(land.places.filter { it.opensWith == build.id }.map { it.id })
        if (build.makes?.startsItself == true) player.changeHome { it.copy(readyAt = it.readyAt + (build.id to now + firstWaitMs)) }
        true
    }

    /** The clearing draught was taken out of the game. Whatever's left of it goes back to the burdock it was made from, once. */
    suspend fun returnClearingDraughts() = transactions.run {
        val home = player.get()?.home ?: return@run
        val batches = (home.brewed[OLD_DRAUGHT] ?: 0) / OLD_BATCH + (if (OLD_STILL in home.readyAt) 1f else 0f)
        if (batches == 0f) return@run
        inventory.addIngredient("burdock", ceil(batches * OLD_BATCH_TOOK).toInt())
        player.changeHome { it.copy(brewed = it.brewed - OLD_DRAUGHT, readyAt = it.readyAt - OLD_STILL, drinks = it.drinks.filterValues { id -> id != OLD_DRAUGHT }) }
    }

    /** Keeps an old save's upgrades for sale, once, and asks it anything that's been added to the game since. */
    suspend fun lineUp(errands: List<Errand>, visitsToTrust: Int) = transactions.run {
        player.change { it.linedUp() }
        player.changeHome { it.askedNow(errands, visitsToTrust) }
    }

    /** Lights a beacon they've been to. */
    suspend fun light(place: HiddenPlace, land: Land): Boolean = transactions.run {
        val lit = player.get()?.home?.let { place.lit(land, it) } ?: return@run false
        player.changeHome { lit }
        true
    }

    /** Puts in what it takes. Does nothing if it's busy or there isn't enough. */
    suspend fun start(build: HomeBuild, waitMs: Long, now: Long = System.currentTimeMillis()): Boolean = transactions.run {
        val home = player.get()?.home ?: return@run false
        val makes = build.makes ?: return@run false
        if (!build.isTheirs(home) || build.id in home.readyAt || makes.takes.any { (id, count) -> inventory.ingredientQty(id) < count }) return@run false
        makes.takes.forEach { (id, count) -> inventory.removeIngredient(id, count) }
        player.changeHome { it.copy(readyAt = it.readyAt + (build.id to now + waitMs)) }
        true
    }

    /** Brings in what's ready, once, and [alsoGives] for the spice shelf. The orchard and the cellar start again by themselves. */
    suspend fun collect(
        build: HomeBuild, nextWaitMs: Long, now: Long = System.currentTimeMillis(), alsoGives: String? = null, today: Long = dayNumber(now, isFast = false)
    ): Boolean = transactions.run {
        val makes = build.makes ?: return@run false
        val readyAt = player.get()?.home?.readyAt?.get(build.id) ?: return@run false
        if (now < readyAt) return@run false
        if (makes.goesTo == Shelf.PANTRY) inventory.addIngredient(makes.id, makes.quantity)
        player.changeHome {
            it.copy(
                readyAt = if (makes.startsItself) it.readyAt + (build.id to now + nextWaitMs) else it.readyAt - build.id,
                addIns = if (makes.goesTo == Shelf.SPICE_SHELF) it.addIns.plus(makes.id, makes.quantity) else it.addIns,
                brewed = if (makes.goesTo == Shelf.DRAUGHTS) it.brewed.plus(makes.id, makes.quantity) else it.brewed,
                learned = if (makes.teaches.isEmpty()) it.learned else it.learned + makes.teaches
            )
        }
        if (alsoGives != null) player.changeHome { it.copy(addIns = it.addIns.plus(alsoGives, 1)) }
        if (makes.startsItself) player.changeHome { it.picking(makes.id, today) }
        if (build.isStill) player.addHohXp(PlayerRepository.XP_HOH_REPEAT)
        true
    }

    /**
     * Puts one [addIn] on up to [most] cooked meals, all the same and all plain, and returns how many it did. [most] is 0 without the skill.
     * The meals and the extra change together or not at all.
     */
    suspend fun addAtThePlate(addIn: AddIn, meal: Serving, most: Int): Int = transactions.run {
        val home = player.get()?.home ?: return@run 0
        if (addIn.isMix || meal.extras.isNotEmpty() || !home.hasForThePot(listOf(addIn))) return@run 0
        val count = (most downTo 1).firstOrNull { inventory.takeServings(List(it) { meal }) } ?: return@run 0
        repeat(count) { inventory.addPreparedFood(meal.recipeId, meal.grade, addIn.id) }
        player.changeHome { it.takenForThePot(listOf(addIn)) }
        count
    }

    /** Sits everyone down to [plates] after a win, once for each fight. [table] is the one in the land they fought in, and [giveXp] is what it adds for each of them. */
    suspend fun shareTable(house: House, table: String, bandId: String, plates: List<Serving>, winXp: Int, giveXp: suspend (Int) -> Unit): Boolean = transactions.run {
        val report = combat.get(bandId) ?: return@run false
        val home = player.get()?.home ?: return@run false
        if (report.outcome != Outcome.VICTORY.name || report.xpGranted == 0 || home.tableSharedFor == report.createdAtMs) return@run false
        if (table !in home.built || plates.size != house.tableMeals || !inventory.takeServings(plates)) return@run false
        val xp = house.tableXp(winXp)
        player.changeHome { it.copy(tableSharedFor = report.createdAtMs) }
        combat.save(report.copy(xpGranted = report.xpGranted + xp))
        giveXp(xp)
        true
    }

    /** Takes a skill or gives it up. [points] is how many they have to spend at their level. */
    suspend fun tapSkill(memberId: String, tree: SkillTree, skillId: String, points: Int, isLastOpen: Boolean) = transactions.run {
        player.changeHome {
            val chosen = it.skills[memberId].orEmpty()
            it.copy(
                skills = it.skills + (memberId to tree.tapped(skillId, chosen, points, isLastOpen)),
                fightSkillsFound = it.fightSkillsFound + (memberId to tree.found(chosen, it.fightSkillsFound[memberId].orEmpty()))
            )
        }
    }

    /** Null puts the pipe away. */
    suspend fun pickPipe(memberId: String, leafId: String?) = transactions.run {
        player.changeHome { it.copy(pipes = if (leafId == null) it.pipes - memberId else it.pipes + (memberId to leafId)) }
    }

    suspend fun pickDraught(memberId: String, draughtId: String?) = transactions.run {
        player.changeHome { it.copy(drinks = if (draughtId == null) it.drinks - memberId else it.drinks + (memberId to draughtId)) }
    }

    /** One of their relics, or null for the normal weapon they had before any of them. */
    suspend fun pickWeapon(memberId: String, relicId: String?) = transactions.run {
        player.changeHome { if (relicId == null) it.copy(plainWeapons = it.plainWeapons + memberId) else it.taking(memberId, relicId) }
    }

    private fun Household.taking(memberId: String, relicId: String) = copy(plainWeapons = plainWeapons - memberId, carrying = carrying + (memberId to relicId))

    suspend fun nameRelic(relicId: String, typed: String) = transactions.run { player.changeHome { it.naming(relicId, typed) } }

    /** They've seen it being found, and it has whatever name they gave it there. Its [bearerId] takes it up. */
    suspend fun unveil(relicId: String, typed: String, bearerId: String?) = transactions.run {
        player.changeHome { it.naming(relicId, typed).copy(unveiled = it.unveiled + relicId).let { home -> if (bearerId == null) home else home.taking(bearerId, relicId) } }
    }

    /** Takes what they're given at a door. Once they have it, it opens things like winning a fight does. */
    suspend fun learn(what: String) = transactions.run { player.changeHome { it.copy(learned = it.learned + what) } }

    suspend fun markRead(page: String) = transactions.run { player.changeHome { it.copy(read = it.read + page) } }
}

fun House.tableXp(winXp: Int): Int = winXp * tableXpPercent / 100
