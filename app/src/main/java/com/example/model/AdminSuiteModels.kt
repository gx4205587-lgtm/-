package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.util.Locale

enum class AdminSection(
    val key: String,
    val titleAr: String,
    val titleEn: String,
    val isPrimarySeven: Boolean = true
) {
    ANALYTICS("analytics", "إحصائيات الزوار", "Visitor Analytics"),
    THEMES("themes", "إدارة الثيمات الإسلامية", "Islamic Themes Manager"),
    ISLAMIC_CALENDAR("calendar", "إدارة المناسبات", "Islamic Calendar"),
    CITIES("cities", "إدارة المدن", "Cities Manager"),
    PRAYER_SETTINGS("prayer", "مواقيت الصلاة", "Prayer Settings"),
    RAMADAN_COUNTDOWN("ramadan_countdown", "عداد رمضان", "Ramadan Countdown"),
    RAMADAN_IMSAKIYAH("imsakiyah", "إمساكية رمضان", "Ramadan Imsakiyah"),
    ADHAN_MANAGER("adhan_manager", "إدارة الأذان", "Adhan Manager"),
    NOTIFICATIONS("notifications", "إدارة الإشعارات", "Notifications Manager"),
    WEATHER("weather", "إدارة الطقس", "Weather Manager"),
    RADIO("radio", "إدارة الإذاعة", "Radio Manager"),
    AUDIO_DIAGNOSTICS("audio_diagnostics", "Audio Diagnostics", "Audio Diagnostics", isPrimarySeven = false),
    RECITERS("reciters", "القراء", "Reciters", isPrimarySeven = false),
    MUSHAF("mushaf", "إدارة المصحف", "Mushaf Manager", isPrimarySeven = false),
    ENCYCLOPEDIA("encyclopedia", "الموسوعة والمكتبة", "Encyclopedia", isPrimarySeven = false),
    APP_UPDATES("app_updates", "التحديثات والمشاركة", "Updates & Sharing", isPrimarySeven = false),
    REPORTS("reports", "البلاغات والاقتراحات", "User Reports", isPrimarySeven = false),
    USERS("users", "الصلاحيات", "Permissions", isPrimarySeven = false),
    AUDIT("audit", "سجل التغييرات", "Audit Log", isPrimarySeven = false),
    FEATURE_FLAGS("feature_flags", "إدارة ظهور المميزات", "Feature Visibility", isPrimarySeven = false),
    HOME_LAYOUT("home_layout", "إدارة تخصيص الواجهات", "Home Layout Manager", isPrimarySeven = false),
    HOME_TICKER("home_ticker", "إدارة الشريط المتحرك", "Home Ticker Manager", isPrimarySeven = false),
    BRAND_LOGO("brand_logo", "إدارة الشعار المتحرك", "Animated Logo Manager", isPrimarySeven = false),
    AUDIT_REPORT("audit_report", "تقرير الإصلاحات", "Audit Report", isPrimarySeven = false);

    companion object {
        val ALL_KEYS: Set<String> = entries.map { it.key }.toSet()
        val PRIMARY_KEYS: List<String> = entries.filter { it.isPrimarySeven }.map { it.key }
        fun fromKey(key: String): AdminSection? = entries.firstOrNull { it.key == key }
    }
}

@Keep
@IgnoreExtraProperties
data class AdminMemberDoc(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val permissions: List<String> = emptyList(),
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun canAccess(section: AdminSection, isBootstrapAdmin: Boolean = false): Boolean {
        if (isBootstrapAdmin) return true
        if (!enabled) return false
        return "all" in permissions || section.key in permissions
    }

    fun allowedSections(isBootstrapAdmin: Boolean): List<AdminSection> {
        if (isBootstrapAdmin) return AdminSection.entries
        return AdminSection.entries.filter { canAccess(it, isBootstrapAdmin = false) }
    }
}

@Keep
@IgnoreExtraProperties
data class IslamicEventDoc(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val descriptionAr: String = "",
    val descriptionEn: String = "",
    val hijriMonth: Long = 1L,
    val hijriDay: Long = 1L,
    val startDate: String = "",
    val endDate: String = "",
    val category: String = "general",
    val linkedSeasonKey: String = "",
    val published: Boolean = true,
    val notifyBeforeDays: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object IslamicEventPresets {
    val VALID_CATEGORIES = setOf("fasting", "eid", "hajj", "dhikr", "general")

    fun categoryLabel(category: String, isArabic: Boolean): String = when (category) {
        "fasting" -> if (isArabic) "صيام" else "Fasting"
        "eid" -> if (isArabic) "عيد" else "Eid"
        "hajj" -> if (isArabic) "حج" else "Hajj"
        "dhikr" -> if (isArabic) "ذكر" else "Dhikr"
        else -> if (isArabic) "مناسبة عامة" else "General"
    }

    fun hijriMonthName(month: Int, isArabic: Boolean): String = when (month.coerceIn(1, 12)) {
        1 -> if (isArabic) "محرم" else "Muharram"
        2 -> if (isArabic) "صفر" else "Safar"
        3 -> if (isArabic) "ربيع الأول" else "Rabi' al-Awwal"
        4 -> if (isArabic) "ربيع الآخر" else "Rabi' al-Thani"
        5 -> if (isArabic) "جمادى الأولى" else "Jumada al-Ula"
        6 -> if (isArabic) "جمادى الآخرة" else "Jumada al-Akhirah"
        7 -> if (isArabic) "رجب" else "Rajab"
        8 -> if (isArabic) "شعبان" else "Sha'ban"
        9 -> if (isArabic) "رمضان" else "Ramadan"
        10 -> if (isArabic) "شوال" else "Shawwal"
        11 -> if (isArabic) "ذو القعدة" else "Dhu al-Qi'dah"
        else -> if (isArabic) "ذو الحجة" else "Dhu al-Hijjah"
    }

    val builtInEvents: List<IslamicEventDoc> = listOf(
        IslamicEventDoc(
            id = "hijri_new_year",
            titleAr = "رأس السنة الهجرية",
            titleEn = "Islamic New Year",
            descriptionAr = "بداية العام الهجري الجديد وتذكّر هجرة النبي صلى الله عليه وسلم.",
            descriptionEn = "Start of the new Hijri year commemorating the Prophet's migration.",
            hijriMonth = 1L,
            hijriDay = 1L,
            category = "general",
            notifyBeforeDays = 1L,
            published = true
        ),
        IslamicEventDoc(
            id = "ashura",
            titleAr = "يوم عاشوراء",
            titleEn = "Day of Ashura",
            descriptionAr = "يُستحب صيامه وتكفير ذنوب السنة الماضية مع صيام تاسوعاء.",
            descriptionEn = "Recommended day of fasting alongside the 9th of Muharram.",
            hijriMonth = 1L,
            hijriDay = 10L,
            category = "fasting",
            notifyBeforeDays = 2L,
            published = true
        ),
        IslamicEventDoc(
            id = "mawlid",
            titleAr = "المولد النبوي الشريف",
            titleEn = "Mawlid al-Nabi",
            descriptionAr = "مناسبة لاستحضار السيرة النبوية العطرة والإكثار من الصلاة على النبي ﷺ.",
            descriptionEn = "Occasion to reflect on the Prophetic biography and send blessings upon him.",
            hijriMonth = 3L,
            hijriDay = 12L,
            category = "dhikr",
            linkedSeasonKey = "mawlid",
            notifyBeforeDays = 1L,
            published = true
        ),
        IslamicEventDoc(
            id = "isra_miraj",
            titleAr = "ليلة الإسراء والمعراج",
            titleEn = "Isra and Mi'raj",
            descriptionAr = "ذكرى رحلة الإسراء والمعراج وفرض الصلوات الخمس.",
            descriptionEn = "Commemoration of the Night Journey and Ascension.",
            hijriMonth = 7L,
            hijriDay = 27L,
            category = "dhikr",
            notifyBeforeDays = 1L,
            published = true
        ),
        IslamicEventDoc(
            id = "ramadan_start",
            titleAr = "غرة شهر رمضان المبارك",
            titleEn = "Start of Ramadan",
            descriptionAr = "أول أيام شهر الصيام والقرآن (يخضع للتأكيد الرسمي لرؤية الهلال).",
            descriptionEn = "First day of the blessed month of fasting (subject to official moon sighting).",
            hijriMonth = 9L,
            hijriDay = 1L,
            category = "fasting",
            linkedSeasonKey = "ramadan",
            notifyBeforeDays = 3L,
            published = true
        ),
        IslamicEventDoc(
            id = "laylat_al_qadr",
            titleAr = "العشر الأواخر وليلة القدر",
            titleEn = "Last Ten Nights & Laylat al-Qadr",
            descriptionAr = "تحرّوا ليلة القدر في الوتر من العشر الأواخر من رمضان.",
            descriptionEn = "Seek Laylat al-Qadr in the odd nights of the last ten nights of Ramadan.",
            hijriMonth = 9L,
            hijriDay = 27L,
            category = "dhikr",
            linkedSeasonKey = "ramadan",
            notifyBeforeDays = 1L,
            published = true
        ),
        IslamicEventDoc(
            id = "eid_al_fitr",
            titleAr = "عيد الفطر المبارك",
            titleEn = "Eid al-Fitr",
            descriptionAr = "تقبّل الله منا ومنكم صالح الأعمال وأعاده علينا بالخير والبركات.",
            descriptionEn = "May Allah accept our fasting and good deeds.",
            hijriMonth = 10L,
            hijriDay = 1L,
            category = "eid",
            linkedSeasonKey = "eid_fitr",
            notifyBeforeDays = 1L,
            published = true
        ),
        IslamicEventDoc(
            id = "dhul_hijjah_10",
            titleAr = "العشر الأول من ذي الحجة",
            titleEn = "First Ten Days of Dhu al-Hijjah",
            descriptionAr = "أحب الأيام إلى الله العمل الصالح فيها، أكثروا من التكبير والذكر.",
            descriptionEn = "The most beloved days for righteous deeds; increase takbir and remembrance.",
            hijriMonth = 12L,
            hijriDay = 1L,
            category = "hajj",
            linkedSeasonKey = "dhul_hijjah_10",
            notifyBeforeDays = 2L,
            published = true
        ),
        IslamicEventDoc(
            id = "arafah",
            titleAr = "يوم عرفة",
            titleEn = "Day of Arafah",
            descriptionAr = "أفضل أيام الدنيا ويُستحب صيامه لغير الحاج مع الإكثار من الدعاء.",
            descriptionEn = "The best day of the year; fasting is recommended for non-pilgrims.",
            hijriMonth = 12L,
            hijriDay = 9L,
            category = "fasting",
            linkedSeasonKey = "arafah",
            notifyBeforeDays = 1L,
            published = true
        ),
        IslamicEventDoc(
            id = "eid_al_adha",
            titleAr = "عيد الأضحى المبارك",
            titleEn = "Eid al-Adha",
            descriptionAr = "عيد الأضحى المبارك وأيام التشريق، كل عام وأنتم بخير.",
            descriptionEn = "Festival of Sacrifice and the blessed days of Tashreeq.",
            hijriMonth = 12L,
            hijriDay = 10L,
            category = "eid",
            linkedSeasonKey = "eid_adha",
            notifyBeforeDays = 1L,
            published = true
        )
    )
}

object AdminSuiteValidator {
    private val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
    private val ISO_DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

    fun sanitizeId(raw: String, fallbackPrefix: String = "item"): String {
        val cleaned = raw.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_\\-]+"), "_")
            .trim('_', '-')
            .take(80)
        return if (cleaned.isNotEmpty() && ID_REGEX.matches(cleaned)) cleaned
        else "${fallbackPrefix}_${System.currentTimeMillis()}"
    }

    fun isValidIsoDateOrEmpty(date: String): Boolean {
        val clean = date.trim()
        return clean.isEmpty() || ISO_DATE_REGEX.matches(clean)
    }

    fun validateEvent(event: IslamicEventDoc): String? {
        if (event.titleAr.isBlank() || event.titleAr.length > 120) return "العنوان العربي مطلوب (حتى 120 حرف)"
        if (event.titleEn.isBlank() || event.titleEn.length > 120) return "English title is required (max 120 chars)"
        if (event.hijriMonth !in 1L..12L) return "الشهر الهجري بين 1 و 12"
        if (event.hijriDay !in 1L..30L) return "اليوم الهجري بين 1 و 30"
        if (!isValidIsoDateOrEmpty(event.startDate) || !isValidIsoDateOrEmpty(event.endDate)) {
            return "صيغة التاريخ يجب أن تكون YYYY-MM-DD"
        }
        if (event.category !in IslamicEventPresets.VALID_CATEGORIES) return "تصنيف غير صالح"
        if (event.notifyBeforeDays !in 0L..30L) return "عدد أيام التنبيه بين 0 و 30"
        return null
    }
}

object AdminUndoHelper {
    const val MARKER_CREATED = "__CREATED__"
    const val MAX_SNAPSHOT_LEN = 7500
    val VALID_COLLECTIONS = setOf(
        "islamic_seasons",
        "islamic_events",
        "cities",
        "announcements",
        "app_config",
        "reciters",
        "adhan_voices",
        "app_releases"
    )
    val VALID_AUDIENCES = setOf("all", "ar", "en", "ramadan_reminders", "hifz_users", "hadramawt_users")
    val VALID_PRIORITIES = setOf("low", "normal", "high")
    val VALID_DELIVERY_STATUSES = setOf("sent", "scheduled", "draft", "cancelled", "failed")

    fun isValidTimeOrEmpty(time: String): Boolean {
        val clean = time.trim()
        return clean.isEmpty() || Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$").matches(clean)
    }

    fun isValidHttpsUrlOrEmpty(url: String): Boolean {
        val clean = url.trim()
        return clean.isEmpty() || (clean.length <= 500 && clean.startsWith("https://", ignoreCase = true))
    }

    fun buildAnnouncementDedupeKey(doc: AnnouncementDoc): String {
        val raw = doc.dedupeKey.trim()
        if (raw.isNotBlank()) return raw.take(120)
        val norm = "${doc.titleAr.trim().lowercase(Locale.US)}|${doc.targetAudience}|${doc.scheduledDate.trim()}|${doc.scheduledTime.trim()}"
        return "ann_${norm.hashCode().toUInt().toString(16)}"
    }

    private val moshi: Moshi by lazy { Moshi.Builder().build() }
    private val mapAdapter by lazy {
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        moshi.adapter<Map<String, Any>>(type)
    }

    fun serializeSnapshot(fields: Map<String, Any?>): String {
        val typed = linkedMapOf<String, Any>()
        fields.forEach { (key, value) ->
            if (key == "createdAt" || key == "updatedAt" || key == "id") return@forEach
            when (value) {
                null -> Unit
                is String -> typed[key] = mapOf("t" to "S", "v" to value)
                is Boolean -> typed[key] = mapOf("t" to "B", "v" to value)
                is Int -> typed[key] = mapOf("t" to "L", "v" to value.toLong())
                is Long -> typed[key] = mapOf("t" to "L", "v" to value)
                is Double -> if (value.isFinite()) typed[key] = mapOf("t" to "D", "v" to value)
                is Float -> if (value.isFinite()) typed[key] = mapOf("t" to "D", "v" to value.toDouble())
                is List<*> -> {
                    val items = value.mapNotNull { elem ->
                        when (elem) {
                            is String -> mapOf("t" to "S", "v" to elem)
                            is Int -> mapOf("t" to "L", "v" to elem.toLong())
                            is Long -> mapOf("t" to "L", "v" to elem)
                            is Boolean -> mapOf("t" to "B", "v" to elem)
                            is Double -> if (elem.isFinite()) mapOf("t" to "D", "v" to elem) else null
                            else -> null
                        }
                    }
                    typed[key] = mapOf("t" to "A", "v" to items)
                }
            }
        }
        val str = runCatching { mapAdapter.toJson(typed) }.getOrDefault("")
        return if (str.length <= MAX_SNAPSHOT_LEN) str else ""
    }

    @Suppress("UNCHECKED_CAST")
    fun parseSnapshot(json: String): Map<String, Any>? {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == MARKER_CREATED) return null
        return runCatching {
            val raw = mapAdapter.fromJson(trimmed) ?: return null
            val result = linkedMapOf<String, Any>()
            raw.forEach { (key, value) ->
                val wrapper = value as? Map<*, *>
                if (wrapper != null && wrapper.containsKey("t") && wrapper.containsKey("v")) {
                    val v = wrapper["v"]
                    when (wrapper["t"]) {
                        "S" -> if (v is String) result[key] = v
                        "B" -> if (v is Boolean) result[key] = v
                        "L" -> if (v is Number) result[key] = v.toLong()
                        "D" -> if (v is Number) result[key] = v.toDouble()
                        "A" -> {
                            val list = (v as? List<*>)?.mapNotNull { elem ->
                                val ew = elem as? Map<*, *> ?: return@mapNotNull elem
                                when (ew["t"]) {
                                    "S" -> ew["v"] as? String
                                    "B" -> ew["v"] as? Boolean
                                    "L" -> (ew["v"] as? Number)?.toLong()
                                    "D" -> (ew["v"] as? Number)?.toDouble()
                                    else -> null
                                }
                            }
                            if (list != null) result[key] = list
                        }
                    }
                } else if (value != null) {
                    result[key] = when (value) {
                        is Number -> value.toDouble()
                        else -> value
                    }
                }
            }
            result
        }.getOrNull()
    }

    fun undoneLogIds(logs: List<AdminAuditLogDoc>): Set<String> =
        logs.filter { it.action == "undo_change" && it.target.startsWith("undo:") }
            .map { it.target.removePrefix("undo:").trim() }
            .toSet()

    fun findLatestUndoableLog(logs: List<AdminAuditLogDoc>): AdminAuditLogDoc? {
        val undone = undoneLogIds(logs)
        return logs.firstOrNull { log ->
            log.canUndo &&
                log.id !in undone &&
                log.targetCollection in VALID_COLLECTIONS &&
                log.targetDocId.isNotBlank() &&
                log.previousSnapshotJson.isNotBlank() &&
                log.action != "undo_change"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AdhanVoiceDoc(
    @DocumentId val id: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val muezzinAr: String = "",
    val muezzinEn: String = "",
    val category: String = "standard", // "standard" | "fajr" | "short"
    val audioUrl: String = "",
    val localAssetKey: String = "",
    val version: Long = 1L,
    val durationSec: Long = 0L,
    val fileSizeKb: Long = 0L,
    val active: Boolean = true,
    val isDefaultStandard: Boolean = false,
    val isDefaultFajr: Boolean = false,
    val isDefaultShort: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdhanErrorLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cityId: String = "",
    val prayerKey: String = "",
    val errorCode: String = "",
    val errorMessage: String = "",
    val androidApi: Long = 0L,
    val canExactAlarm: Boolean = false,
    val hasNotifPermission: Boolean = false,
    val appVersion: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object AdhanManagerValidator {
    val VALID_CATEGORIES = setOf("standard", "fajr", "short")
    val VALID_PRAYERS = setOf("fajr", "dhuhr", "asr", "maghrib", "isha")
    val VALID_MODES = setOf("silent", "short", "adhan")
    val VALID_PRE_ALERTS = setOf(0, 5, 10, 15)
    val BUILT_IN_ASSET_KEYS = setOf("adhan_makkah", "adhan_madinah", "adhan_alafasy", "adhan_fajr_special", "adhan_short_tone")

    fun validateVoice(doc: AdhanVoiceDoc): String? {
        if (doc.nameAr.isBlank()) return "Arabic name is required"
        if (doc.category !in VALID_CATEGORIES) return "Invalid category"
        val cleanUrl = doc.audioUrl.trim()
        if (cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://", ignoreCase = true)) {
            return "Audio URL must start with https://"
        }
        if (cleanUrl.isEmpty() && doc.localAssetKey.isBlank()) {
            return "Provide a verified HTTPS URL or select a built-in local audio asset"
        }
        if (doc.localAssetKey.isNotBlank() && doc.localAssetKey !in BUILT_IN_ASSET_KEYS) {
            return "Unknown built-in local asset key"
        }
        if (doc.version !in 1L..1000L) return "Version must be between 1 and 1000"
        if (doc.durationSec !in 0L..600L) return "Duration must be between 0 and 600 seconds"
        if (doc.fileSizeKb !in 0L..50000L) return "File size must be between 0 and 50000 KB"
        return null
    }
}
