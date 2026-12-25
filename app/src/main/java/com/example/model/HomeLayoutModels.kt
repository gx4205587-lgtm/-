package com.example.model

import androidx.annotation.Keep
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * All 12 reorderable, resizable, toggleable Home Screen tiles.
 */
enum class HomeTileKey(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val defaultSize: HomeTileSize,
    val supportsHalfWidth: Boolean = true,
    val defaultVisible: Boolean = true
) {
    PRAYER_TIMES(
        id = "prayer_times",
        titleAr = "مواقيت الصلاة",
        titleEn = "Prayer Times",
        descriptionAr = "الصلاة القادمة والعداد التنازلي والصلوات الخمس",
        descriptionEn = "Next prayer countdown & daily prayer times",
        defaultSize = HomeTileSize.LARGE,
        supportsHalfWidth = false
    ),
    WEATHER(
        id = "weather",
        titleAr = "الطقس",
        titleEn = "Weather",
        descriptionAr = "درجة الحرارة وحالة الجو والتوقعات",
        descriptionEn = "Temperature, conditions & forecast",
        defaultSize = HomeTileSize.WIDE,
        supportsHalfWidth = true
    ),
    SMART_MUSHAF(
        id = "smart_mushaf",
        titleAr = "المصحف الذكي",
        titleEn = "Smart Mushaf",
        descriptionAr = "بطاقة دخول سريعة لقراءة القرآن والتفسير",
        descriptionEn = "Quick entry to Quran reading & Tafsir",
        defaultSize = HomeTileSize.LARGE,
        supportsHalfWidth = true
    ),
    LAST_READING(
        id = "last_reading",
        titleAr = "آخر قراءة",
        titleEn = "Last Reading",
        descriptionAr = "متابعة آخر موضع قراءة واستماع محفوظ",
        descriptionEn = "Resume your last reading & listening position",
        defaultSize = HomeTileSize.MEDIUM,
        supportsHalfWidth = true
    ),
    RECITERS(
        id = "reciters",
        titleAr = "القراء",
        titleEn = "Reciters",
        descriptionAr = "مكتبة القراء والتلاوات والتنزيلات",
        descriptionEn = "Quran reciters, streaming & downloads",
        defaultSize = HomeTileSize.MEDIUM,
        supportsHalfWidth = true
    ),
    RADIO(
        id = "radio",
        titleAr = "الإذاعات",
        titleEn = "Radio",
        descriptionAr = "الإذاعات القرآنية المباشرة والمحلية",
        descriptionEn = "Live & offline Islamic radio stations",
        defaultSize = HomeTileSize.MEDIUM,
        supportsHalfWidth = true
    ),
    AZKAR(
        id = "azkar",
        titleAr = "الأذكار",
        titleEn = "Azkar",
        descriptionAr = "أذكار الصباح والمساء والنوم والمقترح الحالي",
        descriptionEn = "Morning, evening & sleep remembrance",
        defaultSize = HomeTileSize.MEDIUM,
        supportsHalfWidth = true
    ),
    QIBLA(
        id = "qibla",
        titleAr = "القبلة",
        titleEn = "Qibla",
        descriptionAr = "اتجاه القبلة والبوصلة للموقع الحالي",
        descriptionEn = "Qibla compass bearing for active city",
        defaultSize = HomeTileSize.MEDIUM,
        supportsHalfWidth = true
    ),
    KHATMAH(
        id = "khatmah",
        titleAr = "الختمة القرآنية",
        titleEn = "Quran Khatmah",
        descriptionAr = "تقدم الورد اليومي ونسبة إنجاز الختمة",
        descriptionEn = "Daily wird progress & khatmah tracker",
        defaultSize = HomeTileSize.MEDIUM,
        supportsHalfWidth = true
    ),
    ALERTS(
        id = "alerts",
        titleAr = "التنبيهات",
        titleEn = "Alerts",
        descriptionAr = "إعلانات التطبيق وتنبيهات الإدارة",
        descriptionEn = "Announcements & important alerts",
        defaultSize = HomeTileSize.MEDIUM,
        supportsHalfWidth = true
    ),
    OCCASIONS(
        id = "occasions",
        titleAr = "المناسبات الإسلامية",
        titleEn = "Islamic Occasions",
        descriptionAr = "عداد رمضان والمواسم الإسلامية والتقويم الهجري",
        descriptionEn = "Ramadan countdown, seasons & Hijri calendar",
        defaultSize = HomeTileSize.MEDIUM,
        supportsHalfWidth = true
    ),
    BOOKS_TAFSIR(
        id = "books_tafsir",
        titleAr = "الكتب والتفسير",
        titleEn = "Books & Tafsir",
        descriptionAr = "المكتبة الإسلامية والتفاسير وموسوعة الحديث",
        descriptionEn = "Islamic library, Tafsir & Hadith encyclopedia",
        defaultSize = HomeTileSize.MEDIUM,
        supportsHalfWidth = true
    );

    companion object {
        val ALL_IDS: Set<String> = entries.map { it.id }.toSet()
        fun fromId(id: String): HomeTileKey? = entries.firstOrNull { it.id == id }
    }
}

enum class HomeTileSize(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val spansFullWidth: Boolean,
    val heightMultiplier: Float
) {
    SMALL("small", "صغير", "Small", spansFullWidth = false, heightMultiplier = 0.82f),
    MEDIUM("medium", "متوسط", "Medium", spansFullWidth = false, heightMultiplier = 1.0f),
    LARGE("large", "كبير", "Large", spansFullWidth = true, heightMultiplier = 1.15f),
    WIDE("wide", "عريض بعرض الشاشة", "Full Width", spansFullWidth = true, heightMultiplier = 0.96f),
    FULL_HEIGHT("full_height", "بطاقة كاملة الارتفاع", "Full Height", spansFullWidth = true, heightMultiplier = 1.40f);

    companion object {
        fun fromId(id: String): HomeTileSize = entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class HomeLayoutTemplateKey(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String
) {
    LUXURY_ISLAMIC(
        id = "luxury_islamic",
        titleAr = "تصميم إسلامي فاخر",
        titleEn = "Luxury Islamic",
        descriptionAr = "زمردي وذهبي فخم مع بطاقات بارزة وزخارف هادئة",
        descriptionEn = "Emerald & gold luxury with subtle geometric motifs"
    ),
    MODERN_MINIMAL(
        id = "modern_minimal",
        titleAr = "تصميم عصري بسيط",
        titleEn = "Modern Minimal",
        descriptionAr = "مساحات بيضاء نظيفة وتركيز واضح على الأساسيات",
        descriptionEn = "Clean minimalist cards focused on essentials"
    ),
    LARGE_COMFORTABLE(
        id = "large_comfortable",
        titleAr = "تصميم كبير ومريح",
        titleEn = "Large & Comfortable",
        descriptionAr = "خطوط وأزرار وبطاقات كبيرة مثالية للقراءة المريحة",
        descriptionEn = "Extra-large typography, cards & easy touch targets"
    ),
    MULTI_CARD_GRID(
        id = "multi_card_grid",
        titleAr = "تصميم شبكي متعدد البطاقات",
        titleEn = "Multi-Card Grid",
        descriptionAr = "بطاقتان متجاورتان للوصول السريع لجميع الأقسام",
        descriptionEn = "Two-column grid displaying many shortcuts at once"
    ),
    COMPACT_INFO(
        id = "compact_info",
        titleAr = "تصميم مضغوط يعرض معلومات أكثر",
        titleEn = "Compact Info",
        descriptionAr = "مسافات مختصرة وعرض أكبر قدر من المعلومات في شاشة واحدة",
        descriptionEn = "Tight spacing showing more information per screen"
    ),
    CUSTOM(
        id = "custom",
        titleAr = "تصميم مخصص بالكامل",
        titleEn = "Fully Custom",
        descriptionAr = "ترتيب وأحجام وألوان مخصصة حسب اختيارك",
        descriptionEn = "Your personalized tile order, sizes & colors"
    );

    companion object {
        val ALL_IDS: Set<String> = entries.map { it.id }.toSet()
        fun fromId(id: String): HomeLayoutTemplateKey = entries.firstOrNull { it.id == id } ?: LUXURY_ISLAMIC
    }
}

enum class HomeIconStyle(
    val id: String,
    val titleAr: String,
    val titleEn: String
) {
    ROUNDED("rounded", "دائرية ناعمة", "Rounded"),
    OUTLINED("outlined", "محددة بإطار", "Outlined"),
    CLASSIC("classic", "كلاسيكية", "Classic");

    companion object {
        fun fromId(id: String): HomeIconStyle = entries.firstOrNull { it.id == id } ?: ROUNDED
    }
}

enum class HomeSpacingOption(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val sectionGapDp: Float,
    val horizontalPaddingDp: Float,
    val cardPaddingDp: Float
) {
    COMPACT("compact", "مضغوطة", "Compact", 12f, 14f, 14f),
    NORMAL("normal", "متوازنة", "Normal", 18f, 18f, 18f),
    SPACIOUS("spacious", "واسعة ومريحة", "Spacious", 24f, 20f, 22f);

    companion object {
        fun fromId(id: String): HomeSpacingOption = entries.firstOrNull { it.id == id } ?: SPACIOUS
    }
}

enum class HomeBackgroundOption(
    val id: String,
    val titleAr: String,
    val titleEn: String
) {
    GEOMETRIC_ISLAMIC("geometric_islamic", "زخارف إسلامية", "Islamic Geometric"),
    GOLD_AMBIENT("gold_ambient", "وهج ذهبي هادئ", "Gold Ambient"),
    SOFT_GRADIENT("soft_gradient", "تدرّج لوني ناعم", "Soft Gradient"),
    PLAIN("plain", "خلفية سادة", "Plain Clean");

    companion object {
        fun fromId(id: String): HomeBackgroundOption = entries.firstOrNull { it.id == id } ?: GEOMETRIC_ISLAMIC
    }
}

data class HomeColorPalettePreset(
    val key: String,
    val titleAr: String,
    val titleEn: String,
    val primaryHex: String,
    val secondaryHex: String,
    val bgLightHex: String,
    val bgDarkHex: String,
    val heroStartHex: String,
    val heroEndHex: String,
    val preferredMode: String = "follow" // follow | light | dark
)

object HomeColorPalettes {
    const val KEY_EMERALD_GOLD = "emerald_gold"
    const val KEY_LIGHT_GREEN = "light_green"
    const val KEY_WHITE_GOLD = "white_gold"
    const val KEY_CALM_BLUE = "calm_blue"
    const val KEY_DARK_MODE = "dark_mode"
    const val KEY_LIGHT_MODE = "light_mode"
    const val KEY_SEASONAL = "seasonal"
    const val KEY_CUSTOM = "custom"

    val all: List<HomeColorPalettePreset> = listOf(
        HomeColorPalettePreset(
            key = KEY_EMERALD_GOLD,
            titleAr = "الأخضر والذهبي",
            titleEn = "Emerald & Gold",
            primaryHex = "#0B6E4F",
            secondaryHex = "#D4AF37",
            bgLightHex = "#FAF8F2",
            bgDarkHex = "#071913",
            heroStartHex = "#062B20",
            heroEndHex = "#0B6E4F",
            preferredMode = "follow"
        ),
        HomeColorPalettePreset(
            key = KEY_LIGHT_GREEN,
            titleAr = "الأخضر الفاتح",
            titleEn = "Light Green",
            primaryHex = "#2E8B57",
            secondaryHex = "#C9A227",
            bgLightHex = "#F3FAF6",
            bgDarkHex = "#0C1F17",
            heroStartHex = "#1B5E3F",
            heroEndHex = "#2E8B57",
            preferredMode = "light"
        ),
        HomeColorPalettePreset(
            key = KEY_WHITE_GOLD,
            titleAr = "الأبيض والذهبي",
            titleEn = "White & Gold",
            primaryHex = "#9B7B1E",
            secondaryHex = "#D4AF37",
            bgLightHex = "#FFFFFF",
            bgDarkHex = "#18150D",
            heroStartHex = "#4E3E11",
            heroEndHex = "#8C6D1F",
            preferredMode = "light"
        ),
        HomeColorPalettePreset(
            key = KEY_CALM_BLUE,
            titleAr = "الأزرق الهادئ",
            titleEn = "Calm Blue",
            primaryHex = "#1D5B79",
            secondaryHex = "#D4B05B",
            bgLightHex = "#F3F8FB",
            bgDarkHex = "#091720",
            heroStartHex = "#0F3448",
            heroEndHex = "#1D5B79",
            preferredMode = "follow"
        ),
        HomeColorPalettePreset(
            key = KEY_DARK_MODE,
            titleAr = "الوضع الداكن",
            titleEn = "Dark Mode",
            primaryHex = "#16805E",
            secondaryHex = "#E0BE58",
            bgLightHex = "#0A1B15",
            bgDarkHex = "#06130F",
            heroStartHex = "#051912",
            heroEndHex = "#0E4C37",
            preferredMode = "dark"
        ),
        HomeColorPalettePreset(
            key = KEY_LIGHT_MODE,
            titleAr = "الوضع الفاتح",
            titleEn = "Light Mode",
            primaryHex = "#0B6E4F",
            secondaryHex = "#C8A12F",
            bgLightHex = "#FCFBF7",
            bgDarkHex = "#0A1D16",
            heroStartHex = "#084431",
            heroEndHex = "#0F7957",
            preferredMode = "light"
        ),
        HomeColorPalettePreset(
            key = KEY_SEASONAL,
            titleAr = "ثيمات موسمية",
            titleEn = "Seasonal Themes",
            primaryHex = "#0B6E4F",
            secondaryHex = "#D4AF37",
            bgLightHex = "#FAF8F2",
            bgDarkHex = "#071913",
            heroStartHex = "#062B20",
            heroEndHex = "#0B6E4F",
            preferredMode = "follow"
        ),
        HomeColorPalettePreset(
            key = KEY_CUSTOM,
            titleAr = "ألوان مخصصة",
            titleEn = "Custom Colors",
            primaryHex = "#0B6E4F",
            secondaryHex = "#D4AF37",
            bgLightHex = "#FAF8F2",
            bgDarkHex = "#071913",
            heroStartHex = "#062B20",
            heroEndHex = "#0B6E4F",
            preferredMode = "follow"
        )
    )

    val swatchChoices: List<String> = listOf(
        "#0B6E4F", "#1B5E3F", "#2E8B57", "#1D5B79",
        "#274C77", "#6B4E71", "#8C3B3B", "#9B7B1E",
        "#D4AF37", "#C9A227", "#B87333", "#1F2937"
    )

    val bgLightSwatches: List<String> = listOf(
        "#FAF8F2", "#FFFFFF", "#F3FAF6", "#F3F8FB", "#FBF6F0", "#F4F5F7"
    )

    val bgDarkSwatches: List<String> = listOf(
        "#071913", "#091720", "#111827", "#18150D", "#12101A", "#0D1117"
    )

    fun byKey(key: String): HomeColorPalettePreset =
        all.firstOrNull { it.key == key } ?: all.first()

    fun isValidHex(hex: String): Boolean = Regex("^#[0-9A-Fa-f]{6}$").matches(hex.trim())

    fun normalizeHex(hex: String, fallback: String): String {
        val cleaned = hex.trim().let { if (it.startsWith("#")) it else "#$it" }.uppercase()
        return if (isValidHex(cleaned)) cleaned else fallback
    }

    /**
     * Applies the chosen palette/custom colors on top of the active seasonal theme doc so ALL
     * screens (not just Home) consistently reflect the user's chosen colors, font, and icons.
     */
    fun applyOverlayToSeason(
        baseSeason: IslamicSeasonDoc,
        layout: HomeLayoutConfig
    ): IslamicSeasonDoc {
        if (layout.colorPaletteKey == KEY_SEASONAL) {
            return baseSeason.copy(
                iconStyle = layout.iconStyle
            )
        }
        val preset = byKey(layout.colorPaletteKey)
        val primary = if (layout.colorPaletteKey == KEY_CUSTOM) {
            normalizeHex(layout.customPrimaryHex, preset.primaryHex)
        } else preset.primaryHex
        val secondary = if (layout.colorPaletteKey == KEY_CUSTOM) {
            normalizeHex(layout.customSecondaryHex, preset.secondaryHex)
        } else preset.secondaryHex
        val bgLight = if (layout.colorPaletteKey == KEY_CUSTOM) {
            normalizeHex(layout.customBgLightHex, preset.bgLightHex)
        } else preset.bgLightHex
        val bgDark = if (layout.colorPaletteKey == KEY_CUSTOM) {
            normalizeHex(layout.customBgDarkHex, preset.bgDarkHex)
        } else preset.bgDarkHex
        val heroStart = if (layout.colorPaletteKey == KEY_CUSTOM) primary else preset.heroStartHex
        val heroEnd = if (layout.colorPaletteKey == KEY_CUSTOM) primary else preset.heroEndHex

        val effectiveKey = if (layout.colorPaletteKey == KEY_EMERALD_GOLD && baseSeason.seasonKey == IslamicSeasonPresets.KEY_DEFAULT) {
            IslamicSeasonPresets.KEY_DEFAULT
        } else {
            "user_palette_${layout.colorPaletteKey}"
        }

        return baseSeason.copy(
            seasonKey = effectiveKey,
            primaryHex = primary,
            secondaryHex = secondary,
            backgroundLightHex = bgLight,
            backgroundDarkHex = bgDark,
            heroStartHex = heroStart,
            heroEndHex = heroEnd,
            iconStyle = layout.iconStyle
        )
    }
}

@Keep
data class HomeTileConfig(
    val key: String = HomeTileKey.PRAYER_TIMES.id,
    val visible: Boolean = true,
    val size: String = HomeTileSize.MEDIUM.id,
    val order: Int = 0
) {
    fun tileKeyOrNull(): HomeTileKey? = HomeTileKey.fromId(key)
    fun sizeEnum(): HomeTileSize = HomeTileSize.fromId(size)
}

@Keep
data class HomeLayoutConfig(
    val templateKey: String = HomeLayoutTemplateKey.LUXURY_ISLAMIC.id,
    val tiles: List<HomeTileConfig> = HomeLayoutDefaults.defaultTiles(),
    val colorPaletteKey: String = HomeColorPalettes.KEY_EMERALD_GOLD,
    val customPrimaryHex: String = "#0B6E4F",
    val customSecondaryHex: String = "#D4AF37",
    val customBgLightHex: String = "#FAF8F2",
    val customBgDarkHex: String = "#071913",
    val themeModeOverride: String = "follow", // follow | light | dark
    val backgroundStyle: String = HomeBackgroundOption.GEOMETRIC_ISLAMIC.id,
    val iconStyle: String = HomeIconStyle.ROUNDED.id,
    val spacingOption: String = HomeSpacingOption.SPACIOUS.id,
    val cardScale: Float = 1.0f,
    val fontScale: Float = 1.0f,
    val twoColumnGridEnabled: Boolean = true,
    val updatedAtMs: Long = 0L,
    val version: Int = 1
) {
    fun spacingEnum(): HomeSpacingOption = HomeSpacingOption.fromId(spacingOption)
    fun iconStyleEnum(): HomeIconStyle = HomeIconStyle.fromId(iconStyle)
    fun backgroundEnum(): HomeBackgroundOption = HomeBackgroundOption.fromId(backgroundStyle)
    fun templateEnum(): HomeLayoutTemplateKey = HomeLayoutTemplateKey.fromId(templateKey)

    fun sanitized(): HomeLayoutConfig {
        val byId = tiles.associateBy { it.key }
        val normalized = HomeTileKey.entries.mapIndexed { idx, tile ->
            val existing = byId[tile.id]
            HomeTileConfig(
                key = tile.id,
                visible = existing?.visible ?: tile.defaultVisible,
                size = HomeTileSize.fromId(existing?.size ?: tile.defaultSize.id).id,
                order = existing?.order ?: idx
            )
        }.sortedBy { it.order }
            .mapIndexed { idx, cfg -> cfg.copy(order = idx) }

        return copy(
            templateKey = if (templateKey in HomeLayoutTemplateKey.ALL_IDS || templateKey.startsWith("admin_")) {
                templateKey
            } else HomeLayoutTemplateKey.LUXURY_ISLAMIC.id,
            tiles = normalized,
            colorPaletteKey = if (HomeColorPalettes.all.any { it.key == colorPaletteKey }) colorPaletteKey else HomeColorPalettes.KEY_EMERALD_GOLD,
            customPrimaryHex = HomeColorPalettes.normalizeHex(customPrimaryHex, "#0B6E4F"),
            customSecondaryHex = HomeColorPalettes.normalizeHex(customSecondaryHex, "#D4AF37"),
            customBgLightHex = HomeColorPalettes.normalizeHex(customBgLightHex, "#FAF8F2"),
            customBgDarkHex = HomeColorPalettes.normalizeHex(customBgDarkHex, "#071913"),
            themeModeOverride = if (themeModeOverride in setOf("follow", "light", "dark")) themeModeOverride else "follow",
            backgroundStyle = HomeBackgroundOption.fromId(backgroundStyle).id,
            iconStyle = HomeIconStyle.fromId(iconStyle).id,
            spacingOption = HomeSpacingOption.fromId(spacingOption).id,
            cardScale = cardScale.coerceIn(0.85f, 1.30f),
            fontScale = fontScale.coerceIn(0.88f, 1.35f)
        )
    }

    fun isMeaningfullyDifferentFrom(other: HomeLayoutConfig): Boolean {
        val a = sanitized()
        val b = other.sanitized()
        return a.templateKey != b.templateKey ||
            a.tiles != b.tiles ||
            a.colorPaletteKey != b.colorPaletteKey ||
            a.customPrimaryHex != b.customPrimaryHex ||
            a.customSecondaryHex != b.customSecondaryHex ||
            a.customBgLightHex != b.customBgLightHex ||
            a.customBgDarkHex != b.customBgDarkHex ||
            a.themeModeOverride != b.themeModeOverride ||
            a.backgroundStyle != b.backgroundStyle ||
            a.iconStyle != b.iconStyle ||
            a.spacingOption != b.spacingOption ||
            kotlin.math.abs(a.cardScale - b.cardScale) > 0.01f ||
            kotlin.math.abs(a.fontScale - b.fontScale) > 0.01f ||
            a.twoColumnGridEnabled != b.twoColumnGridEnabled
    }
}

@Keep
data class HomeLayoutTemplateDoc(
    val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val descriptionAr: String = "",
    val descriptionEn: String = "",
    val enabled: Boolean = true,
    val configJson: String = ""
)

@Keep
data class AdminHomeLayoutPolicy(
    val enabledTemplateKeys: List<String> = HomeLayoutTemplateKey.entries.map { it.id },
    val customTemplates: List<HomeLayoutTemplateDoc> = emptyList(),
    val customizableTileKeys: List<String> = HomeTileKey.entries.map { it.id },
    val mandatoryTileKeys: List<String> = listOf(HomeTileKey.PRAYER_TIMES.id, HomeTileKey.SMART_MUSHAF.id),
    val allowColorCustomization: Boolean = true,
    val allowFontCustomization: Boolean = true,
    val allowReorder: Boolean = true,
    val allowBackgroundCustomization: Boolean = true,
    val allowGuestCustomization: Boolean = true,
    val defaultNewVisitorConfigJson: String = "",
    val defaultPrimaryHex: String = "#0B6E4F",
    val defaultSecondaryHex: String = "#D4AF37",
    val defaultBackgroundStyle: String = HomeBackgroundOption.GEOMETRIC_ISLAMIC.id,
    val policyVersion: Long = 1L,
    val updatedByEmail: String = ""
) {
    fun enforcedOn(raw: HomeLayoutConfig): HomeLayoutConfig {
        val clean = raw.sanitized()
        val mandatorySet = mandatoryTileKeys.toSet()
        val enforcedTiles = clean.tiles.map { tile ->
            if (tile.key in mandatorySet) tile.copy(visible = true) else tile
        }
        return clean.copy(
            tiles = enforcedTiles,
            colorPaletteKey = if (allowColorCustomization) clean.colorPaletteKey else HomeColorPalettes.KEY_EMERALD_GOLD,
            fontScale = if (allowFontCustomization) clean.fontScale else 1.0f,
            backgroundStyle = if (allowBackgroundCustomization) clean.backgroundStyle else defaultBackgroundStyle
        )
    }

    fun defaultForNewVisitor(): HomeLayoutConfig {
        if (defaultNewVisitorConfigJson.isNotBlank()) {
            HomeLayoutJson.decodeConfig(defaultNewVisitorConfigJson)?.let { return enforcedOn(it) }
        }
        return enforcedOn(
            HomeLayoutDefaults.forTemplate(HomeLayoutTemplateKey.LUXURY_ISLAMIC).copy(
                customPrimaryHex = HomeColorPalettes.normalizeHex(defaultPrimaryHex, "#0B6E4F"),
                customSecondaryHex = HomeColorPalettes.normalizeHex(defaultSecondaryHex, "#D4AF37"),
                backgroundStyle = HomeBackgroundOption.fromId(defaultBackgroundStyle).id
            )
        )
    }
}

object HomeLayoutDefaults {
    fun defaultTiles(): List<HomeTileConfig> = listOf(
        HomeTileConfig(HomeTileKey.PRAYER_TIMES.id, true, HomeTileSize.LARGE.id, 0),
        HomeTileConfig(HomeTileKey.WEATHER.id, true, HomeTileSize.WIDE.id, 1),
        HomeTileConfig(HomeTileKey.SMART_MUSHAF.id, true, HomeTileSize.LARGE.id, 2),
        HomeTileConfig(HomeTileKey.KHATMAH.id, true, HomeTileSize.WIDE.id, 3),
        HomeTileConfig(HomeTileKey.LAST_READING.id, true, HomeTileSize.WIDE.id, 4),
        HomeTileConfig(HomeTileKey.RECITERS.id, true, HomeTileSize.MEDIUM.id, 5),
        HomeTileConfig(HomeTileKey.RADIO.id, true, HomeTileSize.MEDIUM.id, 6),
        HomeTileConfig(HomeTileKey.AZKAR.id, true, HomeTileSize.MEDIUM.id, 7),
        HomeTileConfig(HomeTileKey.QIBLA.id, true, HomeTileSize.MEDIUM.id, 8),
        HomeTileConfig(HomeTileKey.BOOKS_TAFSIR.id, true, HomeTileSize.WIDE.id, 9),
        HomeTileConfig(HomeTileKey.OCCASIONS.id, true, HomeTileSize.WIDE.id, 10),
        HomeTileConfig(HomeTileKey.ALERTS.id, true, HomeTileSize.WIDE.id, 11)
    )

    fun forTemplate(key: HomeLayoutTemplateKey): HomeLayoutConfig = when (key) {
        HomeLayoutTemplateKey.LUXURY_ISLAMIC -> HomeLayoutConfig(
            templateKey = key.id,
            tiles = defaultTiles(),
            colorPaletteKey = HomeColorPalettes.KEY_EMERALD_GOLD,
            backgroundStyle = HomeBackgroundOption.GEOMETRIC_ISLAMIC.id,
            iconStyle = HomeIconStyle.ROUNDED.id,
            spacingOption = HomeSpacingOption.SPACIOUS.id,
            cardScale = 1.0f,
            fontScale = 1.0f,
            twoColumnGridEnabled = true
        )
        HomeLayoutTemplateKey.MODERN_MINIMAL -> HomeLayoutConfig(
            templateKey = key.id,
            tiles = listOf(
                HomeTileConfig(HomeTileKey.PRAYER_TIMES.id, true, HomeTileSize.WIDE.id, 0),
                HomeTileConfig(HomeTileKey.SMART_MUSHAF.id, true, HomeTileSize.WIDE.id, 1),
                HomeTileConfig(HomeTileKey.LAST_READING.id, true, HomeTileSize.WIDE.id, 2),
                HomeTileConfig(HomeTileKey.WEATHER.id, true, HomeTileSize.MEDIUM.id, 3),
                HomeTileConfig(HomeTileKey.AZKAR.id, true, HomeTileSize.MEDIUM.id, 4),
                HomeTileConfig(HomeTileKey.RECITERS.id, true, HomeTileSize.MEDIUM.id, 5),
                HomeTileConfig(HomeTileKey.QIBLA.id, true, HomeTileSize.MEDIUM.id, 6),
                HomeTileConfig(HomeTileKey.RADIO.id, false, HomeTileSize.SMALL.id, 7),
                HomeTileConfig(HomeTileKey.KHATMAH.id, false, HomeTileSize.SMALL.id, 8),
                HomeTileConfig(HomeTileKey.BOOKS_TAFSIR.id, false, HomeTileSize.SMALL.id, 9),
                HomeTileConfig(HomeTileKey.OCCASIONS.id, false, HomeTileSize.SMALL.id, 10),
                HomeTileConfig(HomeTileKey.ALERTS.id, false, HomeTileSize.SMALL.id, 11)
            ),
            colorPaletteKey = HomeColorPalettes.KEY_WHITE_GOLD,
            backgroundStyle = HomeBackgroundOption.PLAIN.id,
            iconStyle = HomeIconStyle.OUTLINED.id,
            spacingOption = HomeSpacingOption.NORMAL.id,
            cardScale = 0.96f,
            fontScale = 1.0f,
            twoColumnGridEnabled = true
        )
        HomeLayoutTemplateKey.LARGE_COMFORTABLE -> HomeLayoutConfig(
            templateKey = key.id,
            tiles = listOf(
                HomeTileConfig(HomeTileKey.PRAYER_TIMES.id, true, HomeTileSize.FULL_HEIGHT.id, 0),
                HomeTileConfig(HomeTileKey.WEATHER.id, true, HomeTileSize.LARGE.id, 1),
                HomeTileConfig(HomeTileKey.SMART_MUSHAF.id, true, HomeTileSize.FULL_HEIGHT.id, 2),
                HomeTileConfig(HomeTileKey.LAST_READING.id, true, HomeTileSize.LARGE.id, 3),
                HomeTileConfig(HomeTileKey.AZKAR.id, true, HomeTileSize.LARGE.id, 4),
                HomeTileConfig(HomeTileKey.QIBLA.id, true, HomeTileSize.LARGE.id, 5),
                HomeTileConfig(HomeTileKey.RECITERS.id, true, HomeTileSize.LARGE.id, 6),
                HomeTileConfig(HomeTileKey.RADIO.id, true, HomeTileSize.LARGE.id, 7),
                HomeTileConfig(HomeTileKey.KHATMAH.id, true, HomeTileSize.LARGE.id, 8),
                HomeTileConfig(HomeTileKey.BOOKS_TAFSIR.id, true, HomeTileSize.LARGE.id, 9),
                HomeTileConfig(HomeTileKey.OCCASIONS.id, true, HomeTileSize.LARGE.id, 10),
                HomeTileConfig(HomeTileKey.ALERTS.id, true, HomeTileSize.LARGE.id, 11)
            ),
            colorPaletteKey = HomeColorPalettes.KEY_EMERALD_GOLD,
            backgroundStyle = HomeBackgroundOption.GOLD_AMBIENT.id,
            iconStyle = HomeIconStyle.ROUNDED.id,
            spacingOption = HomeSpacingOption.SPACIOUS.id,
            cardScale = 1.12f,
            fontScale = 1.14f,
            twoColumnGridEnabled = false
        )
        HomeLayoutTemplateKey.MULTI_CARD_GRID -> HomeLayoutConfig(
            templateKey = key.id,
            tiles = listOf(
                HomeTileConfig(HomeTileKey.PRAYER_TIMES.id, true, HomeTileSize.WIDE.id, 0),
                HomeTileConfig(HomeTileKey.WEATHER.id, true, HomeTileSize.MEDIUM.id, 1),
                HomeTileConfig(HomeTileKey.SMART_MUSHAF.id, true, HomeTileSize.MEDIUM.id, 2),
                HomeTileConfig(HomeTileKey.RECITERS.id, true, HomeTileSize.MEDIUM.id, 3),
                HomeTileConfig(HomeTileKey.RADIO.id, true, HomeTileSize.MEDIUM.id, 4),
                HomeTileConfig(HomeTileKey.AZKAR.id, true, HomeTileSize.MEDIUM.id, 5),
                HomeTileConfig(HomeTileKey.QIBLA.id, true, HomeTileSize.MEDIUM.id, 6),
                HomeTileConfig(HomeTileKey.LAST_READING.id, true, HomeTileSize.MEDIUM.id, 7),
                HomeTileConfig(HomeTileKey.KHATMAH.id, true, HomeTileSize.MEDIUM.id, 8),
                HomeTileConfig(HomeTileKey.BOOKS_TAFSIR.id, true, HomeTileSize.MEDIUM.id, 9),
                HomeTileConfig(HomeTileKey.OCCASIONS.id, true, HomeTileSize.MEDIUM.id, 10),
                HomeTileConfig(HomeTileKey.ALERTS.id, true, HomeTileSize.WIDE.id, 11)
            ),
            colorPaletteKey = HomeColorPalettes.KEY_CALM_BLUE,
            backgroundStyle = HomeBackgroundOption.SOFT_GRADIENT.id,
            iconStyle = HomeIconStyle.ROUNDED.id,
            spacingOption = HomeSpacingOption.NORMAL.id,
            cardScale = 0.96f,
            fontScale = 0.98f,
            twoColumnGridEnabled = true
        )
        HomeLayoutTemplateKey.COMPACT_INFO -> HomeLayoutConfig(
            templateKey = key.id,
            tiles = listOf(
                HomeTileConfig(HomeTileKey.PRAYER_TIMES.id, true, HomeTileSize.WIDE.id, 0),
                HomeTileConfig(HomeTileKey.WEATHER.id, true, HomeTileSize.SMALL.id, 1),
                HomeTileConfig(HomeTileKey.LAST_READING.id, true, HomeTileSize.SMALL.id, 2),
                HomeTileConfig(HomeTileKey.SMART_MUSHAF.id, true, HomeTileSize.SMALL.id, 3),
                HomeTileConfig(HomeTileKey.KHATMAH.id, true, HomeTileSize.SMALL.id, 4),
                HomeTileConfig(HomeTileKey.RECITERS.id, true, HomeTileSize.SMALL.id, 5),
                HomeTileConfig(HomeTileKey.RADIO.id, true, HomeTileSize.SMALL.id, 6),
                HomeTileConfig(HomeTileKey.AZKAR.id, true, HomeTileSize.SMALL.id, 7),
                HomeTileConfig(HomeTileKey.QIBLA.id, true, HomeTileSize.SMALL.id, 8),
                HomeTileConfig(HomeTileKey.BOOKS_TAFSIR.id, true, HomeTileSize.SMALL.id, 9),
                HomeTileConfig(HomeTileKey.OCCASIONS.id, true, HomeTileSize.SMALL.id, 10),
                HomeTileConfig(HomeTileKey.ALERTS.id, true, HomeTileSize.WIDE.id, 11)
            ),
            colorPaletteKey = HomeColorPalettes.KEY_LIGHT_GREEN,
            backgroundStyle = HomeBackgroundOption.PLAIN.id,
            iconStyle = HomeIconStyle.CLASSIC.id,
            spacingOption = HomeSpacingOption.COMPACT.id,
            cardScale = 0.88f,
            fontScale = 0.94f,
            twoColumnGridEnabled = true
        )
        HomeLayoutTemplateKey.CUSTOM -> HomeLayoutConfig(
            templateKey = key.id,
            tiles = defaultTiles(),
            colorPaletteKey = HomeColorPalettes.KEY_EMERALD_GOLD,
            backgroundStyle = HomeBackgroundOption.GEOMETRIC_ISLAMIC.id,
            iconStyle = HomeIconStyle.ROUNDED.id,
            spacingOption = HomeSpacingOption.NORMAL.id,
            cardScale = 1.0f,
            fontScale = 1.0f,
            twoColumnGridEnabled = true
        )
    }
}

object HomeLayoutJson {
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val configAdapter = moshi.adapter(HomeLayoutConfig::class.java)
    private val policyAdapter = moshi.adapter(AdminHomeLayoutPolicy::class.java)

    fun encodeConfig(config: HomeLayoutConfig): String =
        runCatching { configAdapter.toJson(config.sanitized()) }.getOrDefault("")

    fun decodeConfig(json: String): HomeLayoutConfig? {
        if (json.isBlank()) return null
        return runCatching { configAdapter.fromJson(json)?.sanitized() }.getOrNull()
    }

    fun encodePolicy(policy: AdminHomeLayoutPolicy): String =
        runCatching { policyAdapter.toJson(policy) }.getOrDefault("")

    fun decodePolicy(json: String): AdminHomeLayoutPolicy? {
        if (json.isBlank()) return null
        return runCatching { policyAdapter.fromJson(json) }.getOrNull()
    }
}
