package com.liquidcode7.hearthcraft.ui.screen

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.data.model.Gear
import com.liquidcode7.hearthcraft.data.model.GearRules
import com.liquidcode7.hearthcraft.data.model.GearSlot
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.outfitOf
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Door
import com.liquidcode7.hearthcraft.ui.theme.DoorLine
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import com.liquidcode7.hearthcraft.ui.viewmodel.setWords
import com.liquidcode7.hearthcraft.ui.viewmodel.wordsFor

private val SLOT = 72.dp

/** Everything the forge has made, and how to put it on. */
internal class Wardrobe(val rules: GearRules, val gear: List<Gear>, val nameOf: (memberId: String) -> String, val onWear: (memberId: String, gearId: Int) -> Unit, val onTakeOff: (memberId: String, GearSlot) -> Unit) {
    fun made(slot: GearSlot): List<Gear> = gear.filter { rules.pattern(it.pattern)?.slot == slot }.sortedByDescending { it.grade }
}

/** Their picture, with what they wear on either side of it. The places for gear aren't there until the first piece is made. */
@Composable
internal fun WhatTheyWear(member: BandMemberWithState, wardrobe: Wardrobe, onRelic: () -> Unit) {
    var picking by rememberSaveable(member.memberId) { mutableStateOf<GearSlot?>(null) }
    val relic = member.wonRelics.find { it.id == member.relicId }
    val hasGear = wardrobe.gear.isNotEmpty()
    fun worn(slot: GearSlot) = member.worn.find { wardrobe.rules.pattern(it.pattern)?.slot == slot }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
        if (hasGear) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GearSlot.entries.forEach { slot -> GearPlace(slot, worn(slot)) { picking = slot } }
        }
        val scene = ImageBitmap.imageResource(portraitOf(member))
        Image(
            scene, contentDescription = member.name, filterQuality = FilterQuality.None,
            modifier = Modifier.width(if (hasGear) 164.dp else 190.dp).aspectRatio(scene.width.toFloat() / scene.height).clip(RoundedCornerShape(12.dp)).border(1.dp, DoorLine, RoundedCornerShape(12.dp))
        )
        if (relic != null) Place("Relic", isFilled = true, onClick = onRelic) { RelicPicture(relic, Modifier.size(SLOT - 12.dp), light = 0f, edge = 0.dp) }
    }
    if (member.worn.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        member.worn.sortedBy { wardrobe.rules.pattern(it.pattern)?.slot }.forEach { piece -> wardrobe.rules.pattern(piece.pattern)?.let { pattern -> wardrobe.rules.wordsFor(pattern, Grade.fromOrdinal(piece.grade)).forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = Sage) } } }
        wardrobe.rules.setWords(wardrobe.rules.outfitOf(member.worn))?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = Good) }
    }
    picking?.let { slot -> GearPicker(member, slot, worn(slot), wardrobe, onClose = { picking = null }) }
}

private fun nameOf(slot: GearSlot) = if (slot == GearSlot.ARMOR) "Armor" else "Cloak"

@Composable
private fun GearPlace(slot: GearSlot, worn: Gear?, onClick: () -> Unit) = Place(worn?.let { Grade.fromOrdinal(it.grade).displayName } ?: nameOf(slot), isFilled = worn != null, onClick) {
    if (worn != null) GearPicture(worn.pattern, SLOT - 12.dp) else Text("+", style = MaterialTheme.typography.headlineMedium, color = Brass)
}

@Composable
private fun Place(words: String, isFilled: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    val shape = RoundedCornerShape(12.dp)
    Box(Modifier.size(SLOT).clip(shape).background(Door).border(1.dp, if (isFilled) Brass else DoorLine, shape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { content() }
    Text(words, style = MaterialTheme.typography.labelSmall, color = Sage, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun GearPicker(member: BandMemberWithState, slot: GearSlot, worn: Gear?, wardrobe: Wardrobe, onClose: () -> Unit) {
    val made = wardrobe.made(slot)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (slot == GearSlot.ARMOR) "Armor" else "Cloaks") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (made.isEmpty()) Text("You haven't made any yet.", style = MaterialTheme.typography.bodyMedium)
                made.forEach { piece ->
                    val pattern = wardrobe.rules.pattern(piece.pattern) ?: return@forEach
                    val grade = Grade.fromOrdinal(piece.grade)
                    Tile(isMarked = piece == worn, onClick = { wardrobe.onWear(member.memberId, piece.id); onClose() }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GearPicture(piece.pattern, 44.dp)
                            Column(Modifier.weight(1f)) {
                                Text("${grade.displayName} ${pattern.name}", style = MaterialTheme.typography.titleSmall, color = Milk)
                                wardrobe.rules.wordsFor(pattern, grade).forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = Sage) }
                                if (piece.wearer.isNotEmpty() && piece != worn) Text("${wardrobe.nameOf(piece.wearer)} is wearing it", style = MaterialTheme.typography.labelMedium, color = Brass)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        dismissButton = { if (worn != null) TextButton(onClick = { wardrobe.onTakeOff(member.memberId, slot); onClose() }) { Text("Take it off") } }
    )
}

@DrawableRes
private fun portraitOf(member: BandMemberWithState): Int = when (member.role.lowercase()) {
    "captain" -> R.drawable.person_aldric
    "warden"  -> R.drawable.person_borin
    "keeper"  -> R.drawable.person_cael
    else      -> if (member.fighterBuild == "melee") R.drawable.person_melee_fighter else R.drawable.person_mira
}
