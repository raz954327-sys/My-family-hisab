package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = GoldSecondary,
    onSecondary = OnGoldSecondary,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = TealTertiary,
    onTertiary = OnTealTertiary,
    tertiaryContainer = TealContainer,
    onTertiaryContainer = OnTealContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ExpenseRed,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = OnDarkEmeraldPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = OnDarkEmeraldContainer,
    secondary = DarkGoldSecondary,
    onSecondary = OnDarkGoldSecondary,
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = OnDarkGoldContainer,
    tertiary = DarkTealTertiary,
    onTertiary = OnDarkTealTertiary,
    tertiaryContainer = DarkTealContainer,
    onTertiaryContainer = OnDarkTealContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ExpenseRedDark,
    onError = Color(0xFF3E0A06),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

data class HisabColors(
    val income: Color,
    val expense: Color,
    val savings: Color,
    val receivable: Color,
    val payable: Color,
    val isDark: Boolean,
)

val LocalHisabColors = staticCompositionLocalOf {
    HisabColors(
        income = IncomeGreen,
        expense = ExpenseRed,
        savings = SavingsCyan,
        receivable = ReceivableBlue,
        payable = PayableAmber,
        isDark = false,
    )
}

@Composable
fun FamilyHisabTheme(
    themeMode: String = "SYSTEM",
    languageCode: String = "hi",
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val hisabColors = if (darkTheme) {
        HisabColors(
            income = IncomeGreenDark,
            expense = ExpenseRedDark,
            savings = SavingsCyanDark,
            receivable = ReceivableBlueDark,
            payable = PayableAmberDark,
            isDark = true,
        )
    } else {
        HisabColors(
            income = IncomeGreen,
            expense = ExpenseRed,
            savings = SavingsCyan,
            receivable = ReceivableBlue,
            payable = PayableAmber,
            isDark = false,
        )
    }
    val typography = buildAppTypography(fontFamilyForLanguage(languageCode))

    CompositionLocalProvider(LocalHisabColors provides hisabColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
            content = content,
        )
    }
}
