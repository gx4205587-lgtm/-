package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.IslamicSeasonDoc
import com.example.model.IslamicSeasonPresets
import com.example.model.IslamicSeasonResolver

@Immutable
data class SeasonalThemeSpec(
    val activeSeason: IslamicSeasonDoc = IslamicSeasonPresets.defaultSeason,
    val isDarkTheme: Boolean = false,
    val heroStartColor: Color = Emerald950,
    val heroEndColor: Color = Emerald700,
    val accentColor: Color = Gold500,
    val motifStyle: String = "stars_geometric",
    val iconStyle: String = "rounded",
    val animationStyle: String = "gentle",
    val cardStyle: String = "rounded",
    val navStyle: String = "classic",
    val fontScale: Float = 1.0f,
    val fontWeightKey: String = "normal",
    val cardCornerRadiusDp: Float = 20f,
    val cardElevationDp: Float = 2f,
    val cardOpacity: Float = 1.0f,
    val mushafBgColor: Color = MushafParchment,
    val prayerCardAccentColor: Color = Emerald700
)

val LocalActiveSeason = staticCompositionLocalOf { IslamicSeasonPresets.defaultSeason }
val LocalSeasonalThemeSpec = staticCompositionLocalOf { SeasonalThemeSpec() }

fun parseSeasonColor(hex: String, fallback: Color): Color {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return fallback
    return runCatching {
        Color(clean.toLong(16) or 0xFF000000L)
    }.getOrDefault(fallback)
}

fun parseSeasonColorInt(hex: String, fallbackArgb: Int = 0xFF0B6E4F.toInt()): Int {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return fallbackArgb
    return runCatching {
        (clean.toLong(16) or 0xFF000000L).toInt()
    }.getOrDefault(fallbackArgb)
}

fun seasonFontFamily(key: String): FontFamily = when (key) {
    "amiri" -> AmiriFontFamily
    "scheherazade" -> QuranFontFamily
    else -> CairoFontFamily
}

private val DefaultLightColorScheme = lightColorScheme(
    primary = Emerald700,
    onPrimary = IvoryCard,
    primaryContainer = Emerald100,
    onPrimaryContainer = Emerald900,
    secondary = Gold500,
    onSecondary = Emerald950,
    secondaryContainer = Gold100,
    onSecondaryContainer = Gold700,
    tertiary = Emerald500,
    onTertiary = IvoryCard,
    background = IvoryCanvas,
    onBackground = InkPrimary,
    surface = IvoryCanvas,
    onSurface = InkPrimary,
    surfaceVariant = MushafParchment,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = IvoryCard,
    surfaceContainerLow = MushafParchment,
    surfaceContainer = Color(0xFFF5F1E6),
    surfaceContainerHigh = Color(0xFFEEE8D8),
    outline = SandBorder,
    outlineVariant = Color(0xFFEDE7D7),
    error = RubyError,
    onError = IvoryCard
)

private val DefaultDarkColorScheme = darkColorScheme(
    primary = Emerald500,
    onPrimary = Emerald950,
    primaryContainer = Emerald800,
    onPrimaryContainer = Emerald100,
    secondary = Gold300,
    onSecondary = Emerald950,
    secondaryContainer = Color(0xFF3E310B),
    onSecondaryContainer = Gold200,
    tertiary = Emerald200,
    onTertiary = Emerald950,
    background = NightCanvas,
    onBackground = NightInkPrimary,
    surface = NightCanvas,
    onSurface = NightInkPrimary,
    surfaceVariant = NightSurface,
    onSurfaceVariant = NightInkSecondary,
    surfaceContainerLowest = NightCanvas,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightCard,
    surfaceContainerHigh = Color(0xFF173A2E),
    outline = NightBorder,
    outlineVariant = Color(0xFF16352B),
    error = RubyErrorDark,
    onError = Emerald950
)

fun buildSeasonColorScheme(season: IslamicSeasonDoc, darkTheme: Boolean): ColorScheme {
    if (season.seasonKey == IslamicSeasonPresets.KEY_DEFAULT) {
        return if (darkTheme) DefaultDarkColorScheme else DefaultLightColorScheme
    }
    val safeSeason = IslamicSeasonResolver.sanitizeSeasonForUi(season)
    val primaryRaw = parseSeasonColor(safeSeason.primaryHex, Emerald700)
    val secondaryRaw = parseSeasonColor(safeSeason.secondaryHex, Gold500)
    val bgHex = if (darkTheme) safeSeason.backgroundDarkHex else safeSeason.backgroundLightHex
    val bg = parseSeasonColor(bgHex, if (darkTheme) NightCanvas else IvoryCanvas)

    return if (darkTheme) {
        val primary = lerp(primaryRaw, Color.White, 0.28f)
        val secondary = lerp(secondaryRaw, Color.White, 0.14f)
        val onPrimary = if (primary.luminance() > 0.45f) Color(0xFF0A1014) else Color.White
        val onSecondary = if (secondary.luminance() > 0.45f) Color(0xFF101010) else Color.White
        val onBg = if (IslamicSeasonResolver.isContrastReadable(safeSeason.textPrimaryDarkHex, safeSeason.backgroundDarkHex, 4.5)) {
            parseSeasonColor(safeSeason.textPrimaryDarkHex, NightInkPrimary)
        } else {
            if (bg.luminance() > 0.35f) InkPrimary else NightInkPrimary
        }
        val explicitCardDark = safeSeason.cardSurfaceDarkHex.takeIf { it.isNotBlank() }?.let { parseSeasonColor(it, lerp(bg, Color.White, 0.06f)) }
        val surfaceLow = lerp(bg, primaryRaw, 0.14f)
        val surfaceCard = explicitCardDark ?: lerp(bg, Color.White, 0.06f)
        val surfaceHigh = lerp(bg, primaryRaw, 0.26f)
        val primaryContainer = lerp(bg, primaryRaw, 0.46f)
        val secondaryContainer = lerp(bg, secondaryRaw, 0.30f)

        DefaultDarkColorScheme.copy(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = lerp(primaryRaw, Color.White, 0.85f),
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = lerp(secondaryRaw, Color.White, 0.82f),
            tertiary = lerp(primary, secondary, 0.35f),
            background = bg,
            onBackground = onBg,
            surface = bg,
            onSurface = onBg,
            surfaceVariant = surfaceLow,
            onSurfaceVariant = lerp(onBg, bg, 0.28f),
            surfaceContainerLowest = bg,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surfaceCard,
            surfaceContainerHigh = surfaceHigh,
            outline = lerp(bg, Color.White, 0.20f),
            outlineVariant = lerp(bg, Color.White, 0.10f)
        )
    } else {
        val onPrimary = if (primaryRaw.luminance() > 0.55f) Color(0xFF11181C) else Color.White
        val onSecondary = if (secondaryRaw.luminance() > 0.45f) Color(0xFF1B1912) else Color.White
        val onBg = if (IslamicSeasonResolver.isContrastReadable(safeSeason.textPrimaryLightHex, safeSeason.backgroundLightHex, 4.5)) {
            parseSeasonColor(safeSeason.textPrimaryLightHex, InkPrimary)
        } else {
            if (bg.luminance() < 0.35f) Color.White else InkPrimary
        }
        val explicitCardLight = safeSeason.cardSurfaceLightHex.takeIf { it.isNotBlank() }?.let { parseSeasonColor(it, Color.White) }
        val primaryContainer = lerp(Color.White, primaryRaw, 0.14f)
        val secondaryContainer = lerp(Color.White, secondaryRaw, 0.18f)
        val surfaceLow = lerp(bg, primaryRaw, 0.04f)
        val surfaceContainer = explicitCardLight ?: lerp(bg, primaryRaw, 0.065f)
        val surfaceHigh = lerp(bg, primaryRaw, 0.10f)

        DefaultLightColorScheme.copy(
            primary = primaryRaw,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = lerp(primaryRaw, Color.Black, 0.45f),
            secondary = secondaryRaw,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = lerp(secondaryRaw, Color.Black, 0.52f),
            tertiary = lerp(primaryRaw, secondaryRaw, 0.3f),
            background = bg,
            onBackground = onBg,
            surface = bg,
            onSurface = onBg,
            surfaceVariant = surfaceLow,
            onSurfaceVariant = lerp(onBg, bg, 0.30f),
            surfaceContainerLowest = explicitCardLight ?: Color.White,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceHigh,
            outline = lerp(bg, primaryRaw, 0.18f),
            outlineVariant = lerp(bg, primaryRaw, 0.09f)
        )
    }
}

private fun TextStyle.scaled(factor: Float): TextStyle {
    if (factor == 1.0f) return this
    return copy(
        fontSize = (fontSize.value * factor).sp,
        lineHeight = (lineHeight.value * factor).sp
    )
}

private fun buildSeasonTypography(
    fontKey: String,
    fontScale: Float,
    fontWeightKey: String = "normal"
): Typography {
    val scale = fontScale.coerceIn(0.85f, 1.45f)
    val baseWeight = when (fontWeightKey) {
        "bold" -> androidx.compose.ui.text.font.FontWeight.Bold
        "medium" -> androidx.compose.ui.text.font.FontWeight.Medium
        else -> null
    }
    val baseFont = if (fontKey == "cairo") {
        AppTypography
    } else {
        val ff = seasonFontFamily(fontKey)
        AppTypography.copy(
            displayLarge = AppTypography.displayLarge.copy(fontFamily = ff),
            displayMedium = AppTypography.displayMedium.copy(fontFamily = ff),
            headlineLarge = AppTypography.headlineLarge.copy(fontFamily = ff),
            headlineMedium = AppTypography.headlineMedium.copy(fontFamily = ff),
            titleLarge = AppTypography.titleLarge.copy(fontFamily = ff),
            titleMedium = AppTypography.titleMedium.copy(fontFamily = ff),
            titleSmall = AppTypography.titleSmall.copy(fontFamily = ff),
            bodyLarge = AppTypography.bodyLarge.copy(fontFamily = ff),
            bodyMedium = AppTypography.bodyMedium.copy(fontFamily = ff),
            bodySmall = AppTypography.bodySmall.copy(fontFamily = ff),
            labelLarge = AppTypography.labelLarge.copy(fontFamily = ff),
            labelMedium = AppTypography.labelMedium.copy(fontFamily = ff),
            labelSmall = AppTypography.labelSmall.copy(fontFamily = ff)
        )
    }
    val base = if (baseWeight == null) baseFont else baseFont.copy(
        titleMedium = baseFont.titleMedium.copy(fontWeight = baseWeight),
        titleSmall = baseFont.titleSmall.copy(fontWeight = baseWeight),
        bodyLarge = baseFont.bodyLarge.copy(fontWeight = baseWeight),
        bodyMedium = baseFont.bodyMedium.copy(fontWeight = baseWeight)
    )
    if (scale == 1.0f) return base
    return base.copy(
        displayLarge = base.displayLarge.scaled(scale),
        displayMedium = base.displayMedium.scaled(scale),
        headlineLarge = base.headlineLarge.scaled(scale),
        headlineMedium = base.headlineMedium.scaled(scale),
        titleLarge = base.titleLarge.scaled(scale),
        titleMedium = base.titleMedium.scaled(scale),
        titleSmall = base.titleSmall.scaled(scale),
        bodyLarge = base.bodyLarge.scaled(scale),
        bodyMedium = base.bodyMedium.scaled(scale),
        bodySmall = base.bodySmall.scaled(scale),
        labelLarge = base.labelLarge.scaled(scale),
        labelMedium = base.labelMedium.scaled(scale),
        labelSmall = base.labelSmall.scaled(scale)
    )
}

@Composable
private fun animateSchemeColor(target: Color): Color {
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 260),
        label = "season_color"
    )
    return animated
}

@Composable
private fun rememberAnimatedColorScheme(target: ColorScheme): ColorScheme {
    return target.copy(
        primary = animateSchemeColor(target.primary),
        onPrimary = animateSchemeColor(target.onPrimary),
        primaryContainer = animateSchemeColor(target.primaryContainer),
        onPrimaryContainer = animateSchemeColor(target.onPrimaryContainer),
        secondary = animateSchemeColor(target.secondary),
        onSecondary = animateSchemeColor(target.onSecondary),
        secondaryContainer = animateSchemeColor(target.secondaryContainer),
        onSecondaryContainer = animateSchemeColor(target.onSecondaryContainer),
        tertiary = animateSchemeColor(target.tertiary),
        background = animateSchemeColor(target.background),
        onBackground = animateSchemeColor(target.onBackground),
        surface = animateSchemeColor(target.surface),
        onSurface = animateSchemeColor(target.onSurface),
        surfaceVariant = animateSchemeColor(target.surfaceVariant),
        onSurfaceVariant = animateSchemeColor(target.onSurfaceVariant),
        surfaceContainerLowest = animateSchemeColor(target.surfaceContainerLowest),
        surfaceContainerLow = animateSchemeColor(target.surfaceContainerLow),
        surfaceContainer = animateSchemeColor(target.surfaceContainer),
        surfaceContainerHigh = animateSchemeColor(target.surfaceContainerHigh),
        outline = animateSchemeColor(target.outline),
        outlineVariant = animateSchemeColor(target.outlineVariant)
    )
}

@Composable
fun NoorAlQuranTheme(
    themeMode: String = "system",
    activeSeason: IslamicSeasonDoc = IslamicSeasonPresets.defaultSeason,
    userFontScaleOverride: Float = 1.0f,
    wrapInBackgroundSurface: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val safeSeason = remember(activeSeason) {
        IslamicSeasonResolver.sanitizeSeasonForUi(activeSeason)
    }
    val targetColorScheme = remember(safeSeason, darkTheme) {
        buildSeasonColorScheme(safeSeason, darkTheme)
    }
    val animatedColorScheme = rememberAnimatedColorScheme(targetColorScheme)

    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.SideEffect {
            val activity = generateSequence(view.context) { ctx ->
                (ctx as? android.content.ContextWrapper)?.baseContext
            }.filterIsInstance<android.app.Activity>().firstOrNull()
            val window = activity?.window
            if (window != null) {
                runCatching {
                    val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !darkTheme
                    controller.isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    val fontScaleFloat = (safeSeason.fontScale.toFloat() * userFontScaleOverride).coerceIn(0.85f, 1.45f)
    val typography = remember(safeSeason.fontFamilyKey, fontScaleFloat, safeSeason.fontWeightKey) {
        buildSeasonTypography(safeSeason.fontFamilyKey, fontScaleFloat, safeSeason.fontWeightKey)
    }

    val cornerBase = if (safeSeason.cornerRadiusDp in 8L..32L && safeSeason.cornerRadiusDp != 20L) {
        safeSeason.cornerRadiusDp.toInt()
    } else {
        when (safeSeason.cardStyle) {
            "bordered" -> 16
            "elevated" -> 24
            else -> 22
        }
    }
    val shapes = remember(cornerBase) {
        Shapes(
            small = RoundedCornerShape((cornerBase - 6).coerceAtLeast(8).dp),
            medium = RoundedCornerShape(cornerBase.dp),
            large = RoundedCornerShape((cornerBase + 4).dp),
            extraLarge = RoundedCornerShape((cornerBase + 10).dp)
        )
    }

    val heroStartAnimated = animateSchemeColor(parseSeasonColor(safeSeason.heroStartHex, Emerald950))
    val heroEndAnimated = animateSchemeColor(parseSeasonColor(safeSeason.heroEndHex, Emerald700))
    val accentAnimated = animateSchemeColor(parseSeasonColor(safeSeason.secondaryHex, Gold500))
    val prayerAccent = remember(safeSeason.prayerCardAccentHex, safeSeason.primaryHex) {
        parseSeasonColor(safeSeason.prayerCardAccentHex.ifBlank { safeSeason.primaryHex }, Emerald700)
    }
    val mushafBg = remember(safeSeason.mushafBgHex, safeSeason.backgroundDarkHex, darkTheme) {
        if (darkTheme) {
            parseSeasonColor(safeSeason.backgroundDarkHex, Color(0xFF0E1B16))
        } else {
            parseSeasonColor(safeSeason.mushafBgHex.ifBlank { "#FBF6E9" }, MushafParchment)
        }
    }
    val effectiveElevation = if (safeSeason.cardElevationDp in 0L..12L && safeSeason.cardElevationDp != 2L) {
        safeSeason.cardElevationDp.toFloat()
    } else {
        when (safeSeason.cardStyle) {
            "elevated" -> 5f
            "bordered" -> 0f
            else -> 2f
        }
    }

    val spec = remember(
        safeSeason, darkTheme, heroStartAnimated, heroEndAnimated, accentAnimated, cornerBase, fontScaleFloat, effectiveElevation, mushafBg, prayerAccent
    ) {
        SeasonalThemeSpec(
            activeSeason = safeSeason,
            isDarkTheme = darkTheme,
            heroStartColor = heroStartAnimated,
            heroEndColor = heroEndAnimated,
            accentColor = accentAnimated,
            motifStyle = safeSeason.motifStyle,
            iconStyle = safeSeason.iconStyle,
            animationStyle = safeSeason.animationStyle,
            cardStyle = safeSeason.cardStyle,
            navStyle = safeSeason.navStyle,
            fontScale = fontScaleFloat,
            fontWeightKey = safeSeason.fontWeightKey,
            cardCornerRadiusDp = cornerBase.toFloat(),
            cardElevationDp = effectiveElevation,
            cardOpacity = safeSeason.cardOpacity.toFloat().coerceIn(0.75f, 1.0f),
            mushafBgColor = mushafBg,
            prayerCardAccentColor = prayerAccent
        )
    }

    CompositionLocalProvider(
        LocalActiveSeason provides safeSeason,
        LocalSeasonalThemeSpec provides spec
    ) {
        MaterialTheme(
            colorScheme = animatedColorScheme,
            typography = typography,
            shapes = shapes
        ) {
            if (wrapInBackgroundSurface) {
                androidx.compose.material3.Surface(
                    color = animatedColorScheme.background,
                    contentColor = animatedColorScheme.onBackground,
                    content = content
                )
            } else {
                content()
            }
        }
    }
}
