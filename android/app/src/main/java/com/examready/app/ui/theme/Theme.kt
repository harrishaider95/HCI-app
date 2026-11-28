package com.examready.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

object ExamReadyColors {
    val Primary = Color(0xFF2055A5)
    val OnPrimary = Color(0xFFFFFFFF)
    val PrimaryContainer = Color(0xFFEAF1FF)
    val OnPrimaryContainer = Color(0xFF163D7A)

    val Background = Color(0xFFF5F7FB)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceVariant = Color(0xFFEEF2F8)
    val OnSurface = Color(0xFF202938)
    val OnSurfaceVariant = Color(0xFF687386)
    val OutlineVariant = Color(0xFFDDE3EE)

    val SuccessBg = Color(0xFFE9F7EF)
    val SuccessText = Color(0xFF1D6F42)
    val SuccessBorder = Color(0xFFA7E3C0)

    val WarningBg = Color(0xFFFFF4E5)
    val WarningText = Color(0xFF9A5B00)
    val WarningBorder = Color(0xFFF7D59C)

    val ErrorBg = Color(0xFFFDECEC)
    val ErrorText = Color(0xFFB42318)
    val ErrorBorder = Color(0xFFF5B7B1)
}

private val ExamReadyLightColorScheme = lightColorScheme(
    primary = ExamReadyColors.Primary,
    onPrimary = ExamReadyColors.OnPrimary,
    primaryContainer = ExamReadyColors.PrimaryContainer,
    onPrimaryContainer = ExamReadyColors.OnPrimaryContainer,
    secondary = Color(0xFF0F766E),
    onSecondary = Color.White,
    background = ExamReadyColors.Background,
    onBackground = ExamReadyColors.OnSurface,
    surface = ExamReadyColors.Surface,
    onSurface = ExamReadyColors.OnSurface,
    surfaceVariant = ExamReadyColors.SurfaceVariant,
    onSurfaceVariant = ExamReadyColors.OnSurfaceVariant,
    outlineVariant = ExamReadyColors.OutlineVariant,
    error = ExamReadyColors.ErrorText,
    errorContainer = ExamReadyColors.ErrorBg,
    onErrorContainer = ExamReadyColors.ErrorText
)

private fun scaledTypography(largeText: Boolean): Typography {
    val scale = if (largeText) 1.15f else 1.0f
    return Typography(
        headlineMedium = TextStyle(
            fontWeight = FontWeight.Bold,
            fontSize = (24 * scale).sp,
            lineHeight = (30 * scale).sp,
            color = ExamReadyColors.OnSurface
        ),
        headlineSmall = TextStyle(
            fontWeight = FontWeight.Bold,
            fontSize = (20 * scale).sp,
            lineHeight = (26 * scale).sp,
            color = ExamReadyColors.OnSurface
        ),
        titleLarge = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = (18 * scale).sp,
            lineHeight = (24 * scale).sp,
            color = ExamReadyColors.OnSurface
        ),
        titleMedium = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = (16 * scale).sp,
            lineHeight = (22 * scale).sp,
            color = ExamReadyColors.OnSurface
        ),
        titleSmall = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = (14 * scale).sp,
            lineHeight = (19 * scale).sp,
            color = ExamReadyColors.OnSurface
        ),
        bodyLarge = TextStyle(
            fontWeight = FontWeight.Normal,
            fontSize = (15 * scale).sp,
            lineHeight = (22 * scale).sp,
            color = ExamReadyColors.OnSurface
        ),
        bodyMedium = TextStyle(
            fontWeight = FontWeight.Normal,
            fontSize = (14 * scale).sp,
            lineHeight = (20 * scale).sp,
            color = ExamReadyColors.OnSurface
        ),
        bodySmall = TextStyle(
            fontWeight = FontWeight.Normal,
            fontSize = (12 * scale).sp,
            lineHeight = (17 * scale).sp,
            color = ExamReadyColors.OnSurfaceVariant
        ),
        labelLarge = TextStyle(
            fontWeight = FontWeight.SemiBold,
            fontSize = (14 * scale).sp,
            lineHeight = (18 * scale).sp
        ),
        labelMedium = TextStyle(
            fontWeight = FontWeight.Medium,
            fontSize = (12 * scale).sp,
            lineHeight = (16 * scale).sp
        ),
        labelSmall = TextStyle(
            fontWeight = FontWeight.Medium,
            fontSize = (11 * scale).sp,
            lineHeight = (14 * scale).sp
        )
    )
}

@Composable
fun ExamReadyTheme(
    largeText: Boolean = false,
    language: String = "en",
    content: @Composable () -> Unit
) {
    val direction = if (language == "ur") LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        MaterialTheme(
            colorScheme = ExamReadyLightColorScheme,
            typography = scaledTypography(largeText),
            content = content
        )
    }
}
