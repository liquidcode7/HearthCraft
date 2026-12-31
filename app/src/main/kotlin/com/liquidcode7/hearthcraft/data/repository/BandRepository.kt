package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.wornBy
import com.liquidcode7.hearthcraft.data.model.outfitOf
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.xpOwed
import com.liquidcode7.hearthcraft.data.model.Eaten
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Preparation
import com.liquidcode7.hearthcraft.engine.Plate
import com.liquidcode7.hearthcraft.engine.plate
import com.liquidcode7.hearthcraft.data.db.BandMemberState
import com.liquidcode7.hearthcraft.data.db.dao.BandMemberStateDao
import com.liquidcode7.hearthcraft.data.db.dao.HohSessionDao
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.levelForCombatXp
import com.liquidcode7.hearthcraft.data.model.relicCarriedBy
import com.liquidcode7.hearthcraft.data.model.relics
import com.liquidcode7.hearthcraft.data.model.startRolling
import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.engine.memberInput
import com.liquidcode7.hearthcraft.engine.partyOrder
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class BandRepository @Inject constructor(
    private val dao: BandMemberStateDao,
    private val hohSessionDao: HohSessionDao,
    private val gameData: GameDataRepository,
    private val player: PlayerRepository
) {
    fun observeMemberStates(): Flow<List<BandMemberState>> = dao.observeAll()

    suspend fun initMembers(bandId: String) {
        membersOf(bandId)
            .forEach { member ->
                dao.upsert(BandMemberState(memberId = member.id))
            }
    }

    suspend fun woundMember(
        memberId: String,
        grievous: Boolean,
        durationMs: Long,
        woundTypes: List<String> = emptyList()
    ) {
        val existing = dao.get(memberId) ?: BandMemberState(memberId = memberId)
        val status = if (grievous) "grievously_wounded" else "wounded"
        dao.upsert(existing.copy(
            woundStatus = status,
            woundedSinceMs = System.currentTimeMillis(),
            woundedDurationMs = durationMs
        ))
        if (grievous && woundTypes.isNotEmpty()) {
            dao.setWoundTypes(memberId, woundTypes.joinToString(","))
        }
    }

    suspend fun healWound(memberId: String) = dao.healWound(memberId)

    suspend fun completeHohRecovery(memberId: String) {
        dao.healWound(memberId)
        dao.clearHohState(memberId)
        hohSessionDao.delete(memberId)
    }

    // Clears the pending recovery buff for everyone who was in the fight.
    // The buff is one-shot — it fires on the first mission after HoH recovery and is
    // then consumed regardless of encounter outcome.
    suspend fun consumeRecoveryBuffs(memberIds: Set<String>) {
        memberIds.forEach { id ->
            val state = dao.get(id) ?: return@forEach
            if (state.recoveryBuffPending) dao.consumeRecoveryBuff(id)
        }
    }

    suspend fun aliveMemberIds(bandId: String): List<String> =
        membersOf(bandId)
            .filter { dao.get(it.id)?.isAlive != false }
            .map { it.id }

    /** Call it inside a transaction, so the luck is saved with the first XP it counts for. */
    suspend fun grantCombatXp(bandId: String, xp: Int) {
        val levels = membersOf(bandId).associate { it.id to levelOf(dao.get(it.id)) }
        player.changeHome { it.startRolling(levels, Random::nextLong) }
        aliveMemberIds(bandId).forEach { id ->
            dao.addCombatXp(memberId = id, xp = xp)
        }
    }

    /** The XP of whoever has the least. */
    suspend fun lowestXp(bandId: String): Int = aliveMemberIds(bandId).minOfOrNull { dao.get(it)?.combatXp ?: 0 } ?: 0

    /** For a save that beat the last barrow before that raised anyone's level. Call it inside a transaction. */
    suspend fun payWhatIsOwed() {
        val state = player.get() ?: return
        val bandId = state.chosenBandId.ifEmpty { return }
        val owed = xpOwed(gameData.encounters, state.home.wins, lowestXp(bandId))
        if (owed > 0) grantCombatXp(bandId, owed)
    }

    suspend fun membersOf(bandId: String): List<BandMember> =
        chosenMembers(gameData.bandMembers, bandId, player.get()?.fighterBuild ?: "ranged")

    private fun levelOf(state: BandMemberState?): Int = levelForCombatXp(state?.combatXp ?: 0)

    /** Everyone who's going, as they are when they go in. */
    suspend fun memberInputsForBand(bandId: String, prepared: Preparation, enemyCategory: String?): List<MemberInput> {
        val state = player.get()
        val relicsWon = state?.relics.orEmpty()
        val plainWeapons = state?.home?.plainWeapons.orEmpty()
        val carrying = state?.home?.carrying.orEmpty()
        val growth = state?.home?.growth
        val home = state?.home ?: Household()
        return partyOrder(membersOf(bandId)).filter { it.id in prepared.going }.map { member ->
            val state = dao.get(member.id)
            prepared.ready(memberInput(
                member           = member,
                curves           = gameData.growthCurves,
                level            = levelOf(state),
                plate            = prepared.meals[member.id]?.let(::plateOf),
                recoveryBuffMult = if (state?.recoveryBuffPending == true)
                    EncounterEngine.recoveryBuffMultiplier(state.recoveryBuffGrade, state.recoveryBuffTier)
                else 1.0f,
                relic            = relicCarriedBy(member, gameData.relics, relicsWon, plainWeapons, carrying),
                enemyCategory    = enemyCategory,
                growth           = growth,
                outfit           = gameData.gear.outfitOf(home.wornBy(member.id))
            ), gameData.extras, gameData.skills, gameData.draughts)
        }
    }

    private fun plateOf(meal: Eaten): Plate? = gameData.recipes.find { it.id == meal.dishId }?.plate(Grade.fromOrdinal(meal.grade))
}
