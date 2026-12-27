package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class FinancialColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val cardBorder: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color
)

private val LightFinancialColors = FinancialColors(
    income = IncomeGreenLight,
    incomeContainer = IncomeGreenContainerLight,
    expense = ExpenseRedLight,
    expenseContainer = ExpenseRedContainerLight,
    warning = WarningAmberLight,
    warningContainer = WarningAmberContainerLight,
    info = InfoBlueLight,
    infoContainer = InfoBlueContainerLight,
    cardBorder = LightOutlineVariant,
    heroGradientStart = Emerald800,
    heroGradientEnd = Color(0xFF0F766E)
)

private val DarkFinancialColors = FinancialColors(
    income = IncomeGreenDark,
    incomeContainer = IncomeGreenContainerDark,
    expense = ExpenseRedDark,
    expenseContainer = ExpenseRedContainerDark,
    warning = WarningAmberDark,
    warningContainer = WarningAmberContainerDark,
    info = InfoBlueDark,
    infoContainer = InfoBlueContainerDark,
    cardBorder = DarkOutlineVariant,
    heroGradientStart = Emerald900,
    heroGradientEnd = Color(0xFF115E59)
)

val LocalFinancialColors = staticCompositionLocalOf { LightFinancialColors }

private val LightColorScheme = lightColorScheme(
    primary = Emerald600,
    onPrimary = Color.White,
    primaryContainer = Emerald100,
    onPrimaryContainer = Emerald900,
    secondary = InfoBlueLight,
    onSecondary = Color.White,
    secondaryContainer = InfoBlueContainerLight,
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = WarningAmberLight,
    onTertiary = Color.White,
    tertiaryContainer = WarningAmberContainerLight,
    onTertiaryContainer = Color(0xFF78350F),
    error = ExpenseRedLight,
    onError = Color.White,
    errorContainer = ExpenseRedContainerLight,
    onErrorContainer = Color(0xFF7F1D1D),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightOutlineVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = Emerald500,
    onPrimary = Color(0xFF022C22),
    primaryContainer = Emerald900,
    onPrimaryContainer = Emerald100,
    secondary = InfoBlueDark,
    onSecondary = Color(0xFF172554),
    secondaryContainer = InfoBlueContainerDark,
    onSecondaryContainer = Color(0xFFBFDBFE),
    tertiary = WarningAmberDark,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = WarningAmberContainerDark,
    onTertiaryContainer = Color(0xFFFDE68A),
    error = ExpenseRedDark,
    onError = Color(0xFF450A0A),
    errorContainer = ExpenseRedContainerDark,
    onErrorContainer = Color(0xFFFECACA),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF080D15),
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkOutlineVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

@Composable
fun PennyTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val financialColors = if (darkTheme) DarkFinancialColors else LightFinancialColors

    CompositionLocalProvider(LocalFinancialColors provides financialColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PennyTrackTypography,
            shapes = PennyTrackShapes,
            content = content
        )
    }
}

object PennyTrackColors {
    val semantic: FinancialColors
        @Composable get() = LocalFinancialColors.current
}
