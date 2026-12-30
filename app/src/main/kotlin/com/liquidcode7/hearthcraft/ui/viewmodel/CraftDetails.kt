package com.liquidcode7.hearthcraft.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.db.Transactions
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.Craft
import com.liquidcode7.hearthcraft.data.model.HomeSkill
import com.liquidcode7.hearthcraft.data.model.HomeSkills
import com.liquidcode7.hearthcraft.data.model.LevelProgress
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.levelOf
import com.liquidcode7.hearthcraft.data.model.pointsIn
import com.liquidcode7.hearthcraft.data.repository.GameDataRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.TestMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One skill on the page. [isLocked] is while the one before it has no points, and [stepsOff] is how many skills off it is from one they know. */
data class CraftSkill(val skill: HomeSkill, val points: Int, val most: Int, val isLocked: Boolean, val canAdd: Boolean, val stepsOff: Int) {
    val isSecret: Boolean get() = stepsOff > 0
}

data class CraftBranch(val name: String, val skills: List<CraftSkill>)

/** The skills page for one craft. [isBackTomorrow] is when there are points to take back, but they've done that today. */
data class CraftDetail(
    val craft: Craft, val level: LevelProgress, val pointsLeft: Int, val branches: List<CraftBranch>, val canTakeBack: Boolean, val isBackTomorrow: Boolean
) {
    /** There's always somewhere for a point to go, because a tree takes more than there are. */
    val hasSomethingToSpend: Boolean get() = pointsLeft > 0
}

fun craftDetail(skills: HomeSkills, craft: Craft, state: PlayerState, cooking: Cooking, today: Long): CraftDetail {
    val home = state.home
    val level = levelOf(craft, state, cooking)
    val canTakeBack = skills.canTakeBack(home, craft, today)
    return CraftDetail(
        craft, level, skills.pointsLeft(home, craft, level.level),
        branches = skills.tree(craft).branches.map { branch ->
            CraftBranch(branch.name, branch.skills.mapIndexed { i, skill ->
                val before = branch.skills.getOrNull(i - 1)
                CraftSkill(
                    skill, home.pointsIn(skill.id), skills.mostInASkill, isLocked = before != null && home.pointsIn(before.id) == 0,
                    canAdd = skills.canAdd(home, craft, skill.id, level.level), stepsOff = branch.skills.take(branch.skills.indexOf(skill) + 1).count { !skills.isFound(home, branch, it) }
                )
            })
        },
        canTakeBack = canTakeBack, isBackTomorrow = !canTakeBack && skills.pointsSpent(home, craft) > 0
    )
}

/** Skills for cooking, gathering and gardening. */
@HiltViewModel
class CraftViewModel @Inject constructor(
    private val gameData: GameDataRepository,
    private val player: PlayerRepository,
    private val transactions: Transactions,
    private val testMode: TestMode
) : ViewModel() {
    val details: StateFlow<Map<Craft, CraftDetail>> = combine(player.observe(), ticking(A_MINUTE_MS)) { state, _ ->
        if (state == null) emptyMap() else Craft.entries.associateWith { craftDetail(gameData.homeSkills, it, state, gameData.cooking, testMode.today()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun addPoint(craft: Craft, skillId: String) {
        viewModelScope.launch {
            transactions.run {
                val level = player.get()?.let { levelOf(craft, it, gameData.cooking).level } ?: return@run
                player.changeHome { gameData.homeSkills.withPoint(it, craft, skillId, level) }
            }
        }
    }

    fun takeBack(craft: Craft) {
        viewModelScope.launch { transactions.run { player.changeHome { gameData.homeSkills.takenBack(it, craft, testMode.today()) } } }
    }
}
