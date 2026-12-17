package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AbyssalColorScheme = darkColorScheme(
    primary = AntiqueGold,
    onPrimary = AbyssNavy,
    primaryContainer = CharcoalElevated,
    onPrimaryContainer = Bone,
    secondary = ArcaneViolet,
    onSecondary = Bone,
    tertiary = HotMagenta,
    onTertiary = Bone,
    background = AbyssNavy,
    onBackground = Bone,
    surface = Charcoal,
    onSurface = Bone,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = BoneMuted,
    error = Crimson,
    onError = Bone,
    outline = AntiqueGoldDark,
)

private val AbyssalShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
)

@Composable
fun AbyssalGateTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AbyssalColorScheme,
        typography = AbyssalTypography,
        shapes = AbyssalShapes,
        content = content,
    )
}
