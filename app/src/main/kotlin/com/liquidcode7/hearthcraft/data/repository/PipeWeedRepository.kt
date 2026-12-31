package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.isOffered
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.dao.PipeWeedDao
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.Fetch
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.LeafGround
import com.liquidcode7.hearthcraft.data.model.isAsked
import com.liquidcode7.hearthcraft.data.model.isDugIn
import com.liquidcode7.hearthcraft.data.model.isEnough
import com.liquidcode7.hearthcraft.data.model.isMended
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.model.MINUTE_MS
import com.liquidcode7.hearthcraft.data.model.PipeWeed
import com.liquidcode7.hearthcraft.data.model.emptyJars
import com.liquidcode7.hearthcraft.data.model.fetchPrice
import com.liquidcode7.hearthcraft.data.model.hasEmptyJar
import com.liquidcode7.hearthcraft.data.model.leaf
import com.liquidcode7.hearthcraft.data.model.Leaf
import com.liquidcode7.hearthcraft.data.model.pipefulsOf
import com.liquidcode7.hearthcraft.data.model.ripeBedsFor
import kotlinx.coroutines.flow.Flow
import kotlin.random.Random
import javax.inject.Inject
import javax.inject.Singleton

/** Pipe-weed in its beds and jars. */
@Singleton
class PipeWeedRepository @Inject constructor(
    private val dao: PipeWeedDao,
    private val player: PlayerRepository,
    private val transactions: Transactions
) {
    fun observeBeds(): Flow<List<LeafBed>> = dao.observeBeds()
    fun observeJars(): Flow<List<LeafJar>> = dao.observeJars()

    suspend fun jars(): List<LeafJar> = dao.jars()
    suspend fun digFirstBed() = dao.saveBed(LeafBed(id = 0))

    /** Plants a bare bed with a leaf they've found. Does nothing to one that's already growing. [timer] is how long a wait really runs, for Test mode. */
    suspend fun plant(rules: PipeWeed, bedId: Int, leafId: String, now: Long = System.currentTimeMillis(), timer: (Long) -> Long = { it }): Boolean = transactions.run {
        val bed = dao.beds().find { it.id == bedId } ?: return@run false
        if (bed.leafId != null || rules.leaf(leafId) == null || leafId !in player.get()?.home?.leaves.orEmpty()) return@run false
        dao.saveBed(bed.copy(leafId = leafId, readyAt = now + timer(rules.minutesToGrow * MINUTE_MS)))
        true
    }

    /** Fills an empty jar from a ripe bed. Without an empty jar, it waits in the ground. */
    suspend fun harvest(rules: PipeWeed, bedId: Int, now: Long = System.currentTimeMillis(), random: Random = Random.Default): Boolean = transactions.run {
        val bed = dao.beds().find { it.id == bedId } ?: return@run false
        val leafId = bed.leafId ?: return@run false
        val jars = dao.jars()
        if (now < bed.readyAt || !rules.hasEmptyJar(jars)) return@run false
        fillJar(rules, leafId, rules.ownHarvest, now)
        if (random.nextInt(100) < rules.secondJarChance && rules.hasEmptyJar(dao.jars())) fillJar(rules, leafId, rules.ownHarvest, now)
        player.changeHome { it.copy(gardeningXp = it.gardeningXp + rules.harvestXp) }
        dao.saveBed(bed.bare())
        true
    }

    private suspend fun fillJar(rules: PipeWeed, leafId: String, pipefuls: Int, now: Long) {
        val jars = dao.jars()
        val empty = (0 until rules.jars).first { id -> jars.none { it.id == id } }
        dao.saveJar(LeafJar(empty, leafId, pipefuls, filledAt = now))
    }

    /**
     * Pays someone to walk to Bree for a jar of each of [leaves], which can be the same one twice. They pick what's ripe in the beds there, and buy the rest. One trip at a time, and only for leaves they've found.
     * If the patch in [land] is mended and still bare, they bring seedlings for it too.
     */
    suspend fun sendForLeaf(rules: PipeWeed, leaves: List<String>, land: Land? = null, now: Long = System.currentTimeMillis(), timer: (Long) -> Long = { it }): Boolean = transactions.run {
        val home = player.get()?.home ?: return@run false
        val fetching = rules.fetching
        if (home.fetching != null || leaves.size != fetching.jars || !home.leaves.containsAll(leaves)) return@run false
        val allBeds = dao.beds()
        val beds = allBeds.filter { it.landId == BREE_LAND }
        if (rules.emptyJars(dao.jars()) < fetching.jars || !player.spendMoney(rules.fetchPrice(leaves, beds, now))) return@run false
        val picked = ripeBedsFor(leaves, beds, now)
        picked.forEach { dao.saveBed(it.bare()) }
        val needsSeedlings = land?.leafGround?.isMended(home) == true && allBeds.none { it.landId == land.id }
        val seedlingsFor = if (needsSeedlings) land?.id.orEmpty() else ""
        player.changeHome { it.copy(fetching = Fetch(leaves, now + timer(fetching.hours * HOUR_MS), seedlingsFor, own = picked.mapNotNull { bed -> bed.leafId })) }
        true
    }

    /** Takes what they brought back. Anything there's no empty jar for waits at the inn. */
    suspend fun takeLeaf(rules: PipeWeed, now: Long = System.currentTimeMillis()): Boolean = transactions.run {
        val brought = player.get()?.home?.fetching?.takeIf { it.backAt <= now } ?: return@run false
        val taken = brought.leaves.take(rules.emptyJars(dao.jars()))
        if (taken.isEmpty() && brought.seedlingsFor.isEmpty()) return@run false
        if (brought.seedlingsFor.isNotEmpty()) digBed(brought.seedlingsFor)
        val own = taken.fold(brought.own) { left, leafId ->
            fillJar(rules, leafId, if (leafId in left) rules.ownHarvest else rules.harvest, now)
            left - leafId       // one bed, one jar
        }
        val left = brought.leaves.drop(taken.size)
        player.changeHome { it.copy(fetching = if (left.isEmpty()) null else brought.copy(leaves = left, seedlingsFor = "", own = own)) }
        true
    }

    suspend fun buyBed(rules: PipeWeed): Boolean = transactions.run {
        val beds = dao.beds().count { it.landId == BREE_LAND }
        val price = rules.bedPrices.getOrNull(beds - 1) ?: return@run false
        if (!player.spendMoney(price)) return@run false
        digBed(BREE_LAND)
        true
    }

    private suspend fun digBed(landId: String) = dao.saveBed(LeafBed(id = (dao.beds().maxOfOrNull { it.id } ?: -1) + 1, landId = landId))

    private fun LeafBed.bare() = copy(leafId = null, readyAt = 0)

    /** Says yes to mending the ground. From then on, what it needs turns up. */
    suspend fun askAbout(ground: LeafGround): Boolean = transactions.run {
        val home = player.get()?.home ?: return@run false
        if (home.leaves.isEmpty() || !ground.isOffered(home) || ground.isAsked(home)) return@run false
        player.changeHome { it.copy(learned = it.learned + ground.id) }
        true
    }

    /** Digs one part of the soil in, for good. The last one makes it a bed, if the seedlings are here already. */
    suspend fun digIn(ground: LeafGround, partId: String, landId: String): Boolean = transactions.run {
        val home = player.get()?.home ?: return@run false
        val part = ground.soil.find { it.id == partId } ?: return@run false
        if (!ground.isAsked(home) || part.isDugIn(home) || !part.isEnough(home)) return@run false
        player.changeHome { it.copy(learned = it.learned + part.id) }
        val isMended = player.get()?.home?.let { ground.isMended(it) } == true
        if (isMended && ground.hasSeedlings && dao.beds().none { it.landId == landId }) digBed(landId)
        true
    }

    /** Takes a pipeful for each of [leaves], oldest jar first. Changes nothing if there aren't enough. */
    suspend fun smokeEach(leaves: Collection<Leaf>): Boolean = transactions.run {
        val wanted = leaves.groupingBy { it.id }.eachCount()
        val jars = dao.jars()
        if (wanted.any { (id, count) -> pipefulsOf(id, jars) < count }) return@run false
        wanted.forEach { (id, count) ->
            var left = count
            for (jar in jars.filter { it.leafId == id }.sortedBy { it.filledAt }) {
                val taken = minOf(left, jar.pipefuls)
                if (taken > 0) smoke(jar.id, taken)
                left -= taken
            }
        }
        true
    }

    /** Takes [pipefuls] out of a jar. Does nothing if there aren't that many. The last one leaves the jar empty. */
    suspend fun smoke(jarId: Int, pipefuls: Int): Boolean = transactions.run {
        val jar = dao.jars().find { it.id == jarId && it.pipefuls >= pipefuls } ?: return@run false
        if (jar.pipefuls == pipefuls) dao.removeJar(jarId) else dao.saveJar(jar.copy(pipefuls = jar.pipefuls - pipefuls))
        true
    }

    /** Throws out what's left, to make room. */
    suspend fun emptyJar(jarId: Int) = dao.removeJar(jarId)
}
