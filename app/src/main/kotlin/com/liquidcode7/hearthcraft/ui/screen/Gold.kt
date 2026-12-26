package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.OnBrass

/** A coin and how much gold they have. It's at the top of the screens where gold is earned or spent. */
@Composable
fun Purse(gold: Int, modifier: Modifier = Modifier) {
    val amount = readable(gold.toFloat())
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = "$amount gold" },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(Modifier.size(18.dp)) {
            drawCircle(Brass)
            drawCircle(OnBrass, radius = size.minDimension * 0.34f, style = Stroke(1.5.dp.toPx()))   // the raised rim
        }
        Text(amount, style = MaterialTheme.typography.titleMedium, color = Brass)
    }
}
