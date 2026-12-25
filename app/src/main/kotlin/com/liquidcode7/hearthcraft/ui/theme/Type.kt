package com.liquidcode7.hearthcraft.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.liquidcode7.hearthcraft.R

private val Alegreya = FontFamily(Font(R.font.alegreya_semibold, FontWeight.SemiBold))
private val AlegreyaSans = FontFamily(
    Font(R.font.alegreya_sans_regular, FontWeight.Normal),
    Font(R.font.alegreya_sans_medium, FontWeight.Medium),
    Font(R.font.alegreya_sans_bold, FontWeight.Bold)
)

// Even-width figures, so numbers don't wobble as they count up.
private const val STEADY_NUMBERS = "lnum, tnum"

/** Names and headings. */
private fun heading(size: Int) = TextStyle(
    fontFamily = Alegreya, fontWeight = FontWeight.SemiBold,
    fontSize = size.sp, lineHeight = (size * 1.15f).sp, fontFeatureSettings = STEADY_NUMBERS
)

/** Everything else. */
private fun plain(size: Float, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = AlegreyaSans, fontWeight = weight,
    fontSize = size.sp, lineHeight = (size * 1.28f).sp, fontFeatureSettings = STEADY_NUMBERS
)

val Typography = Typography(
    displaySmall = heading(40),
    headlineLarge = heading(38),
    headlineMedium = heading(31),
    headlineSmall = heading(27),
    titleLarge = heading(27),
    titleMedium = heading(22),
    titleSmall = heading(20),
    bodyLarge = plain(18f),
    bodyMedium = plain(17f),
    bodySmall = plain(16f),
    labelLarge = plain(17f, FontWeight.Bold),
    labelMedium = plain(16f, FontWeight.Medium),
    labelSmall = plain(15f)
)
