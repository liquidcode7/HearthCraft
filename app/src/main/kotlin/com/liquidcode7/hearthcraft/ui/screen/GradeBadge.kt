package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.OnBrass

/** Compact inline badge showing a Grade name. Color-coded Crude→Pristine. */
@Composable
fun GradeBadge(grade: Int, modifier: Modifier = Modifier) {
    val g = Grade.fromOrdinal(grade)
    val (background, words) = when (g) {
        Grade.CRUDE    -> Color(0xFF5D7068) to Milk
        Grade.COMMON   -> Color(0xFF3F8A4B) to Milk
        Grade.FINE     -> Color(0xFF2F719C) to Milk
        Grade.SUPERB   -> Color(0xFF8549A0) to Milk
        Grade.PRISTINE -> Brass to OnBrass
    }
    Text(
        text = g.displayName,
        style = MaterialTheme.typography.labelSmall,
        color = words,
        modifier = modifier
            .background(background, RoundedCornerShape(4.dp))
            .padding(horizontal = 7.dp, vertical = 1.dp)
    )
}
