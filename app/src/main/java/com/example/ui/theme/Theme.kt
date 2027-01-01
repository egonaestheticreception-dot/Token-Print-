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

data class TokenStatusColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val receiptPaper: Color,
    val receiptInk: Color,
    val receiptMuted: Color
)

private val LightStatusColors = TokenStatusColors(
    success = StatusSuccessLight,
    successContainer = StatusSuccessContainerLight,
    warning = StatusWarningLight,
    warningContainer = StatusWarningContainerLight,
    receiptPaper = ReceiptWhite,
    receiptInk = InkText,
    receiptMuted = InkTextMuted
)

private val DarkStatusColors = TokenStatusColors(
    success = StatusSuccessDark,
    successContainer = StatusSuccessContainerDark,
    warning = StatusWarningDark,
    warningContainer = StatusWarningContainerDark,
    receiptPaper = Color(0xFFFBF9F4),
    receiptInk = InkText,
    receiptMuted = Color(0xFF5A6270)
)

val LocalTokenStatusColors = staticCompositionLocalOf { LightStatusColors }

private val LightColorScheme = lightColorScheme(
    primary = ThermalOrange,
    onPrimary = Color.White,
    primaryContainer = ThermalOrangeContainerLight,
    onPrimaryContainer = ThermalOrangeOnContainerLight,
    secondary = InkNavy,
    onSecondary = Color.White,
    secondaryContainer = InkNavyContainerLight,
    onSecondaryContainer = InkNavyOnContainerLight,
    tertiary = InkNavyLight,
    onTertiary = Color.White,
    background = PaperIvoryBg,
    onBackground = InkText,
    surface = ReceiptWhite,
    onSurface = InkText,
    surfaceVariant = PaperCreamMid,
    onSurfaceVariant = InkTextMuted,
    surfaceContainerLowest = ReceiptWhite,
    surfaceContainerLow = PaperCreamLow,
    surfaceContainer = PaperIvoryBg,
    surfaceContainerHigh = PaperCreamMid,
    surfaceContainerHighest = PaperCreamHigh,
    outline = PaperBorder,
    outlineVariant = PaperCreamHigh,
    error = StatusErrorLight,
    onError = Color.White,
    errorContainer = StatusErrorContainerLight,
    onErrorContainer = StatusErrorDark
)

private val DarkColorScheme = darkColorScheme(
    primary = ThermalOrangeBright,
    onPrimary = Color(0xFF3A1300),
    primaryContainer = ThermalOrangeContainerDark,
    onPrimaryContainer = ThermalOrangeOnContainerDark,
    secondary = InkNavySoftDark,
    onSecondary = InkNavy,
    secondaryContainer = InkNavyContainerDark,
    onSecondaryContainer = InkNavyOnContainerDark,
    tertiary = InkNavySoftDark,
    onTertiary = InkNavy,
    background = CarbonBg,
    onBackground = CarbonText,
    surface = CarbonSurface,
    onSurface = CarbonText,
    surfaceVariant = CarbonSurfaceMid,
    onSurfaceVariant = CarbonTextMuted,
    surfaceContainerLowest = CarbonBg,
    surfaceContainerLow = CarbonSurfaceLow,
    surfaceContainer = CarbonSurface,
    surfaceContainerHigh = CarbonSurfaceMid,
    surfaceContainerHighest = CarbonSurfaceHigh,
    outline = CarbonBorder,
    outlineVariant = CarbonSurfaceMid,
    error = StatusErrorDark,
    onError = Color(0xFF690005),
    errorContainer = StatusErrorContainerDark,
    onErrorContainer = StatusErrorDark
)

val TokenPrinterShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TokenPrinterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val statusColors = if (darkTheme) DarkStatusColors else LightStatusColors

    CompositionLocalProvider(LocalTokenStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TokenPrinterTypography,
            shapes = TokenPrinterShapes,
            content = content
        )
    }
}
