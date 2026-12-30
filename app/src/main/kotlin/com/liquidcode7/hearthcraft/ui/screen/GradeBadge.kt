package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.ui.theme.GradePristine
import com.liquidcode7.hearthcraft.ui.theme.GradeSuperb
import com.liquidcode7.hearthcraft.ui.theme.GradeFine
import com.liquidcode7.hearthcraft.ui.theme.GradeCommon
import com.liquidcode7.hearthcraft.ui.theme.GradeCrude
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.ui.theme.Milk

/** Compact inline badge showing a Grade name. Color-coded Crude→Pristine. */
@Composable
fun GradeBadge(grade: Int, modifier: Modifier = Modifier) {
    val g = Grade.fromOrdinal(grade)
    val background = when (g) {
        Grade.CRUDE    -> GradeCrude
        Grade.COMMON   -> GradeCommon
        Grade.FINE     -> GradeFine
        Grade.SUPERB   -> GradeSuperb
        Grade.PRISTINE -> GradePristine
    }
    Text(
        text = g.displayName,
        style = MaterialTheme.typography.labelSmall,
        color = Milk,
        modifier = modifier
            .background(background, RoundedCornerShape(4.dp))
            .padding(horizontal = 7.dp, vertical = 1.dp)
    )
}
