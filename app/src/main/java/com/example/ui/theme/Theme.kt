package com.example.ui.theme

import android.app.Activity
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

private val EthicalDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color(0xFF041322),
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = CyberViolet,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = VioletContainer,
    onSecondaryContainer = Color(0xFFDDD6FE),
    tertiary = VerifiedEmerald,
    onTertiary = Color(0xFF022019),
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = AbyssNavy,
    onBackground = TextPrimary,
    surface = MidnightSlate,
    onSurface = TextPrimary,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = AbyssNavy,
    surfaceContainerLow = DeepNavy,
    surfaceContainer = MidnightSlate,
    surfaceContainerHigh = SlateSurface,
    surfaceContainerHighest = ElevatedSlate,
    outline = BorderNavy,
    outlineVariant = Color(0xFF1A2540),
    error = SeverityCritical,
    onError = Color(0xFFFFFFFF),
    errorContainer = SeverityCriticalBg,
    onErrorContainer = Color(0xFFFECACA)
)

private val EthicalLightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = CyberViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = VerifiedEmerald,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF065F46),
    background = LightBg,
    onBackground = LightOnBg,
    surface = LightSurface,
    onSurface = LightOnBg,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnMuted,
    outline = Color(0xFFCBD5E1),
    error = SeverityCritical,
    onError = Color.White
)

val EthicalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EthicalSecurityTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EthicalDarkColorScheme else EthicalLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = EthicalShapes,
        content = content
    )
}
