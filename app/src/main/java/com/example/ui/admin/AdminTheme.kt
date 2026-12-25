package com.example.ui.admin

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CairoFontFamily

/**
 * Dedicated, strictly isolated design system for the Admin Dashboard.
 * Completely independent from the user-facing app's ThemeData / seasonal themes
 * so changing visitor themes never alters the Admin Panel and vice versa.
 */
object AdminColors {
    // Deep Executive Emerald (Sidebar, Hero, Primary actions)
    val SidebarDeep = Color(0xFF042118)
    val SidebarMid = Color(0xFF073627)
    val SidebarHover = Color(0xFF0D4A37)
    val SidebarActiveBg = Color(0xFF105943)

    val EmeraldPrimary = Color(0xFF0A5C43)
    val EmeraldHover = Color(0xFF0E7455)
    val EmeraldBright = Color(0xFF158E68)
    val EmeraldSoft = Color(0xFFE7F3EE)
    val EmeraldTint = Color(0xFFF1F7F4)

    // Brushed Luxury Gold Accents
    val GoldDark = Color(0xFF8C6B14)
    val GoldPrimary = Color(0xFFC8A138)
    val GoldLight = Color(0xFFE5C86B)
    val GoldSoft = Color(0xFFFBF5E2)
    val GoldBorder = Color(0xFFE5D29A)

    // Crisp Pearl & Pure White Surfaces
    val Canvas = Color(0xFFF3F6F4)
    val SurfaceCard = Color(0xFFFFFFFF)
    val SurfaceSubtle = Color(0xFFF8FAF9)
    val TableHeaderBg = Color(0xFFECF2EF)
    val BorderHairline = Color(0xFFDCE4E0)
    val BorderStrong = Color(0xFFC1CFC8)

    // High-contrast Authoritative Typography Inks
    val InkPrimary = Color(0xFF0F241D)
    val InkSecondary = Color(0xFF455D54)
    val InkMuted = Color(0xFF6B8078)
    val OnDarkPrimary = Color(0xFFFFFFFF)
    val OnDarkSecondary = Color(0xFFC4DBD2)

    // Semantic Status Colors
    val Success = Color(0xFF0E7A50)
    val SuccessSoft = Color(0xFFE6F6EF)
    val Warning = Color(0xFFA66B08)
    val WarningSoft = Color(0xFFFFF4DE)
    val Danger = Color(0xFFB3261E)
    val DangerSoft = Color(0xFFFDECEB)
    val Info = Color(0xFF1B5E86)
    val InfoSoft = Color(0xFFE8F3FA)

    val HeroGradient: Brush = Brush.linearGradient(
        colors = listOf(Color(0xFF042118), Color(0xFF0A543E), Color(0xFF0E684D))
    )
    val SidebarGradient: Brush = Brush.verticalGradient(
        colors = listOf(Color(0xFF042118), Color(0xFF062C20), Color(0xFF083929))
    )
    val GoldShimmerBrush: Brush = Brush.horizontalGradient(
        colors = listOf(GoldPrimary, GoldLight, GoldPrimary)
    )
}

@Immutable
data class AdminThemeSpec(
    val sidebarExpandedWidthDp: Float = 288f,
    val sidebarCollapsedWidthDp: Float = 80f,
    val cardCornerRadiusDp: Float = 18f,
    val buttonCornerRadiusDp: Float = 12f
)

val LocalAdminThemeSpec = staticCompositionLocalOf { AdminThemeSpec() }

private val AdminLightColorScheme = lightColorScheme(
    primary = AdminColors.EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = AdminColors.EmeraldSoft,
    onPrimaryContainer = AdminColors.SidebarDeep,
    secondary = AdminColors.GoldPrimary,
    onSecondary = AdminColors.SidebarDeep,
    secondaryContainer = AdminColors.GoldSoft,
    onSecondaryContainer = AdminColors.GoldDark,
    tertiary = AdminColors.Info,
    onTertiary = Color.White,
    tertiaryContainer = AdminColors.InfoSoft,
    onTertiaryContainer = AdminColors.Info,
    background = AdminColors.Canvas,
    onBackground = AdminColors.InkPrimary,
    surface = AdminColors.SurfaceCard,
    onSurface = AdminColors.InkPrimary,
    surfaceVariant = AdminColors.SurfaceSubtle,
    onSurfaceVariant = AdminColors.InkSecondary,
    surfaceContainerLowest = AdminColors.SurfaceCard,
    surfaceContainerLow = AdminColors.SurfaceSubtle,
    surfaceContainer = AdminColors.TableHeaderBg,
    surfaceContainerHigh = AdminColors.EmeraldTint,
    surfaceContainerHighest = AdminColors.EmeraldSoft,
    outline = AdminColors.BorderStrong,
    outlineVariant = AdminColors.BorderHairline,
    error = AdminColors.Danger,
    onError = Color.White,
    errorContainer = AdminColors.DangerSoft,
    onErrorContainer = AdminColors.Danger
)

private val AdminTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 34.sp,
        color = AdminColors.InkPrimary
    ),
    headlineMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
        color = AdminColors.InkPrimary
    ),
    headlineSmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 26.sp,
        color = AdminColors.InkPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 25.sp,
        color = AdminColors.InkPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = AdminColors.InkPrimary
    ),
    titleSmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = AdminColors.InkPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = AdminColors.InkPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = AdminColors.InkPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        color = AdminColors.InkSecondary
    ),
    labelLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

private val AdminShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AdminTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalAdminThemeSpec provides AdminThemeSpec()
    ) {
        MaterialTheme(
            colorScheme = AdminLightColorScheme,
            typography = AdminTypography,
            shapes = AdminShapes,
            content = content
        )
    }
}
