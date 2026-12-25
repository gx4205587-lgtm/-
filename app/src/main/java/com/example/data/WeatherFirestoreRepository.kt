package com.example.data

import com.example.model.WeatherAdminSecretMetaDoc
import com.example.model.WeatherAlertDoc
import com.example.model.WeatherAlertSeverity
import com.example.model.WeatherAlertType
import com.example.model.WeatherErrorLogDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WeatherFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun actorEmail(): String = auth.currentUser?.email.orEmpty().take(200)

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

    fun observeWeatherAlerts(userId: String): Flow<List<WeatherAlertDoc>> =
        db.collection("weather_alerts")
            .snapshots()
            .map { snap ->
                snap.toObjects(WeatherAlertDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.issuedAtMs }
            }
            .catch { handleStreamError(it, OperationType.LIST, "weather_alerts", userId) }

    fun observeWeatherErrorLogs(userId: String): Flow<List<WeatherErrorLogDoc>> =
        db.collection("weather_error_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(WeatherErrorLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    .take(80)
            }
            .catch { emit(emptyList()) }

    fun observeWeatherSecretMeta(userId: String): Flow<WeatherAdminSecretMetaDoc?> =
        db.collection("weather_admin_secrets").document("default")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(WeatherAdminSecretMetaDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { emit(null) }

    suspend fun saveWeatherConfigAdmin(
        enabled: Boolean,
        provider: String,
        refreshMinutes: Int,
        proxyUrl: String,
        serverKeyConfigured: Boolean
    ): Result<Unit> {
        val path = "app_config/global"
        return try {
            requireUserId()
            val cleanProvider = if (provider in setOf("open_meteo", "server_proxy")) provider else "open_meteo"
            val cleanRefresh = refreshMinutes.coerceIn(15, 360).toLong()
            val rawProxy = proxyUrl.trim().take(500)
            require(rawProxy.isBlank() || rawProxy.startsWith("https://", ignoreCase = true)) {
                "يجب أن يبدأ رابط الخادم الوسيط بـ https://"
            }
            val cleanProxy = rawProxy
            val ref = db.collection("app_config").document("global")
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "weatherEnabled" to enabled,
                        "weatherProvider" to cleanProvider,
                        "weatherRefreshMinutes" to cleanRefresh,
                        "weatherProxyUrl" to cleanProxy,
                        "weatherServerKeyConfigured" to serverKeyConfigured,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "defaultReciterId" to "ar.alafasy",
                        "defaultTafsirId" to "ar.muyassar",
                        "announcementAr" to "",
                        "announcementEn" to "",
                        "maintenanceMode" to false,
                        "enabledLanguages" to listOf("ar", "en"),
                        "seasonMode" to "auto",
                        "manualSeasonKey" to "",
                        "weatherEnabled" to enabled,
                        "weatherProvider" to cleanProvider,
                        "weatherRefreshMinutes" to cleanRefresh,
                        "weatherProxyUrl" to cleanProxy,
                        "weatherServerKeyConfigured" to serverKeyConfigured,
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

    suspend fun saveWeatherSecretMetaAdmin(
        providerName: String,
        serverProxyUrl: String,
        keyConfiguredOnServer: Boolean,
        keyHintLabel: String
    ): Result<Unit> {
        val path = "weather_admin_secrets/default"
        return try {
            requireUserId()
            val cleanProvider = providerName.trim().ifBlank { "server_proxy" }.take(80)
            val rawUrl = serverProxyUrl.trim().take(500)
            require(rawUrl.isBlank() || rawUrl.startsWith("https://", ignoreCase = true)) {
                "يجب أن يبدأ رابط الخادم الوسيط بـ https://"
            }
            val cleanUrl = rawUrl
            val ref = db.collection("weather_admin_secrets").document("default")
            val snap = ref.get().await()
            val payload = linkedMapOf<String, Any>(
                "providerName" to cleanProvider,
                "serverProxyUrl" to cleanUrl,
                "keyConfiguredOnServer" to keyConfiguredOnServer,
                "keyHintLabel" to keyHintLabel.trim().take(80),
                "updatedByEmail" to actorEmail(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWeatherAlertAdmin(
        alertId: String?,
        titleAr: String,
        titleEn: String,
        messageAr: String,
        messageEn: String,
        alertType: WeatherAlertType,
        severity: WeatherAlertSeverity,
        regionCityId: String,
        regionNameAr: String,
        regionNameEn: String,
        durationHours: Int,
        active: Boolean = true
    ): Result<String> {
        val nowMs = System.currentTimeMillis()
        val cleanId = alertId?.takeIf { it.isNotBlank() } ?: "wa_${nowMs}"
        val path = "weather_alerts/$cleanId"
        return try {
            requireUserId()
            val safeHours = durationHours.coerceIn(1, 168)
            val expiresAtMs = nowMs + safeHours * 3_600_000L
            val safeTitleAr = titleAr.trim().take(150)
            val safeTitleEn = titleEn.trim().ifBlank { safeTitleAr }.take(150)
            val safeMsgAr = messageAr.trim().take(1000)
            val safeMsgEn = messageEn.trim().ifBlank { safeMsgAr }.take(1000)
            require(safeTitleAr.isNotEmpty() && safeMsgAr.isNotEmpty()) {
                "Alert title and message are required"
            }

            val ref = db.collection("weather_alerts").document(cleanId)
            val snap = ref.get().await()
            val fields = linkedMapOf<String, Any>(
                "titleAr" to safeTitleAr,
                "titleEn" to safeTitleEn,
                "messageAr" to safeMsgAr,
                "messageEn" to safeMsgEn,
                "alertType" to alertType.id,
                "severity" to severity.id,
                "regionCityId" to regionCityId.trim().ifBlank { "all" }.take(128),
                "regionNameAr" to regionNameAr.trim().ifBlank { "كل المناطق" }.take(120),
                "regionNameEn" to regionNameEn.trim().ifBlank { "All Regions" }.take(120),
                "active" to active,
                "isOfficial" to false, // Admin alerts are ALWAYS non-official app advisories
                "sourceNoteAr" to "تنبيه من إدارة التطبيق — وليس تحذيراً رسمياً",
                "sourceNoteEn" to "App Admin Advisory — Not an official meteorological warning",
                "issuedAtMs" to nowMs,
                "expiresAtMs" to expiresAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(fields).await()
            } else {
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            }
            Result.success(cleanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWeatherAlertAdmin(alertId: String): Result<Unit> {
        val path = "weather_alerts/$alertId"
        return try {
            requireUserId()
            db.collection("weather_alerts").document(alertId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun logWeatherError(
        cityId: String,
        provider: String,
        httpCode: Int,
        errorCode: String,
        errorMessage: String
    ): Result<Unit> {
        val nowMs = System.currentTimeMillis()
        val id = "werr_$nowMs"
        val path = "weather_error_logs/$id"
        return try {
            val uid = auth.currentUser?.uid ?: return Result.success(Unit)
            val payload = mapOf(
                "userId" to uid,
                "cityId" to cityId.trim().take(128),
                "provider" to provider.trim().ifBlank { "open_meteo" }.take(60),
                "httpCode" to httpCode.coerceIn(0, 999),
                "errorCode" to errorCode.trim().ifBlank { "network_error" }.take(80),
                "errorMessage" to errorMessage.trim().ifBlank { "Weather fetch failed" }.take(600),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("weather_error_logs").document(id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Unable to submit weather error log"))
        }
    }

    suspend fun deleteWeatherErrorLogAdmin(logId: String): Result<Unit> {
        val path = "weather_error_logs/$logId"
        return try {
            requireUserId()
            db.collection("weather_error_logs").document(logId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
