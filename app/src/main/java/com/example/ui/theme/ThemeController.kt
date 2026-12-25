package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.HomeColorPalettes
import com.example.model.HomeLayoutConfig
import com.example.model.IslamicSeasonDoc
import com.example.model.IslamicSeasonPresets
import com.example.model.IslamicSeasonResolver
import com.example.model.IslamicThemePolicy
import com.example.model.ResolvedSeasonTheme
import com.example.model.SeasonActivationReason
import com.example.model.UserAppearanceMode

enum class ThemePublishStatus {
    IDLE,
    SAVED_LOCAL,
    PUBLISHING,
    PUBLISHED,
    FAILED
}

@Immutable
data class ThemePublishState(
    val status: ThemePublishStatus = ThemePublishStatus.IDLE,
    val messageAr: String = "",
    val messageEn: String = "",
    val targetKey: String = "",
    val updatedAtMs: Long = 0L,
    val canRetry: Boolean = false
)

/**
 * Immutable snapshot of the active app theme state managed centrally by [ThemeController].
 * Serves as the Jetpack Compose counterpart to a reactive ThemeController + ThemeData state.
 */
@Immutable
data class NoorThemeState(
    val activeSeason: IslamicSeasonDoc = IslamicSeasonPresets.defaultSeason,
    val mushafSeason: IslamicSeasonDoc = IslamicSeasonPresets.defaultSeason,
    val policy: IslamicThemePolicy = IslamicThemePolicy.default(),
    val publishedTheme: com.example.model.GlobalPublishedTheme? = null,
    val syncInfo: com.example.model.ThemeSyncInfo = com.example.model.ThemeSyncInfo(),
    val effectiveThemeMode: String = UserAppearanceMode.SYSTEM,
    val userAppearanceMode: String = UserAppearanceMode.AUTO_SEASONAL,
    val userManualSeasonKey: String = "",
    val userThemePolarity: String = UserAppearanceMode.POLARITY_FOLLOW,
    val activationReason: SeasonActivationReason = SeasonActivationReason.DEFAULT_FALLBACK,
    val cloudSyncEnabled: Boolean = false
)

/**
 * Standalone ThemeManager facade encapsulating priority resolution, Home palette conflict
 * resolution, Mushaf theme override, and WCAG readability checks without coupling screens
 * directly to ViewModel internals.
 */
object IslamicThemeManager {
    /**
     * Resolves the effective app theme honoring the exact required priority order:
     * 1. User's manual selection — ONLY when `allowUserThemeSelection == true` (and emergency `forceAdminTheme` is off).
     * 2. Admin-published global theme from `app_settings/theme` (`isPublished == true`) — applies to ALL guests & signed-in users.
     * 3. Auto seasonal Islamic occasions (when `autoSeasonalEnabled == true`) → Default theme.
     */
    fun resolveAppTheme(
        policy: IslamicThemePolicy,
        isGuest: Boolean,
        remoteSeasons: List<IslamicSeasonDoc>,
        seasonMode: String,
        manualSeasonKey: String,
        timeZoneId: String? = null,
        hijriDayOffset: Int = policy.globalHijriOffsetDays,
        userAppearanceMode: String = UserAppearanceMode.AUTO_SEASONAL,
        userManualSeasonKey: String = "",
        userThemePolarity: String = UserAppearanceMode.POLARITY_FOLLOW,
        publishedTheme: com.example.model.GlobalPublishedTheme? = null
    ): ResolvedSeasonTheme {
        val allowUser = publishedTheme?.allowUserThemeSelection ?: policy.allowUserThemeSelection
        val effectivePolicy = if (publishedTheme != null) {
            policy.copy(
                allowUserThemeSelection = publishedTheme.allowUserThemeSelection,
                autoSeasonalEnabled = publishedTheme.autoSeasonalEnabled,
                separateMushafThemeEnabled = publishedTheme.separateMushafThemeEnabled,
                mushafThemeKey = publishedTheme.mushafThemeKey,
                globalHijriOffsetDays = publishedTheme.globalHijriOffsetDays
            )
        } else policy

        val appearance = UserAppearanceMode.normalize(userAppearanceMode)
        val polarity = UserAppearanceMode.normalizePolarity(userThemePolarity)

        fun computeMode(season: IslamicSeasonDoc): String = when (appearance) {
            UserAppearanceMode.LIGHT -> "light"
            UserAppearanceMode.DARK -> "dark"
            UserAppearanceMode.SYSTEM -> "system"
            else -> when (polarity) {
                UserAppearanceMode.POLARITY_LIGHT -> "light"
                UserAppearanceMode.POLARITY_DARK -> "dark"
                UserAppearanceMode.POLARITY_SYSTEM -> "system"
                else -> when (season.preferredDarkMode) {
                    "dark" -> "dark"
                    "light" -> "light"
                    else -> "system"
                }
            }
        }

        // Emergency forced override (e.g., Admin explicitly forces a theme over everything)
        if (effectivePolicy.forceAdminTheme && effectivePolicy.forcedThemeKey.isNotBlank()) {
            return IslamicSeasonResolver.resolveWithPolicy(
                policy = effectivePolicy,
                isGuest = isGuest,
                remoteSeasons = remoteSeasons,
                seasonMode = seasonMode,
                manualSeasonKey = manualSeasonKey,
                timeZoneId = timeZoneId,
                hijriDayOffset = hijriDayOffset,
                userAppearanceMode = userAppearanceMode,
                userManualSeasonKey = userManualSeasonKey,
                userThemePolarity = userThemePolarity
            )
        }

        // Priority 1: User manual theme choice when admin permits customization
        val userPickedTheme = allowUser &&
            appearance == UserAppearanceMode.MANUAL_THEME &&
            userManualSeasonKey.isNotBlank()
        if (userPickedTheme) {
            val allMerged = IslamicSeasonResolver.mergeWithPresets(remoteSeasons)
            val chosen = if (userManualSeasonKey == IslamicSeasonPresets.KEY_DEFAULT) {
                IslamicSeasonPresets.defaultSeason
            } else {
                allMerged.firstOrNull { it.seasonKey == userManualSeasonKey }
                    ?: publishedTheme?.takeIf { it.publishedThemeKey == userManualSeasonKey }?.toSeasonDoc()
            }
            if (chosen != null) {
                val safe = IslamicSeasonResolver.sanitizeSeasonForUi(chosen)
                return ResolvedSeasonTheme(
                    season = safe,
                    reason = SeasonActivationReason.USER_MANUAL_OVERRIDE,
                    isBuiltIn = safe.seasonKey in IslamicSeasonPresets.builtInKeys,
                    effectiveThemeMode = computeMode(safe)
                )
            }
        }

        // Priority 2: Central published global theme from Firestore `app_settings/theme`
        if (publishedTheme != null && publishedTheme.isPublished) {
            val safe = publishedTheme.toSeasonDoc()
            val mode = if (!allowUser) {
                when (safe.preferredDarkMode) {
                    "dark" -> "dark"
                    "light" -> "light"
                    else -> "system"
                }
            } else {
                computeMode(safe)
            }
            return ResolvedSeasonTheme(
                season = safe,
                reason = SeasonActivationReason.MANUAL_OVERRIDE,
                isBuiltIn = safe.seasonKey in IslamicSeasonPresets.builtInKeys,
                effectiveThemeMode = mode
            )
        }

        // Priority 3: Legacy/seasonal/audience default fallback
        return IslamicSeasonResolver.resolveWithPolicy(
            policy = effectivePolicy,
            isGuest = isGuest,
            remoteSeasons = remoteSeasons,
            seasonMode = seasonMode,
            manualSeasonKey = manualSeasonKey,
            timeZoneId = timeZoneId,
            hijriDayOffset = hijriDayOffset,
            userAppearanceMode = userAppearanceMode,
            userManualSeasonKey = userManualSeasonKey,
            userThemePolarity = userThemePolarity
        )
    }

    /**
     * Prevents legacy default HomeLayoutConfig ("emerald_gold") or local user palette overrides
     * from silently overwriting Admin-published, Admin-forced, or active seasonal Islamic themes.
     */
    fun resolveDisplaySeason(
        resolved: ResolvedSeasonTheme,
        policy: IslamicThemePolicy,
        layoutConfig: HomeLayoutConfig
    ): IslamicSeasonDoc {
        val base = resolved.season
        // 1. Admin Forced & Admin Manual/Published Override always win verbatim (no local override)
        if (resolved.reason == SeasonActivationReason.ADMIN_FORCED ||
            resolved.reason == SeasonActivationReason.MANUAL_OVERRIDE ||
            !policy.allowUserThemeSelection
        ) {
            return base
        }
        // 2. "seasonal" explicitly follows the resolved theme
        if (layoutConfig.colorPaletteKey == HomeColorPalettes.KEY_SEASONAL) {
            return base.copy(iconStyle = layoutConfig.iconStyle)
        }
        // 3. Legacy default ("emerald_gold") must NOT overwrite non-default seasonal/audience themes
        if (layoutConfig.colorPaletteKey == HomeColorPalettes.KEY_EMERALD_GOLD &&
            base.seasonKey != IslamicSeasonPresets.KEY_DEFAULT
        ) {
            return base.copy(iconStyle = layoutConfig.iconStyle)
        }
        // 4. User explicitly picked a custom palette while policy allows user customization
        return HomeColorPalettes.applyOverlayToSeason(base, layoutConfig)
    }

    /**
     * Resolves light/dark/system polarity ensuring Admin-forced or published themes are not
     * blocked by a stale local HomeLayoutConfig.themeModeOverride.
     */
    fun resolveDisplayThemeMode(
        resolved: ResolvedSeasonTheme,
        policy: IslamicThemePolicy,
        layoutConfig: HomeLayoutConfig,
        profileThemeMode: String = "system"
    ): String {
        val baseMode = resolved.effectiveThemeMode.ifBlank { profileThemeMode }
        if (resolved.reason == SeasonActivationReason.ADMIN_FORCED ||
            resolved.reason == SeasonActivationReason.MANUAL_OVERRIDE ||
            !policy.allowUserThemeSelection
        ) {
            return baseMode
        }
        return if (layoutConfig.themeModeOverride != "follow" && layoutConfig.themeModeOverride.isNotBlank()) {
            layoutConfig.themeModeOverride
        } else {
            baseMode
        }
    }

    fun resolveMushafTheme(
        policy: IslamicThemePolicy,
        appTheme: IslamicSeasonDoc,
        remoteSeasons: List<IslamicSeasonDoc>
    ): IslamicSeasonDoc = IslamicSeasonResolver.resolveMushafTheme(policy, appTheme, remoteSeasons)

    fun isContrastSafe(season: IslamicSeasonDoc): Boolean =
        IslamicSeasonResolver.validateThemeReadability(season).isValid
}

/**
 * Centralized reactive controller exposing theme actions to any Composable screen without
 * coupling widgets directly to ViewModel internals or DataStore keys.
 */
@Immutable
data class ThemeController(
    val state: NoorThemeState = NoorThemeState(),
    val selectAppearanceMode: (mode: String, manualSeasonKey: String?) -> Unit = { _, _ -> },
    val selectPolarity: (polarity: String) -> Unit = {},
    val pinTheme: (seasonKey: String) -> Unit = {},
    val resetToAutoSeasonal: () -> Unit = {},
    val setCloudSyncEnabled: (enabled: Boolean) -> Unit = {}
)

val LocalThemeController = staticCompositionLocalOf { ThemeController() }
