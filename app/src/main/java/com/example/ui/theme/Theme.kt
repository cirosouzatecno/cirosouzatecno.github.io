package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

@Immutable
data class TigreColors(
    val ink: Color = Color(0xFF091315),
    val backdropGlow: Color = Color(0xFF172E2D),
    val surface: Color = Color(0xFF122225),
    val raised: Color = Color(0xFF1B2E30),
    val border: Color = Color(0xFF334C4A),
    val paper: Color = Color(0xFFF4F1E2),
    val mutedInk: Color = Color(0xFFA9C0BB),
    val amber: Color = Color(0xFFFFC76A),
    val amberPressed: Color = Color(0xFFDF9B40),
    val amberInk: Color = Color(0xFF2A1E0F),
    val mint: Color = Color(0xFF97E7BF),
    val disabledSurface: Color = Color(0xFF2B3939),
    val celebrationBg: Color = Color(0xFF172A25),
    val scrim: Color = Color(0xD700080A),
    val symbolLingote: Color = Color(0xFF634A10),
    val symbolAmuleto: Color = Color(0xFF145335),
    val symbolMoeda: Color = Color(0xFF144179),
    val symbolFogos: Color = Color(0xFF6B234D),
    val symbolLaranja: Color = Color(0xFF723716),
    val symbolWild: Color = Color(0xFF4A2673),
    val winFlashCore: Color = Color(0xFFFFF6CC),
    val winFlashGlow: Color = Color(0xFFFFD84D),
    val winDimScrim: Color = Color(0x99040B0D),
    val stopContainer: Color = Color(0xFF4A1D24),
    val stopBorder: Color = Color(0xFFFF9666),
    val stopContent: Color = Color(0xFFFFE7D6)
)

val LocalTigreColors = staticCompositionLocalOf { TigreColors() }

private val DefaultTigreColors = TigreColors()

private val TigreDarkColorScheme = darkColorScheme(
    primary = DefaultTigreColors.amber,
    onPrimary = DefaultTigreColors.amberInk,
    primaryContainer = DefaultTigreColors.raised,
    onPrimaryContainer = DefaultTigreColors.amber,
    secondary = DefaultTigreColors.mint,
    onSecondary = DefaultTigreColors.ink,
    secondaryContainer = DefaultTigreColors.raised,
    onSecondaryContainer = DefaultTigreColors.paper,
    background = DefaultTigreColors.ink,
    onBackground = DefaultTigreColors.paper,
    surface = DefaultTigreColors.surface,
    onSurface = DefaultTigreColors.paper,
    surfaceVariant = DefaultTigreColors.raised,
    onSurfaceVariant = DefaultTigreColors.mutedInk,
    outline = DefaultTigreColors.border,
    outlineVariant = DefaultTigreColors.border
)

val DisplayFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold)
)

val BodyFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val TigreTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.6.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun TigreDaSorteTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalTigreColors provides DefaultTigreColors) {
        MaterialTheme(
            colorScheme = TigreDarkColorScheme,
            typography = TigreTypography,
            content = content
        )
    }
}
