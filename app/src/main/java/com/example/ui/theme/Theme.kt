package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val CreatorLightColorScheme = lightColorScheme(
    primary = SaffronCoral,
    onPrimary = Color.White,
    primaryContainer = SaffronCoralContainer,
    onPrimaryContainer = Color(0xFF3E0A00),
    secondary = DeepIndigo,
    onSecondary = Color.White,
    secondaryContainer = IndigoContainer,
    onSecondaryContainer = DeepIndigo,
    tertiary = MarigoldGold,
    onTertiary = Color.White,
    tertiaryContainer = MarigoldContainer,
    onTertiaryContainer = Color(0xFF3A2300),
    background = WarmCanvasLight,
    onBackground = OnLightPrimary,
    surface = CardSurfaceLight,
    onSurface = OnLightPrimary,
    surfaceVariant = SoftSurfaceLight,
    onSurfaceVariant = OnLightSecondary,
    surfaceContainerLow = CardSurfaceLight,
    surfaceContainer = SoftSurfaceLight,
    surfaceContainerHigh = Color(0xFFEAE1D9),
    outline = OutlineLight,
    outlineVariant = Color(0xFFECE4DC),
    error = ErrorCrimson,
    onError = Color.White
)

private val CreatorDarkColorScheme = darkColorScheme(
    primary = SaffronCoralLight,
    onPrimary = Color(0xFF470B00),
    primaryContainer = Color(0xFF7D230E),
    onPrimaryContainer = SaffronCoralContainer,
    secondary = Color(0xFFB5BCFF),
    onSecondary = DeepIndigo,
    secondaryContainer = IndigoMid,
    onSecondaryContainer = IndigoContainer,
    tertiary = Color(0xFFFFCA68),
    onTertiary = Color(0xFF3A2300),
    tertiaryContainer = Color(0xFF5D3C00),
    onTertiaryContainer = MarigoldContainer,
    background = ObsidianCanvasDark,
    onBackground = OnDarkPrimary,
    surface = CardSurfaceDark,
    onSurface = OnDarkPrimary,
    surfaceVariant = SoftSurfaceDark,
    onSurfaceVariant = OnDarkSecondary,
    surfaceContainerLow = CardSurfaceDark,
    surfaceContainer = SoftSurfaceDark,
    surfaceContainerHigh = Color(0xFF2B315E),
    outline = OutlineDark,
    outlineVariant = Color(0xFF262C52),
    error = ErrorCrimsonLight,
    onError = Color(0xFF690005)
)

val CreatorShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun CreatorKhojTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CreatorDarkColorScheme else CreatorLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CreatorKhojTypography,
        shapes = CreatorShapes,
        content = content
    )
}
