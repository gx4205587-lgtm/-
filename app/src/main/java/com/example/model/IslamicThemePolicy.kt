package com.example.model

import android.content.Context
import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.io.File

/**
 * Global admin-managed policy controlling Islamic theme visibility, priority order,
 * guest vs. registered defaults, separate Mushaf theme, seasonal scheduling, and moon-sighting offset.
 */
@Keep
data class IslamicThemePolicy(
    val allowUserThemeSelection: Boolean = true,
    val forceAdminTheme: Boolean = false,
    val forcedThemeKey: String = "",
    val defaultGuestThemeKey: String = IslamicSeasonPresets.KEY_DEFAULT,
    val defaultRegisteredThemeKey: String = IslamicSeasonPresets.KEY_DEFAULT,
    val separateMushafThemeEnabled: Boolean = false,
    val mushafThemeKey: String = "calm_reading",
    val autoSeasonalEnabled: Boolean = true,
    val globalHijriOffsetDays: Int = 0,
    val previousThemeKey: String = IslamicSeasonPresets.KEY_DEFAULT,
    val policyVersion: Long = 1L,
    val updatedByEmail: String = "",
    val updatedAtMs: Long = 0L
) {
    fun normalized(): IslamicThemePolicy = copy(
        forcedThemeKey = forcedThemeKey.trim().take(60),
        defaultGuestThemeKey = defaultGuestThemeKey.trim().ifBlank { IslamicSeasonPresets.KEY_DEFAULT }.take(60),
        defaultRegisteredThemeKey = defaultRegisteredThemeKey.trim().ifBlank { IslamicSeasonPresets.KEY_DEFAULT }.take(60),
        mushafThemeKey = mushafThemeKey.trim().ifBlank { "calm_reading" }.take(60),
        globalHijriOffsetDays = globalHijriOffsetDays.coerceIn(-2, 2),
        previousThemeKey = previousThemeKey.trim().ifBlank { IslamicSeasonPresets.KEY_DEFAULT }.take(60),
        policyVersion = policyVersion.coerceAtLeast(1L),
        updatedByEmail = updatedByEmail.trim().take(200)
    )

    fun toJsonString(): String {
        val safe = normalized()
        return JSONObject().apply {
            put("allowUserThemeSelection", safe.allowUserThemeSelection)
            put("forceAdminTheme", safe.forceAdminTheme)
            put("forcedThemeKey", safe.forcedThemeKey)
            put("defaultGuestThemeKey", safe.defaultGuestThemeKey)
            put("defaultRegisteredThemeKey", safe.defaultRegisteredThemeKey)
            put("separateMushafThemeEnabled", safe.separateMushafThemeEnabled)
            put("mushafThemeKey", safe.mushafThemeKey)
            put("autoSeasonalEnabled", safe.autoSeasonalEnabled)
            put("globalHijriOffsetDays", safe.globalHijriOffsetDays)
            put("previousThemeKey", safe.previousThemeKey)
            put("policyVersion", safe.policyVersion)
            put("updatedByEmail", safe.updatedByEmail)
            put("updatedAtMs", safe.updatedAtMs)
        }.toString()
    }

    companion object {
        const val COLLECTION = "theme_policy"
        const val DOC_GLOBAL = "global"

        fun default(): IslamicThemePolicy = IslamicThemePolicy()

        fun fromJsonString(raw: String): IslamicThemePolicy? = runCatching {
            val o = JSONObject(raw)
            IslamicThemePolicy(
                allowUserThemeSelection = o.optBoolean("allowUserThemeSelection", true),
                forceAdminTheme = o.optBoolean("forceAdminTheme", false),
                forcedThemeKey = o.optString("forcedThemeKey", ""),
                defaultGuestThemeKey = o.optString("defaultGuestThemeKey", IslamicSeasonPresets.KEY_DEFAULT),
                defaultRegisteredThemeKey = o.optString("defaultRegisteredThemeKey", IslamicSeasonPresets.KEY_DEFAULT),
                separateMushafThemeEnabled = o.optBoolean("separateMushafThemeEnabled", false),
                mushafThemeKey = o.optString("mushafThemeKey", "calm_reading"),
                autoSeasonalEnabled = o.optBoolean("autoSeasonalEnabled", true),
                globalHijriOffsetDays = o.optInt("globalHijriOffsetDays", 0),
                previousThemeKey = o.optString("previousThemeKey", IslamicSeasonPresets.KEY_DEFAULT),
                policyVersion = o.optLong("policyVersion", 1L).coerceAtLeast(1L),
                updatedByEmail = o.optString("updatedByEmail", ""),
                updatedAtMs = o.optLong("updatedAtMs", 0L)
            ).normalized()
        }.getOrNull()
    }
}

/**
 * Offline-first local JSON cache + real-time Firestore cloud sync store for [IslamicThemePolicy].
 * Prevents stale older policy versions from overwriting newer local/server state.
 */
object IslamicThemePolicyStore {
    private const val FILE_NAME = "islamic_theme_policy.json"
    private val lock = Any()

    @Volatile
    private var cacheFile: File? = null

    private val _policy = MutableStateFlow(IslamicThemePolicy.default())
    val policy: StateFlow<IslamicThemePolicy> = _policy.asStateFlow()

    fun init(context: Context) {
        val target = File(context.applicationContext.filesDir, FILE_NAME)
        synchronized(lock) {
            if (cacheFile?.absolutePath == target.absolutePath) return
            cacheFile = target
            if (target.exists()) {
                IslamicThemePolicy.fromJsonString(runCatching { target.readText() }.getOrDefault(""))
                    ?.let { _policy.value = it }
            }
        }
    }

    internal fun initForTest(file: File, initial: IslamicThemePolicy = IslamicThemePolicy.default()) {
        synchronized(lock) {
            cacheFile = file
            val safe = initial.normalized()
            _policy.value = safe
            writeLocked(file, safe)
        }
    }

    /**
     * Returns true if [incoming] should replace [current] based on monotonically increasing
     * policyVersion and updatedAtMs, preventing stale caches/reads from regressing live themes.
     */
    fun isNewerOrEqual(incoming: IslamicThemePolicy, current: IslamicThemePolicy): Boolean {
        val incVer = incoming.policyVersion.coerceAtLeast(1L)
        val curVer = current.policyVersion.coerceAtLeast(1L)
        return when {
            incVer > curVer -> true
            incVer < curVer -> false
            incoming.updatedAtMs > current.updatedAtMs -> true
            incoming.updatedAtMs == 0L && current.updatedAtMs == 0L -> true
            else -> incoming.updatedAtMs == current.updatedAtMs
        }
    }

    /**
     * Applies [next] locally. When [force] is false, ignores older stale versions.
     */
    fun applyLocal(next: IslamicThemePolicy, force: Boolean = false): Boolean {
        val safe = next.normalized()
        synchronized(lock) {
            if (!force && !isNewerOrEqual(safe, _policy.value)) {
                return false
            }
            _policy.value = safe
            cacheFile?.let { writeLocked(it, safe) }
            return true
        }
    }

    /**
     * Updates shared policy flags received from the central `app_settings/theme` snapshot
     * so guests and signed-in devices always honor `allowUserThemeSelection`,
     * `autoSeasonalEnabled`, `separateMushafThemeEnabled`, `mushafThemeKey`, and Hijri offset.
     */
    fun syncFlagsFromPublishedTheme(published: GlobalPublishedTheme) {
        synchronized(lock) {
            val current = _policy.value
            val updated = current.copy(
                allowUserThemeSelection = published.allowUserThemeSelection,
                autoSeasonalEnabled = published.autoSeasonalEnabled,
                separateMushafThemeEnabled = published.separateMushafThemeEnabled,
                mushafThemeKey = published.mushafThemeKey.ifBlank { current.mushafThemeKey },
                globalHijriOffsetDays = published.globalHijriOffsetDays.coerceIn(-2, 2),
                previousThemeKey = published.previousThemeKey.ifBlank { current.previousThemeKey },
                updatedAtMs = maxOf(current.updatedAtMs, published.updatedAtMs)
            ).normalized()
            _policy.value = updated
            cacheFile?.let { writeLocked(it, updated) }
        }
    }

    private fun fromSnapshot(snap: DocumentSnapshot): IslamicThemePolicy? {
        if (!snap.exists()) return null
        val estimatedTs = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return IslamicThemePolicy(
            allowUserThemeSelection = snap.getBoolean("allowUserThemeSelection") ?: true,
            forceAdminTheme = snap.getBoolean("forceAdminTheme") ?: false,
            forcedThemeKey = snap.getString("forcedThemeKey").orEmpty(),
            defaultGuestThemeKey = snap.getString("defaultGuestThemeKey").orEmpty()
                .ifBlank { IslamicSeasonPresets.KEY_DEFAULT },
            defaultRegisteredThemeKey = snap.getString("defaultRegisteredThemeKey").orEmpty()
                .ifBlank { IslamicSeasonPresets.KEY_DEFAULT },
            separateMushafThemeEnabled = snap.getBoolean("separateMushafThemeEnabled") ?: false,
            mushafThemeKey = snap.getString("mushafThemeKey").orEmpty().ifBlank { "calm_reading" },
            autoSeasonalEnabled = snap.getBoolean("autoSeasonalEnabled") ?: true,
            globalHijriOffsetDays = (snap.getLong("globalHijriOffsetDays") ?: 0L).toInt(),
            previousThemeKey = snap.getString("previousThemeKey").orEmpty()
                .ifBlank { IslamicSeasonPresets.KEY_DEFAULT },
            policyVersion = (snap.getLong("policyVersion") ?: 1L).coerceAtLeast(1L),
            updatedByEmail = snap.getString("updatedByEmail").orEmpty(),
            updatedAtMs = estimatedTs?.toDate()?.time ?: 0L
        ).normalized()
    }

    fun observeRealtime(db: FirebaseFirestore): ListenerRegistration =
        db.collection(IslamicThemePolicy.COLLECTION)
            .document(IslamicThemePolicy.DOC_GLOBAL)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) return@addSnapshotListener
                val loaded = fromSnapshot(snap) ?: return@addSnapshotListener
                // Only reject stale cached snapshots if we already have a newer confirmed version
                applyLocal(loaded, force = !snap.metadata.isFromCache && loaded.policyVersion > _policy.value.policyVersion)
            }

    suspend fun syncFromFirestore(db: FirebaseFirestore): IslamicThemePolicy? = try {
        val snap = db.collection(IslamicThemePolicy.COLLECTION)
            .document(IslamicThemePolicy.DOC_GLOBAL)
            .get()
            .await()
        val loaded = fromSnapshot(snap) ?: return null
        applyLocal(loaded, force = false)
        _policy.value
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    suspend fun saveToFirestore(
        db: FirebaseFirestore,
        draft: IslamicThemePolicy,
        adminEmail: String
    ): Result<IslamicThemePolicy> = try {
        val safe = draft.normalized()
        val ref = db.collection(IslamicThemePolicy.COLLECTION).document(IslamicThemePolicy.DOC_GLOBAL)
        val existing = ref.get().await()
        val remoteVer = if (existing.exists()) {
            (existing.getLong("policyVersion") ?: 1L).coerceAtLeast(1L)
        } else 0L
        val nextVersion = maxOf(remoteVer, safe.policyVersion.coerceAtLeast(1L)) + 1L
        val emailClean = adminEmail.trim().take(200)
        val payload = hashMapOf<String, Any>(
            "allowUserThemeSelection" to safe.allowUserThemeSelection,
            "forceAdminTheme" to safe.forceAdminTheme,
            "forcedThemeKey" to safe.forcedThemeKey,
            "defaultGuestThemeKey" to safe.defaultGuestThemeKey,
            "defaultRegisteredThemeKey" to safe.defaultRegisteredThemeKey,
            "separateMushafThemeEnabled" to safe.separateMushafThemeEnabled,
            "mushafThemeKey" to safe.mushafThemeKey,
            "autoSeasonalEnabled" to safe.autoSeasonalEnabled,
            "globalHijriOffsetDays" to safe.globalHijriOffsetDays,
            "previousThemeKey" to safe.previousThemeKey,
            "policyVersion" to nextVersion,
            "updatedByEmail" to emailClean,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!existing.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            ref.set(payload).await()
        } else {
            ref.set(payload, SetOptions.merge()).await()
        }
        val confirmed = safe.copy(
            policyVersion = nextVersion,
            updatedByEmail = emailClean,
            updatedAtMs = System.currentTimeMillis()
        )
        applyLocal(confirmed, force = true)
        Result.success(confirmed)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun writeLocked(file: File, policy: IslamicThemePolicy) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(policy.toJsonString())
        }
    }
}
