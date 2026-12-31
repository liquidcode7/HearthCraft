package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.LONGEST_RELIC_NAME
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Night
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private const val DARK_MS = 900L            // long enough to wonder
private const val DAWN_MS = 2600            // how long the light takes to come up
private const val TURN_MS = 60_000          // once around for the rays
private val PICTURE = 240.dp
private val BIG_PICTURE = 300.dp

/** The relics made for one person: what each looks like, what it does, its name, and whether they carry it. [all] is every one there is, found or not. */
@Composable
internal fun RelicPage(member: BandMemberWithState, all: List<Relic>, onCarry: (relicId: String?) -> Unit, onName: (relicId: String, typed: String) -> Unit, modifier: Modifier) {
    var shownId by rememberSaveable(member.memberId) { mutableStateOf<String?>(null) }
    val won = member.wonRelics
    val relic = won.find { it.id == shownId } ?: won.find { it.id == member.relicId } ?: won.firstOrNull()
    val made = all.find { it.id == relic?.id }
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (relic == null || made == null) {
            Text(all.firstOrNull()?.lookFor.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = Sage, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 24.dp))
            return@Column
        }
        if (won.size > 1) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            won.forEach { one -> FilterChip(selected = one.id == relic.id, onClick = { shownId = one.id }, label = { Text(one.name) }) }
        }
        var isNaming by rememberSaveable(relic.id) { mutableStateOf(false) }
        val isNamed = relic.name != made.name
        val isCarried = member.relicId == relic.id
        RelicPicture(relic, Modifier.widthIn(max = PICTURE), light = if (isCarried) 0.7f else 0.15f, turn = turning())
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(relic.name, style = MaterialTheme.typography.headlineSmall, color = Brass, textAlign = TextAlign.Center)
            if (isNamed) Text(made.name, style = MaterialTheme.typography.labelMedium, color = Sage)
            TextButton(onClick = { isNaming = true }) { Text(if (isNamed) "Change its name" else "Give it a name") }
        }
        Text(made.text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        Tile {
            WhatItDoes("Against ${made.foe}", "${harderPct(made)}% harder")
            WhatItDoes("Against anyone else", "The same as usual")
        }
        val name = firstName(member.name)
        if (isCarried) OutlinedButton(onClick = { onCarry(null) }, modifier = Modifier.fillMaxWidth()) { Text("$name is carrying it. Leave it at home") }
        else Button(onClick = { onCarry(relic.id) }, modifier = Modifier.fillMaxWidth()) { Text("$name carries it") }
        if (isNaming) NameDialog(if (isNamed) relic.name else "", made.name, onDone = { typed -> onName(relic.id, typed); isNaming = false }, onClose = { isNaming = false })
    }
}

internal fun harderPct(relic: Relic): Int = ((relic.baneDamage - 1f) * 100).roundToInt()

@Composable
private fun WhatItDoes(against: String, words: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(against, style = MaterialTheme.typography.bodyMedium, color = Sage, modifier = Modifier.weight(1f))
        Text(words, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun NameDialog(now: String, madeAs: String, onDone: (String) -> Unit, onClose: () -> Unit) {
    var typed by rememberSaveable { mutableStateOf(now) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("What do they call it?") },
        text = { NameField(typed, madeAs, onType = { typed = it }) },
        confirmButton = { TextButton(onClick = { onDone(typed) }) { Text("Name it") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Not now") } }
    )
}

/** Left empty, it keeps the name it was made with. */
@Composable
private fun NameField(typed: String, madeAs: String, onType: (String) -> Unit) = OutlinedTextField(
    value = typed, onValueChange = { onType(it.take(LONGEST_RELIC_NAME)) }, singleLine = true, placeholder = { Text(madeAs) }, label = { Text("Its name") },
    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words), modifier = Modifier.fillMaxWidth()
)

/** The moment it's found. It's dark, then the light comes up on it, and then they can name it. */
@Composable
internal fun RelicReveal(relic: Relic, bearer: String?, onDone: (name: String) -> Unit) {
    val dawn = remember(relic.id) { Animatable(0f) }
    var isLit by rememberSaveable(relic.id) { mutableStateOf(false) }
    var name by rememberSaveable(relic.id) { mutableStateOf("") }
    val touch = LocalHapticFeedback.current
    LaunchedEffect(relic.id) {
        if (isLit) { dawn.snapTo(1f); return@LaunchedEffect }
        delay(DARK_MS)
        touch.performHapticFeedback(HapticFeedbackType.LongPress)
        dawn.animateTo(1f, tween(DAWN_MS))
        isLit = true
    }
    // Back can't skip it by accident before they've seen it.
    BackHandler { if (isLit) onDone(name) }
    Column(
        modifier = Modifier.fillMaxSize().background(Night).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = SCREEN_EDGE, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(relic.found, style = MaterialTheme.typography.titleLarge, color = Milk, textAlign = TextAlign.Center)
        RelicPicture(relic, Modifier.widthIn(max = BIG_PICTURE).alpha(dawn.value).scale(0.8f + 0.2f * dawn.value), light = dawn.value, turn = turning())
        AnimatedVisibility(isLit, enter = fadeIn(tween(700))) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(name.ifBlank { relic.name }, style = MaterialTheme.typography.displaySmall, color = Brass, textAlign = TextAlign.Center)
                Text(relic.text, style = MaterialTheme.typography.bodyLarge, color = Milk, textAlign = TextAlign.Center)
                Text("Against ${relic.foe}, ${harderPct(relic)}% harder", style = MaterialTheme.typography.labelLarge, color = Brass)
                NameField(name, relic.name, onType = { name = it })
                Button(onClick = { onDone(name) }, modifier = Modifier.fillMaxWidth()) { Text(if (bearer == null) "Take it home" else "$bearer takes it up") }
            }
        }
    }
}

/** How far around the rays have gone, in degrees. */
@Composable
private fun turning(): Float {
    val turn by rememberInfiniteTransition(label = "light").animateFloat(0f, 360f, infiniteRepeatable(tween(TURN_MS, easing = LinearEasing)), label = "turn")
    return turn
}
