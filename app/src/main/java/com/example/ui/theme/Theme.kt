package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val PilltombasColorScheme = darkColorScheme(
    primary = ImperialGold,
    onPrimary = PureBlack,
    primaryContainer = MutedGoldTint,
    onPrimaryContainer = ChampagneGold,
    secondary = ChampagneGold,
    onSecondary = PureBlack,
    secondaryContainer = DeepBronzeGold,
    onSecondaryContainer = ChampagneGold,
    tertiary = BurnishedGold,
    onTertiary = PureBlack,
    tertiaryContainer = ObsidianCardElevated,
    onTertiaryContainer = IvoryText,
    background = PureBlack,
    onBackground = IvoryText,
    surface = PureBlack,
    onSurface = IvoryText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = WarmSilverText,
    surfaceContainerLowest = PureBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    surfaceContainerHighest = ObsidianCardElevated,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = CrimsonSkip,
    onError = PureBlack,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonSkip
)

val PilltombasShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PilltombasTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = PilltombasColorScheme,
        typography = PilltombasTypography,
        shapes = PilltombasShapes,
        content = content
    )
}
