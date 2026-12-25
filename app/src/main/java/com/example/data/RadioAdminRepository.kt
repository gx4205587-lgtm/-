package com.example.data

import com.example.model.AdminSection
import com.example.model.OfflineRadioPresets
import com.example.model.RadioCatalogValidator
import com.example.model.RadioEpisodeDoc
import com.example.model.RadioStationDoc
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

/**
 * Cloud Firestore repository for Admin Panel management of Offline Islamic Radio stations & episodes.
 * Strictly gated behind `radio` section permission in `firestore.rules`.
 */
class RadioAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val adminSuite: AdminSuiteRepository
) {
    private fun requireSignedIn(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Admin must be signed in.")

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, op, path)
        }
        throw error
    }

    fun observeStations(userId: String): Flow<List<RadioStationDoc>> =
        db.collection("radio_stations")
            .snapshots()
            .map { snap ->
                snap.toObjects(RadioStationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<RadioStationDoc> { it.sortOrder }.thenBy { it.nameAr })
            }
            .catch { handleStreamError(it, OperationType.LIST, "radio_stations", userId) }

    fun observeEpisodes(userId: String): Flow<List<RadioEpisodeDoc>> =
        db.collection("radio_episodes")
            .snapshots()
            .map { snap ->
                snap.toObjects(RadioEpisodeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<RadioEpisodeDoc> { it.stationId }.thenBy { it.sortOrder }.thenBy { it.titleAr })
            }
            .catch { handleStreamError(it, OperationType.LIST, "radio_episodes", userId) }

    suspend fun saveStation(station: RadioStationDoc): Result<String> {
        if (!RadioCatalogValidator.isValidStation(station)) {
            return Result.failure(IllegalArgumentException("تحقق من اسم المحطة والتصنيف وروابط HTTPS"))
        }
        val docId = RadioCatalogValidator.sanitizeId(station.id.ifBlank { station.nameEn }, "station")
        val ref = db.collection("radio_stations").document(docId)
        return try {
            requireSignedIn()
            val existing = ref.get().await()
            val payload = linkedMapOf<String, Any>(
                "nameAr" to station.nameAr.trim().take(120),
                "nameEn" to station.nameEn.trim().take(120),
                "descriptionAr" to station.descriptionAr.trim().take(500),
                "descriptionEn" to station.descriptionEn.trim().take(500),
                "category" to station.category,
                "liveStreamUrl" to station.liveStreamUrl.trim().take(500),
                "imageUrl" to station.imageUrl.trim().take(500),
                "logoUrl" to station.logoUrl.trim().take(500),
                "countryCode" to station.countryCode.trim().uppercase().take(8),
                "countryAr" to station.countryAr.trim().take(80),
                "countryEn" to station.countryEn.trim().take(80),
                "streamFormat" to station.streamFormat.trim().lowercase().take(10),
                "featured" to station.featured,
                "healthStatus" to station.healthStatus.trim().lowercase().take(20),
                "lastCheckedAtMs" to station.lastCheckedAtMs.coerceAtLeast(0L),
                "reciterHintAr" to station.reciterHintAr.trim().take(120),
                "reciterHintEn" to station.reciterHintEn.trim().take(120),
                "sortOrder" to station.sortOrder.coerceIn(0L, 10000L),
                "enabled" to station.enabled,
                "allowOfflinePlaylist" to station.allowOfflinePlaylist,
                "licenseInfo" to station.licenseInfo.trim().take(300),
                "licenseVerified" to station.licenseVerified,
                "isBuiltIn" to station.isBuiltIn,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            adminSuite.logActionWithUndo(
                action = if (existing.exists()) "update_radio_station" else "create_radio_station",
                target = "$docId (${station.nameAr.take(30)})",
                section = AdminSection.RADIO.key
            )
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteStation(stationId: String, label: String): Result<Unit> {
        val ref = db.collection("radio_stations").document(stationId)
        return try {
            requireSignedIn()
            ref.delete().await()
            adminSuite.logActionWithUndo(
                action = "delete_radio_station",
                target = "$stationId ($label)",
                section = AdminSection.RADIO.key
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun saveEpisode(episode: RadioEpisodeDoc): Result<String> {
        if (!RadioCatalogValidator.isValidEpisode(episode)) {
            return Result.failure(IllegalArgumentException("تحقق من عنوان الحلقة والمحطة ورابط الصوت HTTPS"))
        }
        val docId = RadioCatalogValidator.sanitizeId(
            episode.id.ifBlank { "${episode.stationId}_${episode.titleEn}" },
            "ep"
        )
        val ref = db.collection("radio_episodes").document(docId)
        return try {
            requireSignedIn()
            val existing = ref.get().await()
            val payload = linkedMapOf<String, Any>(
                "stationId" to RadioCatalogValidator.sanitizeId(episode.stationId, "station"),
                "titleAr" to episode.titleAr.trim().take(160),
                "titleEn" to episode.titleEn.trim().take(160),
                "reciterNameAr" to episode.reciterNameAr.trim().take(120),
                "reciterNameEn" to episode.reciterNameEn.trim().take(120),
                "reciterEdition" to episode.reciterEdition.trim().take(80),
                "surahNumber" to episode.surahNumber.coerceIn(0L, 114L),
                "ayahInfo" to episode.ayahInfo.trim().take(60),
                "category" to episode.category,
                "audioUrl" to episode.audioUrl.trim().take(600),
                "durationSec" to episode.durationSec.coerceIn(0L, 86400L),
                "estimatedSizeBytes" to episode.estimatedSizeBytes.coerceIn(0L, 2_000_000_000L),
                "sortOrder" to episode.sortOrder.coerceIn(0L, 10000L),
                "downloadAllowed" to episode.downloadAllowed,
                "licenseInfo" to episode.licenseInfo.trim().take(300),
                "licenseVerified" to episode.licenseVerified,
                "published" to episode.published,
                "lowQualityUrl" to episode.lowQualityUrl.trim().take(600),
                "mediumQualityUrl" to episode.mediumQualityUrl.trim().take(600),
                "highQualityUrl" to episode.highQualityUrl.trim().take(600),
                "lowBitrate" to episode.lowBitrate.coerceIn(0L, 320L),
                "mediumBitrate" to episode.mediumBitrate.coerceIn(0L, 320L),
                "highBitrate" to episode.highBitrate.coerceIn(0L, 320L),
                "lowSizeBytes" to episode.lowSizeBytes.coerceIn(0L, 2_000_000_000L),
                "mediumSizeBytes" to episode.mediumSizeBytes.coerceIn(0L, 2_000_000_000L),
                "highSizeBytes" to episode.highSizeBytes.coerceIn(0L, 2_000_000_000L),
                "audioFormat" to (episode.audioFormat.trim().lowercase().takeIf { it in setOf("mp3", "m4a", "aac", "opus") } ?: "mp3"),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            adminSuite.logActionWithUndo(
                action = if (existing.exists()) "update_radio_episode" else "create_radio_episode",
                target = "$docId (${episode.titleAr.take(30)})",
                section = AdminSection.RADIO.key
            )
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteEpisode(episodeId: String, label: String): Result<Unit> {
        val ref = db.collection("radio_episodes").document(episodeId)
        return try {
            requireSignedIn()
            ref.delete().await()
            adminSuite.logActionWithUndo(
                action = "delete_radio_episode",
                target = "$episodeId ($label)",
                section = AdminSection.RADIO.key
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun reorderEpisodes(stationId: String, ordered: List<RadioEpisodeDoc>): Result<Unit> {
        return try {
            requireSignedIn()
            ordered.forEachIndexed { idx, ep ->
                val ref = db.collection("radio_episodes").document(ep.id)
                val snap = ref.get().await()
                if (snap.exists()) {
                    ref.update(
                        mapOf(
                            "sortOrder" to (idx + 1).toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    saveEpisode(ep.copy(sortOrder = (idx + 1).toLong())).getOrThrow()
                }
            }
            adminSuite.logActionWithUndo(
                action = "reorder_radio_playlist",
                target = "$stationId (${ordered.size} episodes)",
                section = AdminSection.RADIO.key
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun seedBuiltInStations(): Result<Int> {
        return try {
            requireSignedIn()
            var count = 0
            for (st in OfflineRadioPresets.builtInStations) {
                saveStation(st).getOrThrow()
                count++
            }
            for (ep in OfflineRadioPresets.builtInEpisodes) {
                saveEpisode(ep).getOrThrow()
                count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
