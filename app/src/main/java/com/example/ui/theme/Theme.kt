package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode

@Immutable
data class JuliusSemanticColors(
    val income: Color,
    val incomeSoft: Color,
    val expense: Color,
    val expenseSoft: Color,
    val transfer: Color,
    val transferSoft: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color
)

private val LightSemanticColors = JuliusSemanticColors(
    income = IncomeGreen,
    incomeSoft = IncomeGreenSoft,
    expense = ExpenseCoral,
    expenseSoft = ExpenseCoralSoft,
    transfer = TransferBlue,
    transferSoft = TransferBlueSoft,
    warning = FireflyAmber,
    warningContainer = FireflyAmberContainer,
    onWarningContainer = OnFireflyAmberContainer
)

private val DarkSemanticColors = JuliusSemanticColors(
    income = DarkIncomeGreen,
    incomeSoft = DarkIncomeGreenSoft,
    expense = DarkExpenseCoral,
    expenseSoft = DarkExpenseCoralSoft,
    transfer = DarkTransferBlue,
    transferSoft = DarkTransferBlueSoft,
    warning = FireflyAmberLight,
    warningContainer = DarkAmberContainer,
    onWarningContainer = DarkOnAmberContainer
)

val LocalJuliusColors = staticCompositionLocalOf { LightSemanticColors }
val LocalHideAmounts = compositionLocalOf { false }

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

private val FireflyDarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkOnEmerald,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkOnEmeraldContainer,
    secondary = Color(0xFF6EE7B7),
    onSecondary = DarkOnEmerald,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = FireflyAmberLight,
    onTertiary = Color(0xFF2B1902),
    tertiaryContainer = DarkAmberContainer,
    onTertiaryContainer = DarkOnAmberContainer,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = Color(0xFF090F0D),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = Color(0xFF172420),
    surfaceContainerHigh = Color(0xFF1E2F2A),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkExpenseCoral,
    onError = Color(0xFF450A0A),
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

val FireflyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun shouldUseDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun FireflyBrasilTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    hideAmounts: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = shouldUseDarkTheme(themeMode)
    val colorScheme = if (darkTheme) FireflyDarkColorScheme else FireflyLightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(
        LocalJuliusColors provides semanticColors,
        LocalHideAmounts provides hideAmounts
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FireflyTypography,
            shapes = FireflyShapes,
            content = content
        )
    }
}
