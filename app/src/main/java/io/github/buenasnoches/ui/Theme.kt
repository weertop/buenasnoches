package io.github.buenasnoches.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

// A room at night lit by a bedside lamp.
val Night = Color(0xFF1D1A38)    // background
val Velvet = Color(0xFF2B2752)   // cards
val Velvet2 = Color(0xFF3A3468)  // dial track, inactive controls
val Lamp = Color(0xFFF4B860)     // the one warm accent: dial, primary button
val Moon = Color(0xFFEDE6D6)     // main text
val Mist = Color(0xFFA29BCB)     // secondary text
val Rose = Color(0xFFE8909E)     // stop / delete

// The tablet's own font: familiar, and plain zeros for the big numbers.
val Atkinson = FontFamily.Default

private fun TextStyle.a() = copy(fontFamily = Atkinson)

private val base = Typography()
private val AppTypography = Typography(
    displayLarge = base.displayLarge.a().copy(fontWeight = FontWeight.Bold),
    displayMedium = base.displayMedium.a().copy(fontWeight = FontWeight.Bold),
    displaySmall = base.displaySmall.a().copy(fontWeight = FontWeight.Bold),
    headlineLarge = base.headlineLarge.a(),
    headlineMedium = base.headlineMedium.a().copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.a(),
    titleLarge = base.titleLarge.a(),
    titleMedium = base.titleMedium.a(),
    titleSmall = base.titleSmall.a(),
    bodyLarge = base.bodyLarge.a(),
    bodyMedium = base.bodyMedium.a(),
    bodySmall = base.bodySmall.a(),
    labelLarge = base.labelLarge.a(),
    labelMedium = base.labelMedium.a(),
    labelSmall = base.labelSmall.a(),
)

private val Colors = darkColorScheme(
    primary = Lamp,
    onPrimary = Night,
    primaryContainer = Lamp,
    onPrimaryContainer = Night,
    secondary = Mist,
    secondaryContainer = Velvet2,
    onSecondaryContainer = Moon,
    tertiary = Rose,
    background = Night,
    onBackground = Moon,
    surface = Velvet,
    onSurface = Moon,
    surfaceVariant = Velvet2,
    onSurfaceVariant = Mist,
    surfaceContainerHigh = Velvet,
    surfaceContainerHighest = Velvet2,
    outline = Mist,
    error = Rose,
)

@Composable
fun AppTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = Colors, typography = AppTypography, content = content)
