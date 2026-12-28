package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val MyCatColorScheme = darkColorScheme(
    primary = ImperialGold,
    onPrimary = DarkBronzeOnGold,
    primaryContainer = BurnishedGold,
    onPrimaryContainer = PurePearl,
    secondary = OrchidGlow,
    onSecondary = VelvetMidnight,
    secondaryContainer = DeepRoyalPurple,
    onSecondaryContainer = LavenderMist,
    tertiary = GiftRose,
    onTertiary = VelvetMidnight,
    tertiaryContainer = ElevatedVioletCard,
    onTertiaryContainer = ChampagneGold,
    background = VelvetMidnight,
    onBackground = PurePearl,
    surface = RoyalAmethystSurface,
    onSurface = PurePearl,
    surfaceVariant = DeepPlumContainer,
    onSurfaceVariant = MutedLilac,
    surfaceContainerLowest = VelvetMidnight,
    surfaceContainerLow = RoyalAmethystSurface,
    surfaceContainer = DeepPlumContainer,
    surfaceContainerHigh = ElevatedVioletCard,
    surfaceContainerHighest = SoftVioletOutline,
    outline = SoftVioletOutline,
    outlineVariant = DeepPlumContainer,
    error = MutedCrimson,
    onError = VelvetMidnight,
)

private val MyCatShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MyCatTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = MyCatColorScheme,
            typography = MyCatTypography,
            shapes = MyCatShapes,
            content = content,
        )
    }
}
