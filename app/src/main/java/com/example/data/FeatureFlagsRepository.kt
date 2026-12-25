package com.example.data

import com.example.model.AdminSection
import com.example.model.AppFeatureKey
import com.example.model.FeatureFlagDoc
import com.example.model.FeatureVisibility
import com.example.model.LinkedDeviceDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore repository for remote feature visibility controls (`feature_flags/{key}`)
 * and per-user linked devices (`users/{uid}/devices/{deviceId}`).
 */
class FeatureFlagsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    fun observeFeatureFlags(userId: String): Flow<Map<String, FeatureFlagDoc>> =
        db.collection("feature_flags")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    val parsed = doc.toObject(FeatureFlagDoc::class.java)?.copy(
                        id = doc.id,
                        featureKey = doc.getString("featureKey").orEmpty().ifBlank { doc.id }
                    )
                    parsed?.takeIf { it.featureKey.isNotBlank() }
                }.associateBy { it.featureKey }
            }
            .catch { handleStreamError(it, OperationType.LIST, "feature_flags", userId) }

    suspend fun saveFeatureFlagAdmin(flag: FeatureFlagDoc): Result<Unit> {
        val safeKey = flag.featureKey.trim().lowercase()
        val path = "feature_flags/$safeKey"
        return try {
            val uid = requireUserId()
            require(safeKey in AppFeatureKey.ALL_KEYS) { "Invalid feature key: $safeKey" }
            val safeVisibility = if (flag.visibility in FeatureVisibility.VALID_KEYS) flag.visibility else FeatureVisibility.ALL.key
            val ref = db.collection("feature_flags").document(safeKey)
            val snap = ref.get().await()
            val email = auth.currentUser?.email.orEmpty().take(200)
            val msgAr = flag.lockedMessageAr.trim().take(300)
            val msgEn = flag.lockedMessageEn.trim().take(300)

            val payload = mutableMapOf<String, Any>(
                "featureKey" to safeKey,
                "enabled" to flag.enabled,
                "visibility" to safeVisibility,
                "lockedMessageAr" to msgAr,
                "lockedMessageEn" to msgEn,
                "updatedByEmail" to email,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }

            runCatching {
                val logRef = db.collection("admin_logs").document()
                logRef.set(
                    mapOf(
                        "actorUid" to uid,
                        "actorEmail" to email,
                        "action" to "feature_flag_updated",
                        "target" to "$safeKey:$safeVisibility:${if (flag.enabled) "on" else "off"}",
                        "section" to AdminSection.FEATURE_FLAGS.key,
                        "targetCollection" to "feature_flags",
                        "targetDocId" to safeKey,
                        "canUndo" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedDefaultFeatureFlagsAdmin(): Result<Int> {
        val path = "feature_flags"
        return try {
            requireUserId()
            val existing = db.collection("feature_flags").get().await().documents.map { it.id }.toSet()
            var created = 0
            val email = auth.currentUser?.email.orEmpty().take(200)
            for (feature in AppFeatureKey.entries) {
                if (feature.key !in existing) {
                    val payload = mapOf(
                        "featureKey" to feature.key,
                        "enabled" to true,
                        "visibility" to feature.defaultVisibility.key,
                        "lockedMessageAr" to feature.defaultLockedMsgAr.take(300),
                        "lockedMessageEn" to feature.defaultLockedMsgEn.take(300),
                        "updatedByEmail" to email,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    db.collection("feature_flags").document(feature.key).set(payload, SetOptions.merge()).await()
                    created++
                }
            }
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeLinkedDevices(userId: String): Flow<List<LinkedDeviceDoc>> =
        db.collection("users").document(userId).collection("devices")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toObject(LinkedDeviceDoc::class.java)?.copy(id = it.id) }
                    .sortedByDescending { it.lastActiveAtMs }
            }
            .catch { handleStreamError(it, OperationType.LIST, "users/$userId/devices", userId) }

    suspend fun registerLinkedDevice(
        userId: String,
        deviceId: String,
        deviceName: String,
        appVersion: String
    ): Result<Unit> {
        val safeDeviceId = deviceId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128).ifBlank { return Result.success(Unit) }
        val path = "users/$userId/devices/$safeDeviceId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch." }
            val ref = db.collection("users").document(userId).collection("devices").document(safeDeviceId)
            val snap = ref.get().await()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "deviceId" to safeDeviceId,
                "deviceName" to deviceName.trim().take(120).ifBlank { "Android Device" },
                "platform" to "android",
                "appVersion" to appVersion.trim().take(32).ifBlank { "1.0" },
                "lastActiveAtMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeLinkedDevice(userId: String, deviceId: String): Result<Unit> {
        val path = "users/$userId/devices/$deviceId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch." }
            db.collection("users").document(userId).collection("devices").document(deviceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
