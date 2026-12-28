package com.liquidcode7.hearthcraft.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

internal val DoorColors = darkColorScheme(
    primary = Brass,
    onPrimary = OnBrass,
    primaryContainer = DoorRaised,
    onPrimaryContainer = Milk,
    secondary = Sage,
    onSecondary = Door,
    secondaryContainer = Milk,      // a chosen chip
    onSecondaryContainer = Door,
    tertiary = Sage,
    onTertiary = Door,
    background = Door,
    onBackground = Milk,
    surface = Door,
    onSurface = Milk,
    surfaceVariant = DoorRaised,
    onSurfaceVariant = Sage,
    surfaceContainerLowest = Door,
    surfaceContainerLow = Door,
    surfaceContainer = Door,
    surfaceContainerHigh = DoorRaised,      // dialogs
    surfaceContainerHighest = DoorRaised,
    outline = DoorLine,
    outlineVariant = DoorLine,
    error = Danger,
    onError = Night
)

/** The game has one look, whatever the phone is set to. Only the barrows change the [colors]. */
@Composable
fun HearthCraftTheme(colors: ColorScheme = DoorColors, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = Typography, content = content)
}
