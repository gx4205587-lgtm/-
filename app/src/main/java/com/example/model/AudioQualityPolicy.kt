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

/**
 * Global download audio quality policy controlled by Admin (`audio_quality_policy/global`).
 * Enforces which quality tiers are offered for NEW downloads without ever deleting or
 * modifying already-downloaded offline files on user devices.
 */
@Keep
data class AudioQualityPolicy(
    val lowEnabled: Boolean = true,
    val mediumEnabled: Boolean = true,
    val highEnabled: Boolean = true,
    val defaultQualityKey: String = AudioQuality.MEDIUM.key,
    val policyVersion: Long = 1L,
    val updatedByEmail: String = "",
    val updatedAtMs: Long = 0L
) {
    val defaultQuality: AudioQuality
        get() = AudioQuality.fromKeyOrDefault(defaultQualityKey, AudioQuality.MEDIUM)

    fun isEnabled(quality: AudioQuality): Boolean = when (quality) {
        AudioQuality.LOW -> lowEnabled
        AudioQuality.MEDIUM -> mediumEnabled
        AudioQuality.HIGH -> highEnabled
    }

    fun enabledQualities(): List<AudioQuality> =
        AudioQuality.entries.filter { isEnabled(it) }

    fun normalized(): AudioQualityPolicy {
        val safeLow = lowEnabled
        val safeMed = if (!lowEnabled && !mediumEnabled && !highEnabled) true else mediumEnabled
        val safeHigh = highEnabled
        val temp = copy(lowEnabled = safeLow, mediumEnabled = safeMed, highEnabled = safeHigh)
        val requestedDefault = AudioQuality.fromKeyOrDefault(defaultQualityKey, AudioQuality.MEDIUM)
        val safeDefault = if (temp.isEnabled(requestedDefault)) {
            requestedDefault
        } else {
            temp.enabledQualities().firstOrNull() ?: AudioQuality.MEDIUM
        }
        return temp.copy(
            defaultQualityKey = safeDefault.key,
            policyVersion = policyVersion.coerceAtLeast(1L)
        )
    }

    /** Prevents disabling the last remaining enabled quality tier. */
    fun canSetTierEnabled(quality: AudioQuality, enabled: Boolean): Boolean {
        if (enabled) return true
        val otherEnabledCount = AudioQuality.entries.count { it != quality && isEnabled(it) }
        return otherEnabledCount >= 1
    }

    fun withTierEnabled(quality: AudioQuality, enabled: Boolean): AudioQualityPolicy {
        if (!canSetTierEnabled(quality, enabled)) return this
        val next = when (quality) {
            AudioQuality.LOW -> copy(lowEnabled = enabled)
            AudioQuality.MEDIUM -> copy(mediumEnabled = enabled)
            AudioQuality.HIGH -> copy(highEnabled = enabled)
        }
        return next.normalized()
    }

    /** Returns the user's preferred quality if allowed by policy, otherwise the policy default. */
    fun effectiveDefault(userPreferred: AudioQuality? = null): AudioQuality {
        val norm = normalized()
        if (userPreferred != null && norm.isEnabled(userPreferred)) return userPreferred
        if (norm.isEnabled(norm.defaultQuality)) return norm.defaultQuality
        return norm.enabledQualities().firstOrNull() ?: AudioQuality.MEDIUM
    }

    /** Filters available source variants so admin-disabled tiers are never offered for new downloads. */
    fun enforceOn(variants: List<AudioQualityVariant>): List<AudioQualityVariant> {
        val norm = normalized()
        return variants.filter { norm.isEnabled(it.quality) }
    }

    /** Returns source variants that exist on the source but are currently disabled by Admin policy. */
    fun disabledFrom(variants: List<AudioQualityVariant>): List<AudioQualityVariant> {
        val norm = normalized()
        return variants.filter { !norm.isEnabled(it.quality) }
    }

    fun toJsonString(): String = JSONObject().apply {
        put("lowEnabled", lowEnabled)
        put("mediumEnabled", mediumEnabled)
        put("highEnabled", highEnabled)
        put("defaultQualityKey", normalized().defaultQualityKey)
        put("policyVersion", policyVersion.coerceAtLeast(1L))
        put("updatedByEmail", updatedByEmail)
        put("updatedAtMs", updatedAtMs)
    }.toString()

    companion object {
        const val COLLECTION = "audio_quality_policy"
        const val DOC_GLOBAL = "global"

        fun fromJsonString(raw: String): AudioQualityPolicy? = runCatching {
            val o = JSONObject(raw)
            AudioQualityPolicy(
                lowEnabled = o.optBoolean("lowEnabled", true),
                mediumEnabled = o.optBoolean("mediumEnabled", true),
                highEnabled = o.optBoolean("highEnabled", true),
                defaultQualityKey = o.optString("defaultQualityKey", AudioQuality.MEDIUM.key),
                policyVersion = o.optLong("policyVersion", 1L).coerceAtLeast(1L),
                updatedByEmail = o.optString("updatedByEmail", ""),
                updatedAtMs = o.optLong("updatedAtMs", 0L)
            ).normalized()
        }.getOrNull()
    }
}

/**
 * Computes honest estimated storage savings comparing a variant against the largest available variant.
 */
object AudioQualitySavingsHelper {
    fun savingsPercentVsLargest(
        candidate: AudioQualityVariant,
        allVariants: List<AudioQualityVariant>
    ): Int {
        if (candidate.estimatedSizeBytes <= 0L) return 0
        val maxBytes = allVariants.maxOfOrNull { it.estimatedSizeBytes } ?: return 0
        if (maxBytes <= candidate.estimatedSizeBytes || maxBytes <= 0L) return 0
        val pct = (((maxBytes - candidate.estimatedSizeBytes).toDouble() / maxBytes.toDouble()) * 100.0).toInt()
        return pct.coerceIn(1, 95)
    }

    fun estimateFullMushafBytes(bitrateKbps: Int): Long =
        AudioQualityResolver.estimateFullMushafBytes(bitrateKbps)
}

/**
 * Local + optional Firestore store for [AudioQualityPolicy].
 * Always fails safely to local cache / default all-enabled policy without breaking offline mode.
 */
object AudioQualityPolicyStore {
    private const val FILE_NAME = "audio_quality_policy.json"
    private val lock = Any()

    @Volatile
    private var policyFile: File? = null

    private val _policy = MutableStateFlow(AudioQualityPolicy())
    val policy: StateFlow<AudioQualityPolicy> = _policy.asStateFlow()

    fun init(context: Context) {
        val target = File(context.applicationContext.filesDir, FILE_NAME)
        synchronized(lock) {
            if (policyFile?.absolutePath == target.absolutePath) return
            policyFile = target
            if (target.exists()) {
                AudioQualityPolicy.fromJsonString(runCatching { target.readText() }.getOrDefault(""))
                    ?.let { _policy.value = it }
            }
        }
    }

    internal fun initForTest(file: File, initialPolicy: AudioQualityPolicy = AudioQualityPolicy()) {
        synchronized(lock) {
            policyFile = file
            val norm = initialPolicy.normalized()
            _policy.value = norm
            writeToDiskLocked(file, norm)
        }
    }

    fun applyPolicy(newPolicy: AudioQualityPolicy) {
        val safe = newPolicy.normalized()
        synchronized(lock) {
            _policy.value = safe
            policyFile?.let { writeToDiskLocked(it, safe) }
        }
    }

    suspend fun syncFromFirestore(firestore: FirebaseFirestore): AudioQualityPolicy? {
        return runCatching {
            val snap = firestore.collection(AudioQualityPolicy.COLLECTION)
                .document(AudioQualityPolicy.DOC_GLOBAL)
                .get()
                .await()
            if (!snap.exists()) return@runCatching null
            val loaded = AudioQualityPolicy(
                lowEnabled = snap.getBoolean("lowEnabled") ?: true,
                mediumEnabled = snap.getBoolean("mediumEnabled") ?: true,
                highEnabled = snap.getBoolean("highEnabled") ?: true,
                defaultQualityKey = snap.getString("defaultQualityKey") ?: AudioQuality.MEDIUM.key,
                policyVersion = (snap.getLong("policyVersion") ?: 1L).coerceAtLeast(1L),
                updatedByEmail = snap.getString("updatedByEmail").orEmpty(),
                updatedAtMs = snap.getTimestamp("updatedAt")?.toDate()?.time ?: System.currentTimeMillis()
            ).normalized()
            applyPolicy(loaded)
            loaded
        }.getOrNull()
    }

    /**
     * Persists the global quality policy to Firestore first and updates local cache ONLY after
     * server confirmation so Admin feedback strictly reflects DB state.
     */
    suspend fun saveToFirestore(
        firestore: FirebaseFirestore,
        draft: AudioQualityPolicy,
        updatedByEmail: String
    ): Result<AudioQualityPolicy> {
        val safe = draft.normalized()
        val ref = firestore.collection(AudioQualityPolicy.COLLECTION)
            .document(AudioQualityPolicy.DOC_GLOBAL)
        return runCatching {
            val existing = ref.get().await()
            val nextVersion = if (existing.exists()) {
                (existing.getLong("policyVersion") ?: safe.policyVersion).coerceAtLeast(1L) + 1L
            } else {
                safe.policyVersion.coerceAtLeast(1L)
            }
            val now = Timestamp.now()
            val emailClean = updatedByEmail.trim().take(200)
            val payload = hashMapOf<String, Any>(
                "lowEnabled" to safe.lowEnabled,
                "mediumEnabled" to safe.mediumEnabled,
                "highEnabled" to safe.highEnabled,
                "defaultQualityKey" to safe.defaultQualityKey,
                "policyVersion" to nextVersion,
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
                policyVersion = nextVersion,
                updatedByEmail = emailClean,
                updatedAtMs = now.toDate().time
            )
            applyPolicy(confirmed)
            confirmed
        }
    }

    private fun writeToDiskLocked(file: File, policy: AudioQualityPolicy) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(policy.toJsonString())
        }
    }
}
