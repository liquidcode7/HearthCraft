package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.Passing
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Dread
import com.liquidcode7.hearthcraft.ui.theme.HealthGood

private const val DARKEST = 0.18f       // not enough to freeze anyone
private const val COMES_MS = 2_500
private const val STAYS_MS = 3_000
private const val GOES_MS = 4_000

/** Something that happened on the way home, with what it did to them: the end of every health bar goes black, and then it fades. */
@Composable
internal fun PassingPage(passing: Passing, company: List<String>, onDone: () -> Unit) {
    val dread = remember(passing) { Animatable(0f) }
    LaunchedEffect(passing) {
        dread.animateTo(DARKEST, tween(COMES_MS))
        dread.animateTo(0f, tween(GOES_MS, delayMillis = STAYS_MS))
    }
    FullPage(onClose = onDone, beside = { Text(passing.title, style = MaterialTheme.typography.titleLarge) }) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            company.forEach { name ->
                Box(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(8.dp)).background(HealthGood)) {
                    Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(dread.value).fillMaxHeight().background(Dread))
                    Text(firstName(name), style = MaterialTheme.typography.titleSmall, modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 10.dp))
                }
            }
            Text(passing.words, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp))
            Text(passing.opens, style = MaterialTheme.typography.titleSmall, color = Brass)
        }
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) { Text("Go on") }
    }
}
