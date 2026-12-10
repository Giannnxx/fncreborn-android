package io.github.fncreborn.android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FncDarkColorScheme = darkColorScheme(
    primary = GloveCrimson,
    onPrimary = TapeCream,
    primaryContainer = GloveCrimsonDark,
    onPrimaryContainer = TapeCream,
    secondary = BeltGold,
    onSecondary = RingBackground,
    secondaryContainer = RingSurfaceElevated,
    onSecondaryContainer = BeltGold,
    tertiary = BeltGoldMuted,
    background = RingBackground,
    onBackground = TapeCream,
    surface = RingSurface,
    onSurface = TapeCream,
    surfaceVariant = RingSurfaceFocused,
    onSurfaceVariant = MutedStone,
    outline = RingBorder,
    outlineVariant = BeltGold
)

private val FncShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun FncRebornTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FncDarkColorScheme,
        typography = FncTypography,
        shapes = FncShapes,
        content = content
    )
}
