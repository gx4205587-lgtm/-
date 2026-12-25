package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class GroupKhatmahDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val inviteCode: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val targetDays: Long = 30L,
    val memberUids: List<String> = emptyList(),
    val completedJuzCount: Long = 0L,
    val status: String = "active", // "active" | "completed" | "archived"
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KhatmahJuzClaimDoc(
    @DocumentId val id: String = "",
    val juzNumber: Long = 1L,
    val claimedByUid: String = "",
    val claimedByName: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class UserReportType(val key: String, val labelAr: String, val labelEn: String) {
    CONTENT_ERROR("content_error", "خطأ نصي أو تخريج", "Text / Citation Error"),
    BUG("bug", "مشكلة تقنية", "Technical Bug"),
    AUDIO_ISSUE("audio_issue", "مشكلة صوت أو تحميل", "Audio / Download Issue"),
    SUGGESTION("suggestion", "اقتراح تطوير", "Feature Suggestion");

    companion object {
        fun fromKey(key: String): UserReportType = entries.firstOrNull { it.key == key } ?: SUGGESTION
    }
}

enum class UserReportStatus(val key: String, val labelAr: String, val labelEn: String) {
    PENDING("pending", "قيد الانتظار", "Pending"),
    IN_REVIEW("in_review", "جاري المراجعة", "In Review"),
    RESOLVED("resolved", "تم الحل", "Resolved"),
    DISMISSED("dismissed", "مغلق", "Dismissed");

    companion object {
        fun fromKey(key: String): UserReportStatus = entries.firstOrNull { it.key == key } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserReportDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reporterName: String = "",
    val type: String = UserReportType.SUGGESTION.key,
    val targetRef: String = "",
    val title: String = "",
    val description: String = "",
    val status: String = UserReportStatus.PENDING.key,
    val adminNote: String = "",
    val resolvedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBackupDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val appVersion: String = "2.0",
    val summary: String = "",
    val itemsCount: Long = 0L,
    val payloadJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EncyclopediaBookDoc(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val authorAr: String = "",
    val authorEn: String = "",
    val categoryAr: String = "",
    val descriptionAr: String = "",
    val licenseInfo: String = "",
    val licenseVerified: Boolean = true,
    val published: Boolean = true,
    val sourceUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
