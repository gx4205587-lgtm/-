package com.example.model

import android.content.Context
import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.io.File

/**
 * Live cloud synchronization status for the central `app_settings/theme` document.
 */
enum class ThemeSyncStatus {
    IDLE,
    SYNCING,
    SYNCED_LIVE,
    OFFLINE_CACHE,
    ERROR
}

@Keep
data class ThemeSyncInfo(
    val status: ThemeSyncStatus = ThemeSyncStatus.IDLE,
    val lastSyncedAtMs: Long = 0L,
    val isFromCache: Boolean = false,
    val errorMessage: String = ""
)

/**
 * Central published global theme stored at Firestore document `app_settings/theme`.
 * Readable publicly by BOTH guests (unauthenticated) and signed-in users so every device
 * receives real-time admin theme updates without requiring sign-in or app updates.
 * Writable strictly by admins with `themes` permission.
 */
@Keep
data class GlobalPublishedTheme(
    val isPublished: Boolean = false,
    val publishedThemeKey: String = IslamicSeasonPresets.KEY_DEFAULT,
    val nameAr: String = "الأخضر الزمردي والذهبي",
    val nameEn: String = "Emerald & Gold",
    val greetingAr: String = "",
    val greetingEn: String = "",
    val primaryHex: String = "#0B6E4F",
    val secondaryHex: String = "#D4AF37",
    val backgroundLightHex: String = "#FDFBF5",
    val backgroundDarkHex: String = "#0E1B16",
    val textPrimaryLightHex: String = "#14241E",
    val textPrimaryDarkHex: String = "#F4EFE1",
    val cardSurfaceLightHex: String = "",
    val cardSurfaceDarkHex: String = "",
    val heroStartHex: String = "#063D2C",
    val heroEndHex: String = "#0B6E4F",
    val motifStyle: String = "stars_geometric",
    val navStyle: String = "classic",
    val fontFamilyKey: String = "cairo",
    val fontScale: Double = 1.0,
    val fontWeightKey: String = "normal",
    val iconStyle: String = "rounded",
    val animationStyle: String = "gentle",
    val cardStyle: String = "rounded",
    val cornerRadiusDp: Long = 20L,
    val cardElevationDp: Long = 2L,
    val cardOpacity: Double = 1.0,
    val mushafBgHex: String = "",
    val prayerCardAccentHex: String = "",
    val preferredDarkMode: String = "follow",
    val bannerImageUrl: String = "",
    val logoUrl: String = "",
    val allowUserThemeSelection: Boolean = true,
    val autoSeasonalEnabled: Boolean = true,
    val separateMushafThemeEnabled: Boolean = false,
    val mushafThemeKey: String = "calm_reading",
    val globalHijriOffsetDays: Int = 0,
    val previousThemeKey: String = IslamicSeasonPresets.KEY_DEFAULT,
    val previousThemeJson: String = "",
    val themeVersion: Long = 1L,
    val publishedByEmail: String = "",
    val publishedAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    fun normalized(): GlobalPublishedTheme = copy(
        publishedThemeKey = publishedThemeKey.trim().ifBlank { IslamicSeasonPresets.KEY_DEFAULT }.take(60),
        nameAr = nameAr.trim().ifBlank { "ثيم نور الهجرين" }.take(100),
        nameEn = nameEn.trim().ifBlank { "Noor Al-Hijrain Theme" }.take(100),
        greetingAr = greetingAr.trim().take(220),
        greetingEn = greetingEn.trim().take(220),
        primaryHex = safeHex(primaryHex, "#0B6E4F"),
        secondaryHex = safeHex(secondaryHex, "#D4AF37"),
        backgroundLightHex = safeHex(backgroundLightHex, "#FDFBF5"),
        backgroundDarkHex = safeHex(backgroundDarkHex, "#0E1B16"),
        textPrimaryLightHex = safeHex(textPrimaryLightHex, "#14241E"),
        textPrimaryDarkHex = safeHex(textPrimaryDarkHex, "#F4EFE1"),
        cardSurfaceLightHex = safeOptionalHex(cardSurfaceLightHex),
        cardSurfaceDarkHex = safeOptionalHex(cardSurfaceDarkHex),
        heroStartHex = safeHex(heroStartHex, "#063D2C"),
        heroEndHex = safeHex(heroEndHex, "#0B6E4F"),
        motifStyle = motifStyle.takeIf { it in VALID_MOTIFS } ?: "stars_geometric",
        navStyle = navStyle.takeIf { it in VALID_NAVS } ?: "classic",
        fontFamilyKey = fontFamilyKey.takeIf { it in VALID_FONTS } ?: "cairo",
        fontScale = fontScale.coerceIn(0.85, 1.35),
        fontWeightKey = fontWeightKey.takeIf { it in VALID_WEIGHTS } ?: "normal",
        iconStyle = iconStyle.takeIf { it in VALID_ICONS } ?: "rounded",
        animationStyle = animationStyle.takeIf { it in VALID_ANIMS } ?: "gentle",
        cardStyle = cardStyle.takeIf { it in VALID_CARDS } ?: "rounded",
        cornerRadiusDp = cornerRadiusDp.coerceIn(8L, 32L),
        cardElevationDp = cardElevationDp.coerceIn(0L, 12L),
        cardOpacity = cardOpacity.coerceIn(0.75, 1.0),
        mushafBgHex = safeOptionalHex(mushafBgHex),
        prayerCardAccentHex = safeOptionalHex(prayerCardAccentHex),
        preferredDarkMode = preferredDarkMode.takeIf { it in VALID_DARK_MODES } ?: "follow",
        bannerImageUrl = bannerImageUrl.trim().takeIf { IslamicSeasonResolver.isValidHttpsUrlOrEmpty(it) }.orEmpty(),
        logoUrl = logoUrl.trim().takeIf { IslamicSeasonResolver.isValidHttpsUrlOrEmpty(it) }.orEmpty(),
        mushafThemeKey = mushafThemeKey.trim().ifBlank { "calm_reading" }.take(60),
        globalHijriOffsetDays = globalHijriOffsetDays.coerceIn(-2, 2),
        previousThemeKey = previousThemeKey.trim().ifBlank { IslamicSeasonPresets.KEY_DEFAULT }.take(60),
        previousThemeJson = previousThemeJson.take(6000),
        themeVersion = themeVersion.coerceAtLeast(1L),
        publishedByEmail = publishedByEmail.trim().take(200)
    )

    fun toSeasonDoc(): IslamicSeasonDoc = IslamicSeasonResolver.sanitizeSeasonForUi(
        IslamicSeasonDoc(
            id = publishedThemeKey,
            seasonKey = publishedThemeKey,
            nameAr = nameAr,
            nameEn = nameEn,
            greetingAr = greetingAr,
            greetingEn = greetingEn,
            enabled = isPublished,
            priority = 1000L,
            primaryHex = primaryHex,
            secondaryHex = secondaryHex,
            backgroundLightHex = backgroundLightHex,
            backgroundDarkHex = backgroundDarkHex,
            textPrimaryLightHex = textPrimaryLightHex,
            textPrimaryDarkHex = textPrimaryDarkHex,
            cardSurfaceLightHex = cardSurfaceLightHex,
            cardSurfaceDarkHex = cardSurfaceDarkHex,
            heroStartHex = heroStartHex,
            heroEndHex = heroEndHex,
            motifStyle = motifStyle,
            navStyle = navStyle,
            fontFamilyKey = fontFamilyKey,
            fontScale = fontScale,
            fontWeightKey = fontWeightKey,
            iconStyle = iconStyle,
            animationStyle = animationStyle,
            cardStyle = cardStyle,
            cornerRadiusDp = cornerRadiusDp,
            cardElevationDp = cardElevationDp,
            cardOpacity = cardOpacity,
            mushafBgHex = mushafBgHex,
            prayerCardAccentHex = prayerCardAccentHex,
            preferredDarkMode = preferredDarkMode,
            bannerImageUrl = bannerImageUrl,
            logoUrl = logoUrl
        )
    )

    fun toThemeSnapshotJson(): String {
        val safe = normalized()
        return JSONObject().apply {
            put("publishedThemeKey", safe.publishedThemeKey)
            put("nameAr", safe.nameAr)
            put("nameEn", safe.nameEn)
            put("greetingAr", safe.greetingAr)
            put("greetingEn", safe.greetingEn)
            put("primaryHex", safe.primaryHex)
            put("secondaryHex", safe.secondaryHex)
            put("backgroundLightHex", safe.backgroundLightHex)
            put("backgroundDarkHex", safe.backgroundDarkHex)
            put("textPrimaryLightHex", safe.textPrimaryLightHex)
            put("textPrimaryDarkHex", safe.textPrimaryDarkHex)
            put("cardSurfaceLightHex", safe.cardSurfaceLightHex)
            put("cardSurfaceDarkHex", safe.cardSurfaceDarkHex)
            put("heroStartHex", safe.heroStartHex)
            put("heroEndHex", safe.heroEndHex)
            put("motifStyle", safe.motifStyle)
            put("navStyle", safe.navStyle)
            put("fontFamilyKey", safe.fontFamilyKey)
            put("fontScale", safe.fontScale)
            put("fontWeightKey", safe.fontWeightKey)
            put("iconStyle", safe.iconStyle)
            put("animationStyle", safe.animationStyle)
            put("cardStyle", safe.cardStyle)
            put("cornerRadiusDp", safe.cornerRadiusDp)
            put("cardElevationDp", safe.cardElevationDp)
            put("cardOpacity", safe.cardOpacity)
            put("mushafBgHex", safe.mushafBgHex)
            put("prayerCardAccentHex", safe.prayerCardAccentHex)
            put("preferredDarkMode", safe.preferredDarkMode)
            put("bannerImageUrl", safe.bannerImageUrl)
            put("logoUrl", safe.logoUrl)
        }.toString()
    }

    fun toJsonString(): String {
        val safe = normalized()
        return JSONObject(safe.toThemeSnapshotJson()).apply {
            put("isPublished", safe.isPublished)
            put("allowUserThemeSelection", safe.allowUserThemeSelection)
            put("autoSeasonalEnabled", safe.autoSeasonalEnabled)
            put("separateMushafThemeEnabled", safe.separateMushafThemeEnabled)
            put("mushafThemeKey", safe.mushafThemeKey)
            put("globalHijriOffsetDays", safe.globalHijriOffsetDays)
            put("previousThemeKey", safe.previousThemeKey)
            put("previousThemeJson", safe.previousThemeJson)
            put("themeVersion", safe.themeVersion)
            put("publishedByEmail", safe.publishedByEmail)
            put("publishedAtMs", safe.publishedAtMs)
            put("updatedAtMs", safe.updatedAtMs)
        }.toString()
    }

    fun toFirestoreMap(
        nextVersion: Long,
        adminEmail: String,
        includeCreatedAt: Boolean,
        stampPublishedAt: Boolean
    ): HashMap<String, Any> {
        val safe = normalized()
        return hashMapOf<String, Any>(
            "isPublished" to safe.isPublished,
            "publishedThemeKey" to safe.publishedThemeKey,
            "nameAr" to safe.nameAr,
            "nameEn" to safe.nameEn,
            "greetingAr" to safe.greetingAr,
            "greetingEn" to safe.greetingEn,
            "primaryHex" to safe.primaryHex,
            "secondaryHex" to safe.secondaryHex,
            "backgroundLightHex" to safe.backgroundLightHex,
            "backgroundDarkHex" to safe.backgroundDarkHex,
            "textPrimaryLightHex" to safe.textPrimaryLightHex,
            "textPrimaryDarkHex" to safe.textPrimaryDarkHex,
            "cardSurfaceLightHex" to safe.cardSurfaceLightHex,
            "cardSurfaceDarkHex" to safe.cardSurfaceDarkHex,
            "heroStartHex" to safe.heroStartHex,
            "heroEndHex" to safe.heroEndHex,
            "motifStyle" to safe.motifStyle,
            "navStyle" to safe.navStyle,
            "fontFamilyKey" to safe.fontFamilyKey,
            "fontScale" to safe.fontScale,
            "fontWeightKey" to safe.fontWeightKey,
            "iconStyle" to safe.iconStyle,
            "animationStyle" to safe.animationStyle,
            "cardStyle" to safe.cardStyle,
            "cornerRadiusDp" to safe.cornerRadiusDp,
            "cardElevationDp" to safe.cardElevationDp,
            "cardOpacity" to safe.cardOpacity,
            "mushafBgHex" to safe.mushafBgHex,
            "prayerCardAccentHex" to safe.prayerCardAccentHex,
            "preferredDarkMode" to safe.preferredDarkMode,
            "bannerImageUrl" to safe.bannerImageUrl,
            "logoUrl" to safe.logoUrl,
            "allowUserThemeSelection" to safe.allowUserThemeSelection,
            "autoSeasonalEnabled" to safe.autoSeasonalEnabled,
            "separateMushafThemeEnabled" to safe.separateMushafThemeEnabled,
            "mushafThemeKey" to safe.mushafThemeKey,
            "globalHijriOffsetDays" to safe.globalHijriOffsetDays,
            "previousThemeKey" to safe.previousThemeKey,
            "previousThemeJson" to safe.previousThemeJson,
            "themeVersion" to nextVersion.coerceAtLeast(1L),
            "publishedByEmail" to adminEmail.trim().take(200),
            "updatedAt" to FieldValue.serverTimestamp()
        ).apply {
            if (includeCreatedAt) put("createdAt", FieldValue.serverTimestamp())
            if (stampPublishedAt) put("publishedAt", FieldValue.serverTimestamp())
        }
    }

    companion object {
        const val COLLECTION = "app_settings"
        const val DOC_THEME = "theme"

        private val HEX_REGEX = Regex("^#[0-9A-Fa-f]{6}$")
        private val VALID_MOTIFS = setOf("none", "crescent_lanterns", "stars_geometric", "kaaba_rays", "mosque_arch", "olive_minimal")
        private val VALID_NAVS = setOf("classic", "floating_pill", "accent_bar")
        private val VALID_FONTS = setOf("cairo", "amiri", "scheherazade")
        private val VALID_WEIGHTS = setOf("normal", "medium", "bold")
        private val VALID_ICONS = setOf("rounded", "outlined", "classic")
        private val VALID_ANIMS = setOf("gentle", "sparkles", "crescent_glow", "none")
        private val VALID_CARDS = setOf("rounded", "elevated", "bordered")
        private val VALID_DARK_MODES = setOf("follow", "light", "dark")

        private fun safeHex(value: String, fallback: String): String {
            val trimmed = value.trim()
            return if (HEX_REGEX.matches(trimmed)) trimmed else fallback
        }

        private fun safeOptionalHex(value: String): String {
            val trimmed = value.trim()
            return if (trimmed.isEmpty() || HEX_REGEX.matches(trimmed)) trimmed else ""
        }

        fun fromSeasonDoc(
            season: IslamicSeasonDoc,
            policy: IslamicThemePolicy,
            isPublished: Boolean = true,
            previousThemeKey: String = policy.previousThemeKey,
            previousThemeJson: String = "",
            themeVersion: Long = 1L,
            publishedByEmail: String = "",
            publishedAtMs: Long = 0L
        ): GlobalPublishedTheme {
            val safeSeason = IslamicSeasonResolver.sanitizeSeasonForUi(season)
            return GlobalPublishedTheme(
                isPublished = isPublished,
                publishedThemeKey = safeSeason.seasonKey,
                nameAr = safeSeason.nameAr,
                nameEn = safeSeason.nameEn,
                greetingAr = safeSeason.greetingAr,
                greetingEn = safeSeason.greetingEn,
                primaryHex = safeSeason.primaryHex,
                secondaryHex = safeSeason.secondaryHex,
                backgroundLightHex = safeSeason.backgroundLightHex,
                backgroundDarkHex = safeSeason.backgroundDarkHex,
                textPrimaryLightHex = safeSeason.textPrimaryLightHex,
                textPrimaryDarkHex = safeSeason.textPrimaryDarkHex,
                cardSurfaceLightHex = safeSeason.cardSurfaceLightHex,
                cardSurfaceDarkHex = safeSeason.cardSurfaceDarkHex,
                heroStartHex = safeSeason.heroStartHex,
                heroEndHex = safeSeason.heroEndHex,
                motifStyle = safeSeason.motifStyle,
                navStyle = safeSeason.navStyle,
                fontFamilyKey = safeSeason.fontFamilyKey,
                fontScale = safeSeason.fontScale,
                fontWeightKey = safeSeason.fontWeightKey,
                iconStyle = safeSeason.iconStyle,
                animationStyle = safeSeason.animationStyle,
                cardStyle = safeSeason.cardStyle,
                cornerRadiusDp = safeSeason.cornerRadiusDp,
                cardElevationDp = safeSeason.cardElevationDp,
                cardOpacity = safeSeason.cardOpacity,
                mushafBgHex = safeSeason.mushafBgHex,
                prayerCardAccentHex = safeSeason.prayerCardAccentHex,
                preferredDarkMode = safeSeason.preferredDarkMode,
                bannerImageUrl = safeSeason.bannerImageUrl,
                logoUrl = safeSeason.logoUrl,
                allowUserThemeSelection = policy.allowUserThemeSelection,
                autoSeasonalEnabled = policy.autoSeasonalEnabled,
                separateMushafThemeEnabled = policy.separateMushafThemeEnabled,
                mushafThemeKey = policy.mushafThemeKey,
                globalHijriOffsetDays = policy.globalHijriOffsetDays,
                previousThemeKey = previousThemeKey,
                previousThemeJson = previousThemeJson,
                themeVersion = themeVersion,
                publishedByEmail = publishedByEmail,
                publishedAtMs = publishedAtMs
            ).normalized()
        }

        fun seasonFromSnapshotJson(raw: String): IslamicSeasonDoc? = runCatching {
            if (raw.isBlank()) return@runCatching null
            val o = JSONObject(raw)
            val key = o.optString("publishedThemeKey", "").trim()
            if (key.isBlank()) return@runCatching null
            GlobalPublishedTheme(
                isPublished = true,
                publishedThemeKey = key,
                nameAr = o.optString("nameAr", "ثيم نور الهجرين"),
                nameEn = o.optString("nameEn", "Noor Al-Hijrain Theme"),
                greetingAr = o.optString("greetingAr", ""),
                greetingEn = o.optString("greetingEn", ""),
                primaryHex = o.optString("primaryHex", "#0B6E4F"),
                secondaryHex = o.optString("secondaryHex", "#D4AF37"),
                backgroundLightHex = o.optString("backgroundLightHex", "#FDFBF5"),
                backgroundDarkHex = o.optString("backgroundDarkHex", "#0E1B16"),
                textPrimaryLightHex = o.optString("textPrimaryLightHex", "#14241E"),
                textPrimaryDarkHex = o.optString("textPrimaryDarkHex", "#F4EFE1"),
                cardSurfaceLightHex = o.optString("cardSurfaceLightHex", ""),
                cardSurfaceDarkHex = o.optString("cardSurfaceDarkHex", ""),
                heroStartHex = o.optString("heroStartHex", "#063D2C"),
                heroEndHex = o.optString("heroEndHex", "#0B6E4F"),
                motifStyle = o.optString("motifStyle", "stars_geometric"),
                navStyle = o.optString("navStyle", "classic"),
                fontFamilyKey = o.optString("fontFamilyKey", "cairo"),
                fontScale = o.optDouble("fontScale", 1.0),
                fontWeightKey = o.optString("fontWeightKey", "normal"),
                iconStyle = o.optString("iconStyle", "rounded"),
                animationStyle = o.optString("animationStyle", "gentle"),
                cardStyle = o.optString("cardStyle", "rounded"),
                cornerRadiusDp = o.optLong("cornerRadiusDp", 20L),
                cardElevationDp = o.optLong("cardElevationDp", 2L),
                cardOpacity = o.optDouble("cardOpacity", 1.0),
                mushafBgHex = o.optString("mushafBgHex", ""),
                prayerCardAccentHex = o.optString("prayerCardAccentHex", ""),
                preferredDarkMode = o.optString("preferredDarkMode", "follow"),
                bannerImageUrl = o.optString("bannerImageUrl", ""),
                logoUrl = o.optString("logoUrl", "")
            ).normalized().toSeasonDoc()
        }.getOrNull()

        fun fromJsonString(raw: String): GlobalPublishedTheme? = runCatching {
            val o = JSONObject(raw)
            GlobalPublishedTheme(
                isPublished = o.optBoolean("isPublished", false),
                publishedThemeKey = o.optString("publishedThemeKey", IslamicSeasonPresets.KEY_DEFAULT),
                nameAr = o.optString("nameAr", "الأخضر الزمردي والذهبي"),
                nameEn = o.optString("nameEn", "Emerald & Gold"),
                greetingAr = o.optString("greetingAr", ""),
                greetingEn = o.optString("greetingEn", ""),
                primaryHex = o.optString("primaryHex", "#0B6E4F"),
                secondaryHex = o.optString("secondaryHex", "#D4AF37"),
                backgroundLightHex = o.optString("backgroundLightHex", "#FDFBF5"),
                backgroundDarkHex = o.optString("backgroundDarkHex", "#0E1B16"),
                textPrimaryLightHex = o.optString("textPrimaryLightHex", "#14241E"),
                textPrimaryDarkHex = o.optString("textPrimaryDarkHex", "#F4EFE1"),
                cardSurfaceLightHex = o.optString("cardSurfaceLightHex", ""),
                cardSurfaceDarkHex = o.optString("cardSurfaceDarkHex", ""),
                heroStartHex = o.optString("heroStartHex", "#063D2C"),
                heroEndHex = o.optString("heroEndHex", "#0B6E4F"),
                motifStyle = o.optString("motifStyle", "stars_geometric"),
                navStyle = o.optString("navStyle", "classic"),
                fontFamilyKey = o.optString("fontFamilyKey", "cairo"),
                fontScale = o.optDouble("fontScale", 1.0),
                fontWeightKey = o.optString("fontWeightKey", "normal"),
                iconStyle = o.optString("iconStyle", "rounded"),
                animationStyle = o.optString("animationStyle", "gentle"),
                cardStyle = o.optString("cardStyle", "rounded"),
                cornerRadiusDp = o.optLong("cornerRadiusDp", 20L),
                cardElevationDp = o.optLong("cardElevationDp", 2L),
                cardOpacity = o.optDouble("cardOpacity", 1.0),
                mushafBgHex = o.optString("mushafBgHex", ""),
                prayerCardAccentHex = o.optString("prayerCardAccentHex", ""),
                preferredDarkMode = o.optString("preferredDarkMode", "follow"),
                bannerImageUrl = o.optString("bannerImageUrl", ""),
                logoUrl = o.optString("logoUrl", ""),
                allowUserThemeSelection = o.optBoolean("allowUserThemeSelection", true),
                autoSeasonalEnabled = o.optBoolean("autoSeasonalEnabled", true),
                separateMushafThemeEnabled = o.optBoolean("separateMushafThemeEnabled", false),
                mushafThemeKey = o.optString("mushafThemeKey", "calm_reading"),
                globalHijriOffsetDays = o.optInt("globalHijriOffsetDays", 0),
                previousThemeKey = o.optString("previousThemeKey", IslamicSeasonPresets.KEY_DEFAULT),
                previousThemeJson = o.optString("previousThemeJson", ""),
                themeVersion = o.optLong("themeVersion", 1L).coerceAtLeast(1L),
                publishedByEmail = o.optString("publishedByEmail", ""),
                publishedAtMs = o.optLong("publishedAtMs", 0L),
                updatedAtMs = o.optLong("updatedAtMs", 0L)
            ).normalized()
        }.getOrNull()

        fun fromSnapshot(snap: DocumentSnapshot): GlobalPublishedTheme? {
            if (!snap.exists()) return null
            val publishedTs = snap.getTimestamp("publishedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val updatedTs = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            return GlobalPublishedTheme(
                isPublished = snap.getBoolean("isPublished") ?: false,
                publishedThemeKey = snap.getString("publishedThemeKey").orEmpty().ifBlank { IslamicSeasonPresets.KEY_DEFAULT },
                nameAr = snap.getString("nameAr").orEmpty().ifBlank { "الأخضر الزمردي والذهبي" },
                nameEn = snap.getString("nameEn").orEmpty().ifBlank { "Emerald & Gold" },
                greetingAr = snap.getString("greetingAr").orEmpty(),
                greetingEn = snap.getString("greetingEn").orEmpty(),
                primaryHex = snap.getString("primaryHex").orEmpty().ifBlank { "#0B6E4F" },
                secondaryHex = snap.getString("secondaryHex").orEmpty().ifBlank { "#D4AF37" },
                backgroundLightHex = snap.getString("backgroundLightHex").orEmpty().ifBlank { "#FDFBF5" },
                backgroundDarkHex = snap.getString("backgroundDarkHex").orEmpty().ifBlank { "#0E1B16" },
                textPrimaryLightHex = snap.getString("textPrimaryLightHex").orEmpty().ifBlank { "#14241E" },
                textPrimaryDarkHex = snap.getString("textPrimaryDarkHex").orEmpty().ifBlank { "#F4EFE1" },
                cardSurfaceLightHex = snap.getString("cardSurfaceLightHex").orEmpty(),
                cardSurfaceDarkHex = snap.getString("cardSurfaceDarkHex").orEmpty(),
                heroStartHex = snap.getString("heroStartHex").orEmpty().ifBlank { "#063D2C" },
                heroEndHex = snap.getString("heroEndHex").orEmpty().ifBlank { "#0B6E4F" },
                motifStyle = snap.getString("motifStyle").orEmpty().ifBlank { "stars_geometric" },
                navStyle = snap.getString("navStyle").orEmpty().ifBlank { "classic" },
                fontFamilyKey = snap.getString("fontFamilyKey").orEmpty().ifBlank { "cairo" },
                fontScale = (snap.get("fontScale") as? Number)?.toDouble() ?: 1.0,
                fontWeightKey = snap.getString("fontWeightKey").orEmpty().ifBlank { "normal" },
                iconStyle = snap.getString("iconStyle").orEmpty().ifBlank { "rounded" },
                animationStyle = snap.getString("animationStyle").orEmpty().ifBlank { "gentle" },
                cardStyle = snap.getString("cardStyle").orEmpty().ifBlank { "rounded" },
                cornerRadiusDp = (snap.get("cornerRadiusDp") as? Number)?.toLong() ?: 20L,
                cardElevationDp = (snap.get("cardElevationDp") as? Number)?.toLong() ?: 2L,
                cardOpacity = (snap.get("cardOpacity") as? Number)?.toDouble() ?: 1.0,
                mushafBgHex = snap.getString("mushafBgHex").orEmpty(),
                prayerCardAccentHex = snap.getString("prayerCardAccentHex").orEmpty(),
                preferredDarkMode = snap.getString("preferredDarkMode").orEmpty().ifBlank { "follow" },
                bannerImageUrl = snap.getString("bannerImageUrl").orEmpty(),
                logoUrl = snap.getString("logoUrl").orEmpty(),
                allowUserThemeSelection = snap.getBoolean("allowUserThemeSelection") ?: true,
                autoSeasonalEnabled = snap.getBoolean("autoSeasonalEnabled") ?: true,
                separateMushafThemeEnabled = snap.getBoolean("separateMushafThemeEnabled") ?: false,
                mushafThemeKey = snap.getString("mushafThemeKey").orEmpty().ifBlank { "calm_reading" },
                globalHijriOffsetDays = (snap.get("globalHijriOffsetDays") as? Number)?.toInt() ?: 0,
                previousThemeKey = snap.getString("previousThemeKey").orEmpty().ifBlank { IslamicSeasonPresets.KEY_DEFAULT },
                previousThemeJson = snap.getString("previousThemeJson").orEmpty(),
                themeVersion = ((snap.get("themeVersion") as? Number)?.toLong() ?: 1L).coerceAtLeast(1L),
                publishedByEmail = snap.getString("publishedByEmail").orEmpty(),
                publishedAtMs = publishedTs?.toDate()?.time ?: 0L,
                updatedAtMs = updatedTs?.toDate()?.time ?: 0L
            ).normalized()
        }
    }
}

/**
 * Offline-first local cache + public real-time Firestore listener for `app_settings/theme`.
 * Works identically for BOTH guests (unauthenticated) and signed-in users.
 */
object GlobalPublishedThemeStore {
    private const val FILE_NAME = "global_published_theme.json"
    private val lock = Any()

    @Volatile
    private var cacheFile: File? = null

    private val _theme = MutableStateFlow<GlobalPublishedTheme?>(null)
    val theme: StateFlow<GlobalPublishedTheme?> = _theme.asStateFlow()

    private val _syncInfo = MutableStateFlow(ThemeSyncInfo())
    val syncInfo: StateFlow<ThemeSyncInfo> = _syncInfo.asStateFlow()

    fun init(context: Context) {
        val target = File(context.applicationContext.filesDir, FILE_NAME)
        synchronized(lock) {
            if (cacheFile?.absolutePath == target.absolutePath) return
            cacheFile = target
            if (target.exists()) {
                val restored = GlobalPublishedTheme.fromJsonString(runCatching { target.readText() }.getOrDefault(""))
                if (restored != null) {
                    _theme.value = restored
                    _syncInfo.value = ThemeSyncInfo(
                        status = ThemeSyncStatus.OFFLINE_CACHE,
                        lastSyncedAtMs = restored.updatedAtMs,
                        isFromCache = true
                    )
                }
            }
        }
    }

    internal fun initForTest(file: File, initial: GlobalPublishedTheme? = null) {
        synchronized(lock) {
            cacheFile = file
            val safe = initial?.normalized()
            _theme.value = safe
            _syncInfo.value = if (safe != null) {
                ThemeSyncInfo(status = ThemeSyncStatus.OFFLINE_CACHE, lastSyncedAtMs = safe.updatedAtMs, isFromCache = true)
            } else ThemeSyncInfo()
            if (safe != null) writeLocked(file, safe) else runCatching { file.delete() }
        }
    }

    /**
     * Applies [next] locally. Confirmed server snapshots always apply when
     * `next.themeVersion >= current.themeVersion`, preventing stale client clocks from blocking updates.
     */
    fun applyLocal(
        next: GlobalPublishedTheme,
        fromServer: Boolean = false,
        force: Boolean = false
    ): Boolean {
        val safe = next.normalized()
        synchronized(lock) {
            val current = _theme.value
            val shouldAccept = when {
                force -> true
                current == null -> true
                fromServer && safe.themeVersion >= current.themeVersion -> true
                safe.themeVersion > current.themeVersion -> true
                safe.themeVersion == current.themeVersion && safe.updatedAtMs >= current.updatedAtMs -> true
                else -> false
            }
            if (!shouldAccept) return false
            _theme.value = safe
            cacheFile?.let { writeLocked(it, safe) }
            // Keep policy store's shared flags aligned without overwriting newer local policy edits
            IslamicThemePolicyStore.syncFlagsFromPublishedTheme(safe)
            return true
        }
    }

    fun observeRealtime(db: FirebaseFirestore): ListenerRegistration {
        _syncInfo.value = _syncInfo.value.copy(status = ThemeSyncStatus.SYNCING, errorMessage = "")
        return db.collection(GlobalPublishedTheme.COLLECTION)
            .document(GlobalPublishedTheme.DOC_THEME)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                if (error != null) {
                    _syncInfo.value = _syncInfo.value.copy(
                        status = if (_theme.value != null) ThemeSyncStatus.OFFLINE_CACHE else ThemeSyncStatus.ERROR,
                        errorMessage = error.message.orEmpty()
                    )
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener
                val fromCache = snap.metadata.isFromCache
                if (!snap.exists()) {
                    _syncInfo.value = ThemeSyncInfo(
                        status = if (fromCache) ThemeSyncStatus.OFFLINE_CACHE else ThemeSyncStatus.SYNCED_LIVE,
                        lastSyncedAtMs = System.currentTimeMillis(),
                        isFromCache = fromCache
                    )
                    return@addSnapshotListener
                }
                val loaded = GlobalPublishedTheme.fromSnapshot(snap) ?: return@addSnapshotListener
                applyLocal(loaded, fromServer = !fromCache, force = !fromCache)
                _syncInfo.value = ThemeSyncInfo(
                    status = if (fromCache) ThemeSyncStatus.OFFLINE_CACHE else ThemeSyncStatus.SYNCED_LIVE,
                    lastSyncedAtMs = System.currentTimeMillis(),
                    isFromCache = fromCache
                )
            }
    }

    suspend fun syncFromFirestore(db: FirebaseFirestore): GlobalPublishedTheme? = try {
        _syncInfo.value = _syncInfo.value.copy(status = ThemeSyncStatus.SYNCING, errorMessage = "")
        val snap = db.collection(GlobalPublishedTheme.COLLECTION)
            .document(GlobalPublishedTheme.DOC_THEME)
            .get()
            .await()
        val fromCache = snap.metadata.isFromCache
        val loaded = GlobalPublishedTheme.fromSnapshot(snap)
        if (loaded != null) {
            applyLocal(loaded, fromServer = !fromCache, force = !fromCache)
        }
        _syncInfo.value = ThemeSyncInfo(
            status = if (fromCache) ThemeSyncStatus.OFFLINE_CACHE else ThemeSyncStatus.SYNCED_LIVE,
            lastSyncedAtMs = System.currentTimeMillis(),
            isFromCache = fromCache
        )
        _theme.value
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        _syncInfo.value = _syncInfo.value.copy(
            status = if (_theme.value != null) ThemeSyncStatus.OFFLINE_CACHE else ThemeSyncStatus.ERROR,
            errorMessage = e.message.orEmpty()
        )
        null
    }

    suspend fun publishToFirestore(
        db: FirebaseFirestore,
        season: IslamicSeasonDoc,
        policy: IslamicThemePolicy,
        adminEmail: String
    ): Result<GlobalPublishedTheme> = try {
        val ref = db.collection(GlobalPublishedTheme.COLLECTION).document(GlobalPublishedTheme.DOC_THEME)
        val existingSnap = ref.get().await()
        val existing = GlobalPublishedTheme.fromSnapshot(existingSnap)
        val nextVersion = maxOf(
            existing?.themeVersion ?: 0L,
            _theme.value?.themeVersion ?: 0L
        ) + 1L

        val prevKey = existing?.publishedThemeKey?.takeIf { existing.isPublished && it.isNotBlank() }
            ?: policy.previousThemeKey.ifBlank { IslamicSeasonPresets.KEY_DEFAULT }
        val prevJson = existing?.takeIf { it.isPublished }?.toThemeSnapshotJson()
            ?: existing?.previousThemeJson.orEmpty()

        val candidate = GlobalPublishedTheme.fromSeasonDoc(
            season = season,
            policy = policy,
            isPublished = true,
            previousThemeKey = prevKey,
            previousThemeJson = prevJson,
            themeVersion = nextVersion,
            publishedByEmail = adminEmail,
            publishedAtMs = System.currentTimeMillis()
        )
        val payload = candidate.toFirestoreMap(
            nextVersion = nextVersion,
            adminEmail = adminEmail,
            includeCreatedAt = !existingSnap.exists(),
            stampPublishedAt = true
        )
        if (!existingSnap.exists()) {
            ref.set(payload).await()
        } else {
            ref.set(payload, SetOptions.merge()).await()
        }
        val confirmed = candidate.copy(updatedAtMs = System.currentTimeMillis())
        applyLocal(confirmed, fromServer = true, force = true)
        _syncInfo.value = ThemeSyncInfo(
            status = ThemeSyncStatus.SYNCED_LIVE,
            lastSyncedAtMs = confirmed.updatedAtMs,
            isFromCache = false
        )
        Result.success(confirmed)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        _syncInfo.value = _syncInfo.value.copy(
            status = ThemeSyncStatus.ERROR,
            errorMessage = e.message.orEmpty()
        )
        Result.failure(e)
    }

    suspend fun unpublishInFirestore(
        db: FirebaseFirestore,
        policy: IslamicThemePolicy,
        adminEmail: String
    ): Result<GlobalPublishedTheme> = try {
        val ref = db.collection(GlobalPublishedTheme.COLLECTION).document(GlobalPublishedTheme.DOC_THEME)
        val existingSnap = ref.get().await()
        val existing = GlobalPublishedTheme.fromSnapshot(existingSnap)
        val nextVersion = maxOf(
            existing?.themeVersion ?: 0L,
            _theme.value?.themeVersion ?: 0L
        ) + 1L
        val base = existing ?: GlobalPublishedTheme.fromSeasonDoc(
            season = IslamicSeasonPresets.defaultSeason,
            policy = policy,
            isPublished = false,
            themeVersion = nextVersion,
            publishedByEmail = adminEmail
        )
        val unpublished = base.copy(
            isPublished = false,
            previousThemeKey = existing?.takeIf { it.isPublished }?.publishedThemeKey ?: base.previousThemeKey,
            previousThemeJson = existing?.takeIf { it.isPublished }?.toThemeSnapshotJson() ?: base.previousThemeJson,
            themeVersion = nextVersion,
            publishedByEmail = adminEmail.trim().take(200),
            updatedAtMs = System.currentTimeMillis()
        )
        val payload = unpublished.toFirestoreMap(
            nextVersion = nextVersion,
            adminEmail = adminEmail,
            includeCreatedAt = !existingSnap.exists(),
            stampPublishedAt = !existingSnap.exists()
        )
        if (!existingSnap.exists()) {
            ref.set(payload).await()
        } else {
            ref.set(payload, SetOptions.merge()).await()
        }
        applyLocal(unpublished, fromServer = true, force = true)
        _syncInfo.value = ThemeSyncInfo(
            status = ThemeSyncStatus.SYNCED_LIVE,
            lastSyncedAtMs = unpublished.updatedAtMs,
            isFromCache = false
        )
        Result.success(unpublished)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        _syncInfo.value = _syncInfo.value.copy(
            status = ThemeSyncStatus.ERROR,
            errorMessage = e.message.orEmpty()
        )
        Result.failure(e)
    }

    suspend fun restorePreviousInFirestore(
        db: FirebaseFirestore,
        policy: IslamicThemePolicy,
        allSeasons: List<IslamicSeasonDoc>,
        adminEmail: String
    ): Result<GlobalPublishedTheme> {
        val current = _theme.value
        val restoredSeason = current?.previousThemeJson
            ?.let { GlobalPublishedTheme.seasonFromSnapshotJson(it) }
            ?: run {
                val targetKey = current?.previousThemeKey?.ifBlank { policy.previousThemeKey }
                    ?: policy.previousThemeKey.ifBlank { IslamicSeasonPresets.KEY_DEFAULT }
                if (targetKey == IslamicSeasonPresets.KEY_DEFAULT) {
                    IslamicSeasonPresets.defaultSeason
                } else {
                    allSeasons.firstOrNull { it.seasonKey == targetKey }
                        ?: IslamicSeasonPresets.allPresets.firstOrNull { it.seasonKey == targetKey }
                        ?: IslamicSeasonPresets.defaultSeason
                }
            }
        return publishToFirestore(db, restoredSeason, policy, adminEmail)
    }

    suspend fun syncPolicyFlagsToFirestore(
        db: FirebaseFirestore,
        policy: IslamicThemePolicy,
        adminEmail: String
    ): Result<GlobalPublishedTheme> = try {
        val ref = db.collection(GlobalPublishedTheme.COLLECTION).document(GlobalPublishedTheme.DOC_THEME)
        val existingSnap = ref.get().await()
        val existing = GlobalPublishedTheme.fromSnapshot(existingSnap)
        val nextVersion = maxOf(
            existing?.themeVersion ?: 0L,
            _theme.value?.themeVersion ?: 0L
        ) + 1L
        val base = existing ?: GlobalPublishedTheme.fromSeasonDoc(
            season = IslamicSeasonPresets.defaultSeason,
            policy = policy,
            isPublished = false,
            themeVersion = nextVersion,
            publishedByEmail = adminEmail
        )
        val updated = base.copy(
            allowUserThemeSelection = policy.allowUserThemeSelection,
            autoSeasonalEnabled = policy.autoSeasonalEnabled,
            separateMushafThemeEnabled = policy.separateMushafThemeEnabled,
            mushafThemeKey = policy.mushafThemeKey,
            globalHijriOffsetDays = policy.globalHijriOffsetDays,
            themeVersion = nextVersion,
            publishedByEmail = adminEmail.trim().take(200),
            updatedAtMs = System.currentTimeMillis()
        )
        val payload = updated.toFirestoreMap(
            nextVersion = nextVersion,
            adminEmail = adminEmail,
            includeCreatedAt = !existingSnap.exists(),
            stampPublishedAt = !existingSnap.exists()
        )
        if (!existingSnap.exists()) {
            ref.set(payload).await()
        } else {
            ref.set(payload, SetOptions.merge()).await()
        }
        applyLocal(updated, fromServer = true, force = true)
        _syncInfo.value = ThemeSyncInfo(
            status = ThemeSyncStatus.SYNCED_LIVE,
            lastSyncedAtMs = updated.updatedAtMs,
            isFromCache = false
        )
        Result.success(updated)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun writeLocked(file: File, theme: GlobalPublishedTheme) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(theme.toJsonString())
        }
    }
}
