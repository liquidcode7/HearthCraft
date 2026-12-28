package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.db.LeafBed
import com.liquidcode7.hearthcraft.data.db.LeafJar
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.dao.PipeWeedDao
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import com.liquidcode7.hearthcraft.data.model.PipeWeed
import com.liquidcode7.hearthcraft.data.model.hasEmptyJar
import com.liquidcode7.hearthcraft.data.model.leaf
import com.liquidcode7.hearthcraft.data.model.Leaf
import com.liquidcode7.hearthcraft.data.model.pipefulsOf
import kotlinx.coroutines.flow.Flow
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
        dao.saveBed(bed.copy(leafId = leafId, readyAt = now + timer(rules.hoursToGrow * HOUR_MS)))
        true
    }

    /** Fills an empty jar from a ripe bed. Without an empty jar, it waits in the ground. */
    suspend fun harvest(rules: PipeWeed, bedId: Int, now: Long = System.currentTimeMillis()): Boolean = transactions.run {
        val bed = dao.beds().find { it.id == bedId } ?: return@run false
        val leafId = bed.leafId ?: return@run false
        val jars = dao.jars()
        if (now < bed.readyAt || !rules.hasEmptyJar(jars)) return@run false
        val empty = (0 until rules.jars).first { id -> jars.none { it.id == id } }
        dao.saveJar(LeafJar(empty, leafId, rules.harvest, filledAt = now))
        dao.saveBed(LeafBed(bedId))
        true
    }

    suspend fun buyBed(rules: PipeWeed): Boolean = transactions.run {
        val beds = dao.beds().size
        val price = rules.bedPrices.getOrNull(beds - 1) ?: return@run false
        if (!player.spendMoney(price)) return@run false
        dao.saveBed(LeafBed(id = beds))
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
