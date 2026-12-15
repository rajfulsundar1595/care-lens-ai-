package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CareLensLightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = OnTealContainer,
    secondary = SkyBlueSecondary,
    onSecondary = Color.White,
    secondaryContainer = SkyBlueSoft,
    onSecondaryContainer = OnSkyBlueContainer,
    tertiary = IndigoTertiary,
    onTertiary = Color.White,
    tertiaryContainer = IndigoSoft,
    onTertiaryContainer = OnIndigoContainer,
    background = ClinicalBackground,
    onBackground = TextPrimary,
    surface = ClinicalWhite,
    onSurface = TextPrimary,
    surfaceVariant = ClinicalSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ClinicalWhite,
    surfaceContainerLow = Color(0xFFF8FBFE),
    surfaceContainer = Color(0xFFF1F7FB),
    surfaceContainerHigh = ClinicalSurfaceVariant,
    outline = ClinicalOutline,
    outlineVariant = ClinicalOutlineSubtle,
    error = EmergencyRed,
    onError = Color.White,
    errorContainer = EmergencyContainer,
    onErrorContainer = OnEmergencyContainer
)

private val CareLensDarkColorScheme = darkColorScheme(
    primary = TealDarkPrimary,
    onPrimary = Color(0xFF003733),
    primaryContainer = Color(0xFF004F4A),
    onPrimaryContainer = Color(0xFF99F6E4),
    secondary = SkyBlueDarkSecondary,
    onSecondary = Color(0xFF003549),
    secondaryContainer = Color(0xFF004D68),
    onSecondaryContainer = Color(0xFFE0F2FE),
    background = DarkBackground,
    onBackground = Color(0xFFE2E8F0),
    surface = DarkSurface,
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val CareLensShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CareLensTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CareLensDarkColorScheme else CareLensLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CareLensTypography,
        shapes = CareLensShapes,
        content = content
    )
}
