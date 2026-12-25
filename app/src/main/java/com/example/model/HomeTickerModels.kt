package com.example.model

import android.content.Context
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class TickerContentType(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val defaultIconKey: String
) {
    ANNOUNCEMENT("announcement", "إعلان التطبيق", "Announcement", "campaign"),
    QURAN_VERSE("quran_verse", "آية قرآنية موثقة", "Quran Verse", "menu_book"),
    HADITH("hadith", "حديث نبوي موثق", "Authentic Hadith", "auto_stories"),
    PRAYER_ALERT("prayer_alert", "أوقات الصلاة والتنبيهات", "Prayer Alert", "schedule"),
    AZKAR_REMINDER("azkar_reminder", "تذكير الأذكار", "Azkar Reminder", "volunteer_activism"),
    ISLAMIC_EVENT("islamic_event", "مناسبة إسلامية", "Islamic Event", "nights_stay"),
    APP_UPDATE("app_update", "أخبار وتحديثات", "App Update", "system_update"),
    ADMIN_MESSAGE("admin_message", "رسالة خاصة من الإدارة", "Admin Message", "admin"),
    NEW_CONTENT("new_content", "عرض / محتوى جديد", "New Content", "new_releases");

    companion object {
        val ALL_KEYS: Set<String> = entries.map { it.key }.toSet()
        fun fromKey(key: String?): TickerContentType =
            entries.firstOrNull { it.key == key?.trim()?.lowercase(Locale.US) } ?: ANNOUNCEMENT
    }
}

enum class TickerDirection(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    RTL("rtl", "من اليمين إلى اليسار", "Right to Left"),
    LTR("ltr", "من اليسار إلى اليمين", "Left to Right");

    companion object {
        fun fromKey(key: String?): TickerDirection =
            entries.firstOrNull { it.key == key?.trim()?.lowercase(Locale.US) } ?: RTL
    }
}

enum class TickerDisplayMode(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    MARQUEE_SEQUENCE("marquee", "شريط متحرك متتابع", "Scrolling Marquee"),
    SINGLE_FADE("single_fade", "رسالة واحدة بالتتابع", "Single Sequential");

    companion object {
        fun fromKey(key: String?): TickerDisplayMode =
            entries.firstOrNull { it.key == key?.trim()?.lowercase(Locale.US) } ?: MARQUEE_SEQUENCE
    }
}

enum class TickerSpeed(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val dpPerSecond: Float
) {
    SLOW("slow", "بطيئة", "Slow", 30f),
    MEDIUM("medium", "متوسطة", "Medium", 52f),
    FAST("fast", "سريعة", "Fast", 82f);

    companion object {
        fun fromKey(key: String?): TickerSpeed =
            entries.firstOrNull { it.key == key?.trim()?.lowercase(Locale.US) } ?: MEDIUM
    }
}

enum class TickerAudience(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    ALL("all", "الجميع", "Everyone"),
    GUESTS("guests", "الزوار فقط", "Guests Only"),
    REGISTERED("registered", "المستخدمين المسجلين", "Registered Users");

    companion object {
        fun fromKey(key: String?): TickerAudience =
            entries.firstOrNull { it.key == key?.trim()?.lowercase(Locale.US) } ?: ALL
    }
}

enum class TickerLinkTarget(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    NONE("none", "بدون رابط", "No Link"),
    QURAN("quran", "المصحف الشريف", "Quran"),
    PRAYER("prayer", "مواقيت الصلاة", "Prayer Times"),
    AZKAR("azkar", "الأذكار", "Azkar"),
    AUDIO("audio", "القراء والتلاوات", "Audio Library"),
    RADIO("radio", "الإذاعة", "Radio"),
    IMSAKIYAH("imsakiyah", "إمساكية رمضان", "Imsakiyah"),
    HIFZ("hifz", "الحفظ والمراجعة", "Hifz"),
    TAFSIR("tafsir", "التفسير", "Tafsir"),
    CALENDAR("calendar", "التقويم والمناسبات", "Islamic Calendar"),
    HADITH("hadith", "الحديث الشريف", "Hadith"),
    ZAKAT("zakat", "حاسبة الزكاة", "Zakat"),
    WEATHER("weather", "الطقس", "Weather"),
    KHATMAH("khatmah", "الختمة", "Khatmah"),
    NOTIFICATIONS("notifications", "مركز الإشعارات", "Notifications"),
    EXTERNAL_HTTPS("external_https", "رابط خارجي آمن (HTTPS)", "External HTTPS Link");

    companion object {
        fun fromKey(key: String?): TickerLinkTarget =
            entries.firstOrNull { it.key == key?.trim()?.lowercase(Locale.US) } ?: NONE
    }
}

@Keep
data class HomeTickerItem(
    val id: String = "",
    val textAr: String = "",
    val textEn: String = "",
    val sourceRef: String = "",
    val contentTypeKey: String = TickerContentType.ANNOUNCEMENT.key,
    val iconKey: String = "campaign",
    val backgroundHex: String = "",
    val textHex: String = "",
    val iconHex: String = "",
    val priority: Int = 50,
    val order: Int = 0,
    val enabled: Boolean = true,
    val startDateIso: String = "",
    val endDateIso: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val displayDurationSec: Int = 10,
    val audienceKey: String = TickerAudience.ALL.key,
    val targetCityQuery: String = "",
    val targetSeasonKey: String = "",
    val linkTypeKey: String = TickerLinkTarget.NONE.key,
    val linkUrl: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val contentType: TickerContentType get() = TickerContentType.fromKey(contentTypeKey)
    val audience: TickerAudience get() = TickerAudience.fromKey(audienceKey)
    val linkTarget: TickerLinkTarget get() = TickerLinkTarget.fromKey(linkTypeKey)

    fun displayText(isArabic: Boolean): String {
        val primary = if (isArabic) textAr.ifBlank { textEn } else textEn.ifBlank { textAr }
        val clean = primary.trim()
        val ref = sourceRef.trim()
        return if (ref.isNotBlank() && !clean.contains(ref)) "$clean — ($ref)" else clean
    }

    fun resolvedIconKey(): String = iconKey.ifBlank { contentType.defaultIconKey }

    fun safeExternalUrl(): String? {
        if (linkTarget != TickerLinkTarget.EXTERNAL_HTTPS) return null
        val u = linkUrl.trim()
        return if (u.startsWith("https://", ignoreCase = true) && u.length <= 500 && !u.contains(" ")) u else null
    }

    fun normalized(): HomeTickerItem = copy(
        id = id.trim().ifBlank { "tk_${UUID.randomUUID().toString().replace("-", "").take(14)}" },
        textAr = textAr.trim().take(400),
        textEn = textEn.trim().take(400),
        sourceRef = sourceRef.trim().take(120),
        contentTypeKey = contentType.key,
        iconKey = iconKey.trim().ifBlank { contentType.defaultIconKey }.take(40),
        backgroundHex = backgroundHex.trim().takeIf { HomeTickerFilter.isValidHex(it) }.orEmpty(),
        textHex = textHex.trim().takeIf { HomeTickerFilter.isValidHex(it) }.orEmpty(),
        iconHex = iconHex.trim().takeIf { HomeTickerFilter.isValidHex(it) }.orEmpty(),
        priority = priority.coerceIn(0, 1000),
        order = order.coerceIn(0, 10000),
        startDateIso = startDateIso.trim().takeIf { HomeTickerFilter.isValidIsoDate(it) }.orEmpty(),
        endDateIso = endDateIso.trim().takeIf { HomeTickerFilter.isValidIsoDate(it) }.orEmpty(),
        startTime = startTime.trim().takeIf { HomeTickerFilter.isValidTime(it) }.orEmpty(),
        endTime = endTime.trim().takeIf { HomeTickerFilter.isValidTime(it) }.orEmpty(),
        displayDurationSec = displayDurationSec.coerceIn(4, 60),
        audienceKey = audience.key,
        targetCityQuery = targetCityQuery.trim().take(80),
        targetSeasonKey = targetSeasonKey.trim().take(60),
        linkTypeKey = linkTarget.key,
        linkUrl = if (linkTarget == TickerLinkTarget.EXTERNAL_HTTPS) {
            linkUrl.trim().takeIf { it.startsWith("https://", ignoreCase = true) && it.length <= 500 }.orEmpty()
        } else ""
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("textAr", textAr)
        put("textEn", textEn)
        put("sourceRef", sourceRef)
        put("contentTypeKey", contentTypeKey)
        put("iconKey", iconKey)
        put("backgroundHex", backgroundHex)
        put("textHex", textHex)
        put("iconHex", iconHex)
        put("priority", priority)
        put("order", order)
        put("enabled", enabled)
        put("startDateIso", startDateIso)
        put("endDateIso", endDateIso)
        put("startTime", startTime)
        put("endTime", endTime)
        put("displayDurationSec", displayDurationSec)
        put("audienceKey", audienceKey)
        put("targetCityQuery", targetCityQuery)
        put("targetSeasonKey", targetSeasonKey)
        put("linkTypeKey", linkTypeKey)
        put("linkUrl", linkUrl)
        put("createdAtMs", createdAtMs)
        put("updatedAtMs", updatedAtMs)
    }

    companion object {
        fun fromJson(o: JSONObject): HomeTickerItem = HomeTickerItem(
            id = o.optString("id"),
            textAr = o.optString("textAr"),
            textEn = o.optString("textEn"),
            sourceRef = o.optString("sourceRef"),
            contentTypeKey = o.optString("contentTypeKey", TickerContentType.ANNOUNCEMENT.key),
            iconKey = o.optString("iconKey", "campaign"),
            backgroundHex = o.optString("backgroundHex"),
            textHex = o.optString("textHex"),
            iconHex = o.optString("iconHex"),
            priority = o.optInt("priority", 50),
            order = o.optInt("order", 0),
            enabled = o.optBoolean("enabled", true),
            startDateIso = o.optString("startDateIso"),
            endDateIso = o.optString("endDateIso"),
            startTime = o.optString("startTime"),
            endTime = o.optString("endTime"),
            displayDurationSec = o.optInt("displayDurationSec", 10),
            audienceKey = o.optString("audienceKey", TickerAudience.ALL.key),
            targetCityQuery = o.optString("targetCityQuery"),
            targetSeasonKey = o.optString("targetSeasonKey"),
            linkTypeKey = o.optString("linkTypeKey", TickerLinkTarget.NONE.key),
            linkUrl = o.optString("linkUrl"),
            createdAtMs = o.optLong("createdAtMs", 0L),
            updatedAtMs = o.optLong("updatedAtMs", 0L)
        ).normalized()
    }
}

@Keep
data class HomeTickerConfig(
    val enabled: Boolean = true,
    val displayModeKey: String = TickerDisplayMode.MARQUEE_SEQUENCE.key,
    val speedKey: String = TickerSpeed.MEDIUM.key,
    val directionKey: String = TickerDirection.RTL.key,
    val defaultBackgroundHex: String = "#0B3B2E",
    val defaultTextHex: String = "#FDF8EC",
    val defaultIconHex: String = "#E5B94E",
    val showLastUpdated: Boolean = true,
    val lastUpdatedAtMs: Long = 0L,
    val configVersion: Long = 1L,
    val updatedByEmail: String = ""
) {
    val displayMode: TickerDisplayMode get() = TickerDisplayMode.fromKey(displayModeKey)
    val speed: TickerSpeed get() = TickerSpeed.fromKey(speedKey)
    val direction: TickerDirection get() = TickerDirection.fromKey(directionKey)

    fun normalized(): HomeTickerConfig = copy(
        displayModeKey = displayMode.key,
        speedKey = speed.key,
        directionKey = direction.key,
        defaultBackgroundHex = defaultBackgroundHex.trim().takeIf { HomeTickerFilter.isValidHex(it) } ?: "#0B3B2E",
        defaultTextHex = defaultTextHex.trim().takeIf { HomeTickerFilter.isValidHex(it) } ?: "#FDF8EC",
        defaultIconHex = defaultIconHex.trim().takeIf { HomeTickerFilter.isValidHex(it) } ?: "#E5B94E",
        configVersion = configVersion.coerceAtLeast(1L),
        updatedByEmail = updatedByEmail.trim().take(200)
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("enabled", enabled)
        put("displayModeKey", displayModeKey)
        put("speedKey", speedKey)
        put("directionKey", directionKey)
        put("defaultBackgroundHex", defaultBackgroundHex)
        put("defaultTextHex", defaultTextHex)
        put("defaultIconHex", defaultIconHex)
        put("showLastUpdated", showLastUpdated)
        put("lastUpdatedAtMs", lastUpdatedAtMs)
        put("configVersion", configVersion)
        put("updatedByEmail", updatedByEmail)
    }

    companion object {
        const val CONFIG_COLLECTION = "home_ticker_config"
        const val CONFIG_DOC = "global"
        const val ITEMS_COLLECTION = "home_ticker_items"

        fun fromJson(o: JSONObject): HomeTickerConfig = HomeTickerConfig(
            enabled = o.optBoolean("enabled", true),
            displayModeKey = o.optString("displayModeKey", TickerDisplayMode.MARQUEE_SEQUENCE.key),
            speedKey = o.optString("speedKey", TickerSpeed.MEDIUM.key),
            directionKey = o.optString("directionKey", TickerDirection.RTL.key),
            defaultBackgroundHex = o.optString("defaultBackgroundHex", "#0B3B2E"),
            defaultTextHex = o.optString("defaultTextHex", "#FDF8EC"),
            defaultIconHex = o.optString("defaultIconHex", "#E5B94E"),
            showLastUpdated = o.optBoolean("showLastUpdated", true),
            lastUpdatedAtMs = o.optLong("lastUpdatedAtMs", 0L),
            configVersion = o.optLong("configVersion", 1L).coerceAtLeast(1L),
            updatedByEmail = o.optString("updatedByEmail")
        ).normalized()
    }
}

@Keep
data class HomeTickerBundle(
    val config: HomeTickerConfig = HomeTickerConfig(),
    val items: List<HomeTickerItem> = emptyList(),
    val cachedAtMs: Long = 0L
) {
    fun toJsonString(): String = JSONObject().apply {
        put("config", config.toJson())
        put("cachedAtMs", cachedAtMs)
        val arr = JSONArray()
        items.forEach { arr.put(it.toJson()) }
        put("items", arr)
    }.toString()

    companion object {
        fun fromJsonString(raw: String): HomeTickerBundle? = runCatching {
            val o = JSONObject(raw)
            val cfg = o.optJSONObject("config")?.let { HomeTickerConfig.fromJson(it) } ?: HomeTickerConfig()
            val arr = o.optJSONArray("items") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(HomeTickerItem.fromJson(it)) }
                }
            }
            HomeTickerBundle(
                config = cfg,
                items = list,
                cachedAtMs = o.optLong("cachedAtMs", 0L)
            )
        }.getOrNull()
    }
}

object HomeTickerFilter {
    private val HEX_REGEX = Regex("^#[0-9A-Fa-f]{6}$")
    private val ISO_DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    private val TIME_REGEX = Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$")

    fun isValidHex(value: String): Boolean = HEX_REGEX.matches(value.trim())
    fun isValidIsoDate(value: String): Boolean = ISO_DATE_REGEX.matches(value.trim())
    fun isValidTime(value: String): Boolean = TIME_REGEX.matches(value.trim())

    fun isWithinSchedule(
        item: HomeTickerItem,
        nowMillis: Long,
        timeZoneId: String? = null
    ): Boolean {
        val tz = if (!timeZoneId.isNullOrBlank()) TimeZone.getTimeZone(timeZoneId) else TimeZone.getDefault()
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val timeFmt = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = tz }
        val nowDate = dateFmt.format(Date(nowMillis))
        val nowTime = timeFmt.format(Date(nowMillis))

        val startD = item.startDateIso.trim()
        val endD = item.endDateIso.trim()
        if (startD.isNotBlank() && isValidIsoDate(startD) && nowDate < startD) return false
        if (endD.isNotBlank() && isValidIsoDate(endD) && nowDate > endD) return false

        val startT = item.startTime.trim()
        val endT = item.endTime.trim()
        if (startT.isNotBlank() && isValidTime(startT) && nowTime < startT) {
            if (startD.isBlank() || nowDate == startD) return false
        }
        if (endT.isNotBlank() && isValidTime(endT) && nowTime > endT) {
            if (endD.isBlank() || nowDate == endD) return false
        }
        return true
    }

    fun matchesAudience(item: HomeTickerItem, isGuest: Boolean): Boolean = when (item.audience) {
        TickerAudience.ALL -> true
        TickerAudience.GUESTS -> isGuest
        TickerAudience.REGISTERED -> !isGuest
    }

    fun matchesContext(
        item: HomeTickerItem,
        activeCityNameAr: String = "",
        activeCityNameEn: String = "",
        activeSeasonKey: String = ""
    ): Boolean {
        val cityFilter = item.targetCityQuery.trim().lowercase(Locale.getDefault())
        if (cityFilter.isNotBlank()) {
            val cityMatch = activeCityNameAr.lowercase(Locale.getDefault()).contains(cityFilter) ||
                activeCityNameEn.lowercase(Locale.getDefault()).contains(cityFilter)
            if (!cityMatch) return false
        }
        val seasonFilter = item.targetSeasonKey.trim().lowercase(Locale.US)
        if (seasonFilter.isNotBlank()) {
            if (activeSeasonKey.trim().lowercase(Locale.US) != seasonFilter) return false
        }
        return true
    }

    fun resolveVisibleItems(
        bundle: HomeTickerBundle,
        isGuest: Boolean,
        activeCityNameAr: String = "",
        activeCityNameEn: String = "",
        activeSeasonKey: String = "",
        nowMillis: Long = System.currentTimeMillis(),
        timeZoneId: String? = null
    ): List<HomeTickerItem> {
        if (!bundle.config.enabled) return emptyList()
        return bundle.items
            .filter { item ->
                item.enabled &&
                    (item.textAr.isNotBlank() || item.textEn.isNotBlank()) &&
                    isWithinSchedule(item, nowMillis, timeZoneId) &&
                    matchesAudience(item, isGuest) &&
                    matchesContext(item, activeCityNameAr, activeCityNameEn, activeSeasonKey)
            }
            .sortedWith(
                compareByDescending<HomeTickerItem> { it.priority }
                    .thenBy { it.order }
                    .thenByDescending { it.updatedAtMs }
            )
    }

    /** Authenticated starter templates the Admin can insert manually with one click. */
    fun curatedAdminTemplates(): List<HomeTickerItem> = listOf(
        HomeTickerItem(
            id = "tpl_quran_baqarah_286",
            textAr = "﴿لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا﴾",
            textEn = "Allah does not burden a soul beyond that it can bear.",
            sourceRef = "سورة البقرة: 286",
            contentTypeKey = TickerContentType.QURAN_VERSE.key,
            iconKey = "menu_book",
            priority = 90,
            order = 0,
            displayDurationSec = 12,
            linkTypeKey = TickerLinkTarget.QURAN.key
        ),
        HomeTickerItem(
            id = "tpl_azkar_reminder",
            textAr = "لا تنسَ أذكار الصباح والمساء حصنٌ للمسلم وطمأنينة للقلب",
            textEn = "Remember your morning and evening adhkar for peace of heart",
            sourceRef = "أذكار مأثورة",
            contentTypeKey = TickerContentType.AZKAR_REMINDER.key,
            iconKey = "volunteer_activism",
            priority = 70,
            order = 1,
            displayDurationSec = 10,
            linkTypeKey = TickerLinkTarget.AZKAR.key
        ),
        HomeTickerItem(
            id = "tpl_prayer_reminder",
            textAr = "تابع مواقيت الصلاة بدقة مع تنبيهات الأذان المخصصة لمدينتك",
            textEn = "Follow accurate prayer times with custom adhan alerts for your city",
            sourceRef = "",
            contentTypeKey = TickerContentType.PRAYER_ALERT.key,
            iconKey = "schedule",
            priority = 60,
            order = 2,
            displayDurationSec = 10,
            linkTypeKey = TickerLinkTarget.PRAYER.key
        )
    )
}

/**
 * Offline-first cache + Firestore sync store for the Home Smart Ticker.
 * Persists the last valid bundle in `filesDir/home_ticker_cache.json`.
 */
object HomeTickerStore {
    private const val FILE_NAME = "home_ticker_cache.json"
    private val lock = Any()

    @Volatile
    private var cacheFile: File? = null

    private val _bundle = MutableStateFlow(HomeTickerBundle())
    val bundle: StateFlow<HomeTickerBundle> = _bundle.asStateFlow()

    fun init(context: Context) {
        val target = File(context.applicationContext.filesDir, FILE_NAME)
        synchronized(lock) {
            if (cacheFile?.absolutePath == target.absolutePath) return
            cacheFile = target
            if (target.exists()) {
                HomeTickerBundle.fromJsonString(runCatching { target.readText() }.getOrDefault(""))
                    ?.let { _bundle.value = it }
            }
        }
    }

    internal fun initForTest(file: File, initial: HomeTickerBundle = HomeTickerBundle()) {
        synchronized(lock) {
            cacheFile = file
            _bundle.value = initial
            writeToDiskLocked(file, initial)
        }
    }

    fun applyBundle(next: HomeTickerBundle) {
        synchronized(lock) {
            _bundle.value = next
            cacheFile?.let { writeToDiskLocked(it, next) }
        }
    }

    suspend fun syncFromFirestore(db: FirebaseFirestore): HomeTickerBundle? = runCatching {
        val cfgSnap = db.collection(HomeTickerConfig.CONFIG_COLLECTION)
            .document(HomeTickerConfig.CONFIG_DOC)
            .get()
            .await()
        val cfg = if (cfgSnap.exists()) parseConfig(cfgSnap.data.orEmpty()) else _bundle.value.config
        val itemsSnap = db.collection(HomeTickerConfig.ITEMS_COLLECTION).get().await()
        val items = itemsSnap.documents.mapNotNull { doc ->
            val data = doc.data ?: return@mapNotNull null
            parseItem(doc.id, data)
        }
        val next = HomeTickerBundle(
            config = cfg,
            items = items.sortedWith(compareByDescending<HomeTickerItem> { it.priority }.thenBy { it.order }),
            cachedAtMs = System.currentTimeMillis()
        )
        applyBundle(next)
        next
    }.getOrNull()

    fun observeRealtime(db: FirebaseFirestore): Pair<ListenerRegistration, ListenerRegistration> {
        val cfgReg = db.collection(HomeTickerConfig.CONFIG_COLLECTION)
            .document(HomeTickerConfig.CONFIG_DOC)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
                val cfg = parseConfig(snap.data.orEmpty())
                val cur = _bundle.value
                applyBundle(cur.copy(config = cfg, cachedAtMs = System.currentTimeMillis()))
            }
        val itemsReg = db.collection(HomeTickerConfig.ITEMS_COLLECTION)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val list = snap.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    parseItem(doc.id, data)
                }.sortedWith(compareByDescending<HomeTickerItem> { it.priority }.thenBy { it.order })
                val cur = _bundle.value
                applyBundle(cur.copy(items = list, cachedAtMs = System.currentTimeMillis()))
            }
        return cfgReg to itemsReg
    }

    suspend fun saveConfigToFirestore(
        db: FirebaseFirestore,
        draft: HomeTickerConfig,
        adminEmail: String
    ): Result<HomeTickerConfig> = runCatching {
        val safe = draft.normalized()
        val ref = db.collection(HomeTickerConfig.CONFIG_COLLECTION).document(HomeTickerConfig.CONFIG_DOC)
        val existing = ref.get().await()
        val nextVersion = if (existing.exists()) {
            (existing.getLong("configVersion") ?: safe.configVersion).coerceAtLeast(1L) + 1L
        } else 1L
        val now = Timestamp.now()
        val emailClean = adminEmail.trim().take(200)
        val payload = hashMapOf<String, Any>(
            "enabled" to safe.enabled,
            "displayModeKey" to safe.displayModeKey,
            "speedKey" to safe.speedKey,
            "directionKey" to safe.directionKey,
            "defaultBackgroundHex" to safe.defaultBackgroundHex,
            "defaultTextHex" to safe.defaultTextHex,
            "defaultIconHex" to safe.defaultIconHex,
            "showLastUpdated" to safe.showLastUpdated,
            "configVersion" to nextVersion,
            "updatedByEmail" to emailClean,
            "updatedAt" to now
        )
        if (!existing.exists()) {
            payload["createdAt"] = now
            ref.set(payload).await()
        } else {
            ref.set(payload, SetOptions.merge()).await()
        }
        val confirmed = safe.copy(
            configVersion = nextVersion,
            updatedByEmail = emailClean,
            lastUpdatedAtMs = now.toDate().time
        )
        applyBundle(_bundle.value.copy(config = confirmed, cachedAtMs = now.toDate().time))
        confirmed
    }

    suspend fun upsertItemInFirestore(
        db: FirebaseFirestore,
        draft: HomeTickerItem,
        adminEmail: String
    ): Result<HomeTickerItem> = runCatching {
        val safe = draft.normalized()
        val ref = db.collection(HomeTickerConfig.ITEMS_COLLECTION).document(safe.id)
        val existing = ref.get().await()
        val now = Timestamp.now()
        val payload = hashMapOf<String, Any>(
            "textAr" to safe.textAr,
            "textEn" to safe.textEn,
            "sourceRef" to safe.sourceRef,
            "contentTypeKey" to safe.contentTypeKey,
            "iconKey" to safe.iconKey,
            "backgroundHex" to safe.backgroundHex,
            "textHex" to safe.textHex,
            "iconHex" to safe.iconHex,
            "priority" to safe.priority,
            "order" to safe.order,
            "enabled" to safe.enabled,
            "startDateIso" to safe.startDateIso,
            "endDateIso" to safe.endDateIso,
            "startTime" to safe.startTime,
            "endTime" to safe.endTime,
            "displayDurationSec" to safe.displayDurationSec,
            "audienceKey" to safe.audienceKey,
            "targetCityQuery" to safe.targetCityQuery,
            "targetSeasonKey" to safe.targetSeasonKey,
            "linkTypeKey" to safe.linkTypeKey,
            "linkUrl" to safe.linkUrl,
            "updatedByEmail" to adminEmail.trim().take(200),
            "updatedAt" to now
        )
        if (!existing.exists()) {
            payload["createdAt"] = now
            ref.set(payload).await()
        } else {
            ref.set(payload, SetOptions.merge()).await()
        }
        val confirmed = safe.copy(
            createdAtMs = existing.getTimestamp("createdAt")?.toDate()?.time ?: now.toDate().time,
            updatedAtMs = now.toDate().time
        )
        val cur = _bundle.value
        val merged = (cur.items.filterNot { it.id == confirmed.id } + confirmed)
            .sortedWith(compareByDescending<HomeTickerItem> { it.priority }.thenBy { it.order })
        applyBundle(
            cur.copy(
                items = merged,
                config = cur.config.copy(lastUpdatedAtMs = now.toDate().time),
                cachedAtMs = now.toDate().time
            )
        )
        confirmed
    }

    suspend fun deleteItemInFirestore(
        db: FirebaseFirestore,
        itemId: String
    ): Result<Unit> = runCatching {
        val cleanId = itemId.trim()
        require(cleanId.isNotBlank()) { "Invalid ticker item ID" }
        db.collection(HomeTickerConfig.ITEMS_COLLECTION).document(cleanId).delete().await()
        val cur = _bundle.value
        val nowMs = System.currentTimeMillis()
        applyBundle(
            cur.copy(
                items = cur.items.filterNot { it.id == cleanId },
                config = cur.config.copy(lastUpdatedAtMs = nowMs),
                cachedAtMs = nowMs
            )
        )
    }

    private fun parseConfig(data: Map<String, Any>): HomeTickerConfig = HomeTickerConfig(
        enabled = data["enabled"] as? Boolean ?: true,
        displayModeKey = data["displayModeKey"] as? String ?: TickerDisplayMode.MARQUEE_SEQUENCE.key,
        speedKey = data["speedKey"] as? String ?: TickerSpeed.MEDIUM.key,
        directionKey = data["directionKey"] as? String ?: TickerDirection.RTL.key,
        defaultBackgroundHex = data["defaultBackgroundHex"] as? String ?: "#0B3B2E",
        defaultTextHex = data["defaultTextHex"] as? String ?: "#FDF8EC",
        defaultIconHex = data["defaultIconHex"] as? String ?: "#E5B94E",
        showLastUpdated = data["showLastUpdated"] as? Boolean ?: true,
        lastUpdatedAtMs = (data["updatedAt"] as? Timestamp)?.toDate()?.time ?: 0L,
        configVersion = ((data["configVersion"] as? Number)?.toLong() ?: 1L).coerceAtLeast(1L),
        updatedByEmail = data["updatedByEmail"] as? String ?: ""
    ).normalized()

    private fun parseItem(id: String, data: Map<String, Any>): HomeTickerItem = HomeTickerItem(
        id = id,
        textAr = data["textAr"] as? String ?: "",
        textEn = data["textEn"] as? String ?: "",
        sourceRef = data["sourceRef"] as? String ?: "",
        contentTypeKey = data["contentTypeKey"] as? String ?: TickerContentType.ANNOUNCEMENT.key,
        iconKey = data["iconKey"] as? String ?: "campaign",
        backgroundHex = data["backgroundHex"] as? String ?: "",
        textHex = data["textHex"] as? String ?: "",
        iconHex = data["iconHex"] as? String ?: "",
        priority = (data["priority"] as? Number)?.toInt() ?: 50,
        order = (data["order"] as? Number)?.toInt() ?: 0,
        enabled = data["enabled"] as? Boolean ?: true,
        startDateIso = data["startDateIso"] as? String ?: "",
        endDateIso = data["endDateIso"] as? String ?: "",
        startTime = data["startTime"] as? String ?: "",
        endTime = data["endTime"] as? String ?: "",
        displayDurationSec = (data["displayDurationSec"] as? Number)?.toInt() ?: 10,
        audienceKey = data["audienceKey"] as? String ?: TickerAudience.ALL.key,
        targetCityQuery = data["targetCityQuery"] as? String ?: "",
        targetSeasonKey = data["targetSeasonKey"] as? String ?: "",
        linkTypeKey = data["linkTypeKey"] as? String ?: TickerLinkTarget.NONE.key,
        linkUrl = data["linkUrl"] as? String ?: "",
        createdAtMs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L,
        updatedAtMs = (data["updatedAt"] as? Timestamp)?.toDate()?.time ?: 0L
    ).normalized()

    private fun writeToDiskLocked(file: File, bundle: HomeTickerBundle) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(bundle.toJsonString())
        }
    }
}
