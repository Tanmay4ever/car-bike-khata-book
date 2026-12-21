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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CabSemanticColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val navyHero: Color,
    val navyHeroSecondary: Color,
    val fuelAccent: Color,
    val tollAccent: Color,
    val driverAccent: Color,
    val maintenanceAccent: Color,
    val otherAccent: Color
)

private val LightSemanticColors = CabSemanticColors(
    income = IncomeGreen,
    incomeContainer = IncomeGreenContainer,
    expense = ExpenseRed,
    expenseContainer = ExpenseRedContainer,
    navyHero = NavyPrimary,
    navyHeroSecondary = NavySecondary,
    fuelAccent = FuelAmber,
    tollAccent = TollIndigo,
    driverAccent = DriverCyan,
    maintenanceAccent = MaintenanceViolet,
    otherAccent = OtherSlate
)

private val DarkSemanticColors = CabSemanticColors(
    income = IncomeGreenDark,
    incomeContainer = IncomeGreenContainerDark,
    expense = ExpenseRedDark,
    expenseContainer = ExpenseRedContainerDark,
    navyHero = Color(0xFF132550),
    navyHeroSecondary = Color(0xFF1D3873),
    fuelAccent = Color(0xFFFBBF24),
    tollAccent = Color(0xFF818CF8),
    driverAccent = Color(0xFF22D3EE),
    maintenanceAccent = Color(0xFFA78BFA),
    otherAccent = Color(0xFF94A3B8)
)

val LocalCabSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val DarkColorScheme = darkColorScheme(
    primary = DarkNavyPrimary,
    onPrimary = DarkNavyOnPrimary,
    primaryContainer = DarkNavyContainer,
    onPrimaryContainer = DarkNavyOnContainer,
    secondary = IncomeGreenDark,
    onSecondary = Color(0xFF032116),
    secondaryContainer = IncomeGreenContainerDark,
    onSecondaryContainer = IncomeGreenDark,
    tertiary = ExpenseRedDark,
    background = DarkCanvasBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = ExpenseRedDark,
    errorContainer = ExpenseRedContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyContainer,
    onPrimaryContainer = NavyOnContainer,
    secondary = IncomeGreen,
    onSecondary = Color.White,
    secondaryContainer = IncomeGreenContainer,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = ExpenseRed,
    background = CanvasBackground,
    onBackground = InkPrimary,
    surface = WhiteSurface,
    onSurface = InkPrimary,
    surfaceVariant = SubtleSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = OutlineLight,
    outlineVariant = Color(0xFFE2E8F0),
    error = ExpenseRed,
    errorContainer = ExpenseRedContainer
)

val CabShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CabLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalCabSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = CabShapes,
            content = content
        )
    }
}
