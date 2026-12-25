package com.example.model

import android.content.Context
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.io.File
import java.util.Locale

enum class LogoAnimationStyle(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val descriptionAr: String
) {
    ROYAL_REVEAL(
        key = "royal_reveal",
        labelAr = "ظهور ملكي متدرج",
        labelEn = "Royal Reveal",
        descriptionAr = "ظهور تدريجي للهلال والمصحف مع إضاءة ولمعان ذهبي ناعم"
    ),
    GOLDEN_ORBIT(
        key = "golden_orbit",
        labelAr = "دوران زخرفي هادئ",
        labelEn = "Golden Orbit",
        descriptionAr = "دوران بطيء للزخرفة الإسلامية مع ثبات الهلال وتوهج خفيف"
    ),
    SHIMMER_BREATH(
        key = "shimmer_breath",
        labelAr = "تنفس ولمعان ذهبي",
        labelEn = "Shimmer Breath",
        descriptionAr = "توهج هادئ متكرر وانعكاس ضوئي انسيابي على الشعار"
    ),
    SERENE_FADE(
        key = "serene_fade",
        labelAr = "ظهور هادئ بسيط",
        labelEn = "Serene Fade",
        descriptionAr = "انتقال ناعم وبسيط مناسب لتقليل الحركة"
    );

    companion object {
        fun fromKey(key: String?): LogoAnimationStyle =
            entries.firstOrNull { it.key == key?.trim()?.lowercase(Locale.US) } ?: ROYAL_REVEAL
    }
}

enum class LogoAnimationSpeed(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val multiplier: Float
) {
    SLOW("slow", "بطيئة", "Slow", 0.65f),
    NORMAL("normal", "متوسطة", "Normal", 1.0f),
    FAST("fast", "سريعة", "Fast", 1.45f);

    companion object {
        fun fromKey(key: String?): LogoAnimationSpeed =
            entries.firstOrNull { it.key == key?.trim()?.lowercase(Locale.US) } ?: NORMAL
    }
}

@Keep
data class BrandLogoConfig(
    val animationEnabled: Boolean = true,
    val styleKey: String = LogoAnimationStyle.ROYAL_REVEAL.key,
    val speedKey: String = LogoAnimationSpeed.NORMAL.key,
    val splashDurationMs: Int = 2500,
    val glowIntensity: Float = 0.72f,
    val repeatCalmly: Boolean = true,
    val useVectorEmblem: Boolean = true,
    val customLogoUrl: String = "",
    val customLogoLocalPath: String = "",
    val configVersion: Long = 1L,
    val updatedByEmail: String = "",
    val updatedAtMs: Long = 0L
) {
    val style: LogoAnimationStyle get() = LogoAnimationStyle.fromKey(styleKey)
    val speed: LogoAnimationSpeed get() = LogoAnimationSpeed.fromKey(speedKey)

    fun safeCustomLogoUrl(): String? {
        val u = customLogoUrl.trim()
        return if (u.startsWith("https://", ignoreCase = true) && u.length <= 500 && !u.contains(" ")) u else null
    }

    fun normalized(): BrandLogoConfig = copy(
        styleKey = style.key,
        speedKey = speed.key,
        splashDurationMs = splashDurationMs.coerceIn(800, 4000),
        glowIntensity = glowIntensity.coerceIn(0f, 1f),
        customLogoUrl = customLogoUrl.trim().takeIf { it.startsWith("https://", ignoreCase = true) && it.length <= 500 }.orEmpty(),
        customLogoLocalPath = customLogoLocalPath.trim().take(400),
        configVersion = configVersion.coerceAtLeast(1L),
        updatedByEmail = updatedByEmail.trim().take(200)
    )

    fun toJsonString(): String = JSONObject().apply {
        put("animationEnabled", animationEnabled)
        put("styleKey", normalized().styleKey)
        put("speedKey", normalized().speedKey)
        put("splashDurationMs", normalized().splashDurationMs)
        put("glowIntensity", normalized().glowIntensity.toDouble())
        put("repeatCalmly", repeatCalmly)
        put("useVectorEmblem", useVectorEmblem)
        put("customLogoUrl", normalized().customLogoUrl)
        put("customLogoLocalPath", normalized().customLogoLocalPath)
        put("configVersion", normalized().configVersion)
        put("updatedByEmail", normalized().updatedByEmail)
        put("updatedAtMs", updatedAtMs)
    }.toString()

    companion object {
        const val COLLECTION = "brand_logo_config"
        const val DOC_GLOBAL = "global"

        fun default(): BrandLogoConfig = BrandLogoConfig()

        fun fromJsonString(raw: String): BrandLogoConfig? = runCatching {
            val o = JSONObject(raw)
            BrandLogoConfig(
                animationEnabled = o.optBoolean("animationEnabled", true),
                styleKey = o.optString("styleKey", LogoAnimationStyle.ROYAL_REVEAL.key),
                speedKey = o.optString("speedKey", LogoAnimationSpeed.NORMAL.key),
                splashDurationMs = o.optInt("splashDurationMs", 2500),
                glowIntensity = o.optDouble("glowIntensity", 0.72).toFloat(),
                repeatCalmly = o.optBoolean("repeatCalmly", true),
                useVectorEmblem = o.optBoolean("useVectorEmblem", true),
                customLogoUrl = o.optString("customLogoUrl", ""),
                customLogoLocalPath = o.optString("customLogoLocalPath", ""),
                configVersion = o.optLong("configVersion", 1L).coerceAtLeast(1L),
                updatedByEmail = o.optString("updatedByEmail", ""),
                updatedAtMs = o.optLong("updatedAtMs", 0L)
            ).normalized()
        }.getOrNull()
    }
}

/**
 * Offline-first local cache + Firestore sync store for [BrandLogoConfig].
 * Keeps splash & brand screens instant with zero startup network blocking.
 */
object BrandLogoStore {
    private const val FILE_NAME = "brand_logo_config.json"
    private val lock = Any()

    @Volatile
    private var cacheFile: File? = null

    private val _config = MutableStateFlow(BrandLogoConfig.default())
    val config: StateFlow<BrandLogoConfig> = _config.asStateFlow()

    fun init(context: Context) {
        val target = File(context.applicationContext.filesDir, FILE_NAME)
        synchronized(lock) {
            if (cacheFile?.absolutePath == target.absolutePath) return
            cacheFile = target
            if (target.exists()) {
                BrandLogoConfig.fromJsonString(runCatching { target.readText() }.getOrDefault(""))
                    ?.let { _config.value = it }
            }
        }
    }

    internal fun initForTest(file: File, initial: BrandLogoConfig = BrandLogoConfig.default()) {
        synchronized(lock) {
            cacheFile = file
            val safe = initial.normalized()
            _config.value = safe
            writeToDiskLocked(file, safe)
        }
    }

    fun applyLocal(next: BrandLogoConfig) {
        val safe = next.normalized()
        synchronized(lock) {
            _config.value = safe
            cacheFile?.let { writeToDiskLocked(it, safe) }
        }
    }

    suspend fun syncFromFirestore(db: FirebaseFirestore): BrandLogoConfig? = runCatching {
        val snap = db.collection(BrandLogoConfig.COLLECTION)
            .document(BrandLogoConfig.DOC_GLOBAL)
            .get()
            .await()
        if (!snap.exists()) return@runCatching null
        val curLocal = _config.value.customLogoLocalPath
        val loaded = BrandLogoConfig(
            animationEnabled = snap.getBoolean("animationEnabled") ?: true,
            styleKey = snap.getString("styleKey") ?: LogoAnimationStyle.ROYAL_REVEAL.key,
            speedKey = snap.getString("speedKey") ?: LogoAnimationSpeed.NORMAL.key,
            splashDurationMs = (snap.getLong("splashDurationMs") ?: 2500L).toInt(),
            glowIntensity = (snap.getDouble("glowIntensity") ?: 0.72).toFloat(),
            repeatCalmly = snap.getBoolean("repeatCalmly") ?: true,
            useVectorEmblem = snap.getBoolean("useVectorEmblem") ?: true,
            customLogoUrl = snap.getString("customLogoUrl").orEmpty(),
            customLogoLocalPath = curLocal,
            configVersion = (snap.getLong("configVersion") ?: 1L).coerceAtLeast(1L),
            updatedByEmail = snap.getString("updatedByEmail").orEmpty(),
            updatedAtMs = snap.getTimestamp("updatedAt")?.toDate()?.time ?: System.currentTimeMillis()
        ).normalized()
        applyLocal(loaded)
        loaded
    }.getOrNull()

    suspend fun saveToFirestore(
        db: FirebaseFirestore,
        draft: BrandLogoConfig,
        adminEmail: String
    ): Result<BrandLogoConfig> = runCatching {
        val safe = draft.normalized()
        val ref = db.collection(BrandLogoConfig.COLLECTION).document(BrandLogoConfig.DOC_GLOBAL)
        val existing = ref.get().await()
        val nextVersion = if (existing.exists()) {
            (existing.getLong("configVersion") ?: safe.configVersion).coerceAtLeast(1L) + 1L
        } else 1L
        val now = Timestamp.now()
        val emailClean = adminEmail.trim().take(200)
        val payload = hashMapOf<String, Any>(
            "animationEnabled" to safe.animationEnabled,
            "styleKey" to safe.styleKey,
            "speedKey" to safe.speedKey,
            "splashDurationMs" to safe.splashDurationMs,
            "glowIntensity" to safe.glowIntensity.toDouble(),
            "repeatCalmly" to safe.repeatCalmly,
            "useVectorEmblem" to safe.useVectorEmblem,
            "customLogoUrl" to safe.customLogoUrl,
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
            updatedAtMs = now.toDate().time
        )
        applyLocal(confirmed)
        confirmed
    }

    private fun writeToDiskLocked(file: File, cfg: BrandLogoConfig) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(cfg.toJsonString())
        }
    }
}
