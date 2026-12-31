package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.Draught
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.Leaf
import com.liquidcode7.hearthcraft.data.model.Preparation
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState

private const val NORMAL_WEAPON = "Normal weapon"
private const val ALL_TAKEN = "The others have it all."

/** One thing to settle for someone besides their meal. [words] is what's settled now. Skills open as a [tree], and everything else as a list. */
internal data class Slot(val title: String, val words: String, val isFilled: Boolean, val choices: List<SlotChoice> = emptyList(), val tree: OpenTree? = null)
internal data class SlotChoice(val name: String, val text: String, val isPicked: Boolean, val isOpen: Boolean = true, val onPick: () -> Unit)

/** What the slots can be filled with, and what to do when one is. */
internal class SlotActions(
    val onSkill: (member: BandMemberWithState, skillId: String) -> Unit,
    val onPipe: (memberId: String, leafId: String?) -> Unit,
    val onDraught: (memberId: String, draughtId: String?) -> Unit,
    val onWeapon: (memberId: String, relicId: String?) -> Unit
)

/** Everything someone can take besides a meal. A slot isn't there until they have something to put in it. */
internal fun slotsFor(
    member: BandMemberWithState, home: Household, prepared: Preparation, draughts: List<Draught>, trees: SkillTrees, leaves: Map<Leaf, Int>, actions: SlotActions
): List<Slot> {
    val id = member.memberId
    return listOfNotNull(
        skillSlot(member, home, trees, actions),
        weaponSlot(member, actions),
        pipeSlot(id, member.role.lowercase(), prepared, leaves, actions),
        draughtSlot(id, home, draughts, prepared, actions)
    )
}

/** Not there until they have a point to spend. */
private fun skillSlot(member: BandMemberWithState, home: Household, trees: SkillTrees, actions: SlotActions): Slot? {
    val open = openTree(member, home, trees, actions.onSkill)?.takeIf { it.points > 0 } ?: return null
    return Slot("Skills", if (open.unspent > 0) "${open.unspent} to choose" else "${open.chosen.size} of ${open.points}", isFilled = open.chosen.isNotEmpty(), tree = open)
}

/** Not there until they've won a relic. From then on they carry one, unless the player picks their normal weapon. */
private fun weaponSlot(member: BandMemberWithState, actions: SlotActions): Slot? {
    if (member.wonRelics.isEmpty()) return null
    val carried = member.wonRelics.find { it.id == member.relicId }
    val normal = SlotChoice(NORMAL_WEAPON, "What they've always fought with.", isPicked = carried == null) { actions.onWeapon(member.memberId, null) }
    return Slot("Weapon", carried?.name ?: NORMAL_WEAPON, isFilled = carried != null, listOf(normal) + member.wonRelics.map { relic ->
        SlotChoice(relic.name, relic.text, isPicked = relic == carried) { actions.onWeapon(member.memberId, relic.id) }
    })
}

/** Someone's tree, even before they have a point for it. The same one opens from Missions and from the Company page. */
internal fun openTree(member: BandMemberWithState, home: Household, trees: SkillTrees, onSkill: (BandMemberWithState, String) -> Unit): OpenTree? {
    val tree = trees.of(member.role)?.knownTo(home.done) ?: return null
    return OpenTree(
        tree, home.skills[member.memberId].orEmpty(), points = trees.pointsAt(member.level),
        lastFromLevel = trees.lastFromLevel.takeUnless { trees.isLastOpenAt(member.level) }, isAtCampfire = home.trip != null,
        nextPointAt = trees.nextPointAfter(member.level), found = home.fightSkillsFound[member.memberId].orEmpty()
    ) { onSkill(member, it) }
}

private fun pipeSlot(id: String, role: String, prepared: Preparation, leaves: Map<Leaf, Int>, actions: SlotActions): Slot? {
    val offered = leaves.filterKeys { it.comfort?.suits(role, prepared.hasFireNext) == true }
        .mapValues { (leaf, pipefuls) -> pipefuls - prepared.pipes.count { (who, theirs) -> who != id && theirs == leaf } }
    if (offered.isEmpty()) return null
    val picked = prepared.pipes[id]
    return Slot("Pipe", picked?.name ?: "none", isFilled = picked != null, listOf(nothing(picked == null) { actions.onPipe(id, null) }) + offered.map { (leaf, left) ->
        SlotChoice("${leaf.name} ×$left", if (left > 0) leaf.text else ALL_TAKEN, isPicked = leaf == picked, isOpen = left > 0) { actions.onPipe(id, leaf.id) }
    })
}

/** Only before they leave home. It lasts until they're back. */
private fun draughtSlot(id: String, home: Household, all: List<Draught>, prepared: Preparation, actions: SlotActions): Slot? {
    val offered = all.filter { (home.brewed[it.id] ?: 0) > 0 }
    if (home.trip != null || offered.isEmpty()) return null
    val picked = offered.find { it.id == prepared.newDrinks[id] }
    return Slot("Draught", picked?.name ?: "none", isFilled = picked != null, listOf(nothing(picked == null) { actions.onDraught(id, null) }) + offered.map { draught ->
        val others = prepared.newDrinks.count { (who, theirs) -> who != id && theirs == draught.id }
        val left = home.brewed.getValue(draught.id) - others
        val text = if (left <= 0) ALL_TAKEN else draught.text
        SlotChoice("${draught.name} ×$left", text, isPicked = draught == picked, isOpen = left > 0) { actions.onDraught(id, draught.id) }
    })
}

private fun nothing(isPicked: Boolean, onPick: () -> Unit) = SlotChoice("Nothing", "", isPicked, onPick = onPick)
