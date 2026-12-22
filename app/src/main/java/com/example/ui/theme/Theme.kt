package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FireflyLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = Color(0xFF1E5B4C),
    onSecondary = Color.White,
    secondaryContainer = SurfaceVariantSoft,
    onSecondaryContainer = SlateInk,
    tertiary = FireflyAmber,
    onTertiary = Color.White,
    tertiaryContainer = FireflyAmberContainer,
    onTertiaryContainer = OnFireflyAmberContainer,
    background = SurfaceBackground,
    onBackground = SlateInk,
    surface = SurfaceCard,
    onSurface = SlateInk,
    surfaceVariant = SurfaceVariantSoft,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLowest = SurfaceCard,
    surfaceContainerLow = Color(0xFFF9FBFA),
    surfaceContainer = Color(0xFFF1F5F3),
    surfaceContainerHigh = Color(0xFFE9EFEC),
    outline = Color(0xFFCBD5E1),
    outlineVariant = OutlineSubtle,
    error = ExpenseCoral,
    onError = Color.White,
    errorContainer = ExpenseCoralSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

val FireflyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FireflyBrasilTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FireflyLightColorScheme,
        typography = FireflyTypography,
        shapes = FireflyShapes,
        content = content
    )
}
