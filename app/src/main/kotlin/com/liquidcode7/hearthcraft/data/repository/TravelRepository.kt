package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.canGoThere
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Journey
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.PACKS
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.isOnTheRoad
import javax.inject.Inject
import javax.inject.Singleton

/** Walking from one land to another. */
@Singleton
class TravelRepository @Inject constructor(
    private val player: PlayerRepository,
    private val sessions: SessionRepository,
    private val garden: GardenRepository,
    private val transactions: Transactions
) {
    /** Sets off for [to], teaches the dishes they pick up along the Road, and has a bed waiting when they get there. Does nothing unless everyone is home and has their packs, and the Road is open that far. */
    suspend fun setOff(to: Land, waitMs: Long, now: Long = System.currentTimeMillis()): Boolean = transactions.run {
        val state = player.get() ?: return@run false
        if (PACKS !in state.home.built || !to.canGoThere(state.home.done) || state.home.landId == to.id || state.home.isOnTheRoad(now) || isAnyoneOut(state)) return@run false
        player.changeHome { it.copy(landId = to.id, journey = Journey(leftAt = now, arrivesAt = now + waitMs)) }
        player.discoverRecipes(to.teaches)
        garden.digFirstBed(to.id)
        true
    }

    // A day out counts until it's unpacked, so nothing they found gets left behind.
    private suspend fun isAnyoneOut(state: PlayerState): Boolean =
        state.home.trip != null || sessions.activeGathering() != null || sessions.activeEncounter(state.chosenBandId) != null
}
