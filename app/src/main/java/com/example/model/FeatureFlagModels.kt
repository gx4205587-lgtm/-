package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Visibility scopes controlled dynamically from the Admin Panel (`feature_flags/{key}`).
 */
enum class FeatureVisibility(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    ALL("all", "إظهار للجميع", "All"),
    USERS_AND_GUESTS("users_and_guests", "الزوار والمستخدمون", "Guests & Users"),
    REGISTERED_ONLY("registered_only", "المستخدمون المسجلون فقط", "Registered Only"),
    ADMIN_ONLY("admin_only", "المدير فقط", "Admin Only"),
    HIDDEN("hidden", "مخفي بالكامل", "Hidden");

    companion object {
        val VALID_KEYS: Set<String> = entries.map { it.key }.toSet()
        fun fromKey(key: String?): FeatureVisibility =
            entries.firstOrNull { it.key == key } ?: ALL
    }
}

/**
 * All 19 remotely configurable features in Noor Al-Hijrain.
 */
enum class AppFeatureKey(
    val key: String,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val defaultVisibility: FeatureVisibility,
    val defaultLockedMsgAr: String = "هذه الميزة غير متاحة حالياً أو تتطلب تسجيل الدخول.",
    val defaultLockedMsgEn: String = "This feature is currently unavailable or requires signing in."
) {
    MUSHAF(
        key = "mushaf",
        titleAr = "المصحف الشريف",
        titleEn = "Holy Quran",
        descriptionAr = "قراءة المصحف بالصفحات والآيات مع خلفيات القراءة.",
        descriptionEn = "Read the Holy Quran by page or continuous verses.",
        defaultVisibility = FeatureVisibility.ALL
    ),
    TAFSIR(
        key = "tafsir",
        titleAr = "التفسير",
        titleEn = "Tafsir",
        descriptionAr = "مركز التفاسير والترجمات الموثوقة.",
        descriptionEn = "Trusted Tafsir and translations hub.",
        defaultVisibility = FeatureVisibility.ALL
    ),
    RECITERS_AUDIO(
        key = "reciters_audio",
        titleAr = "القراء والتلاوات",
        titleEn = "Reciters & Audio",
        descriptionAr = "الاستماع لتلاوات كبار القراء والتحكم بالصوت.",
        descriptionEn = "Stream recitations from verified reciters.",
        defaultVisibility = FeatureVisibility.ALL
    ),
    RADIO(
        key = "radio",
        titleAr = "الإذاعات",
        titleEn = "Radio",
        descriptionAr = "الإذاعات القرآنية والمكتبة الصوتية.",
        descriptionEn = "Live Quran radio and audio library.",
        defaultVisibility = FeatureVisibility.ALL
    ),
    DOWNLOADS(
        key = "downloads",
        titleAr = "التنزيلات",
        titleEn = "Downloads",
        descriptionAr = "مدير التنزيلات للاستماع بدون إنترنت.",
        descriptionEn = "Offline download manager for audio files.",
        defaultVisibility = FeatureVisibility.USERS_AND_GUESTS
    ),
    FAVORITES(
        key = "favorites",
        titleAr = "المفضلة",
        titleEn = "Favorites",
        descriptionAr = "حفظ الآيات والأذكار والمدن المفضلة.",
        descriptionEn = "Save favorite verses, azkar, and cities.",
        defaultVisibility = FeatureVisibility.USERS_AND_GUESTS
    ),
    BOOKMARKS(
        key = "bookmarks",
        titleAr = "العلامات المرجعية",
        titleEn = "Bookmarks",
        descriptionAr = "إدارة الفواصل والعلامات المرجعية ومزامنتها.",
        descriptionEn = "Manage and sync reading bookmarks.",
        defaultVisibility = FeatureVisibility.USERS_AND_GUESTS
    ),
    HIFZ_TASMEE(
        key = "hifz_tasmee",
        titleAr = "الحفظ والتسميع",
        titleEn = "Hifz & Tasmee",
        descriptionAr = "مساعد الحفظ والتسميع والاختبارات.",
        descriptionEn = "Memorization, review, and quiz tools.",
        defaultVisibility = FeatureVisibility.USERS_AND_GUESTS
    ),
    KHATMAH(
        key = "khatmah",
        titleAr = "خطط الختمة",
        titleEn = "Khatmah Plans",
        descriptionAr = "الختمة الفردية والجماعية ومتابعة الأجزاء.",
        descriptionEn = "Individual and group Khatmah tracking.",
        defaultVisibility = FeatureVisibility.USERS_AND_GUESTS
    ),
    PERSONAL_STATS(
        key = "personal_stats",
        titleAr = "الإحصائيات الشخصية",
        titleEn = "Personal Stats",
        descriptionAr = "سلسلة القراءة وإجمالي الصفحات والأعمال.",
        descriptionEn = "Reading streak, total pages, and deeds.",
        defaultVisibility = FeatureVisibility.USERS_AND_GUESTS
    ),
    AZKAR(
        key = "azkar",
        titleAr = "الأذكار",
        titleEn = "Azkar",
        descriptionAr = "أذكار الصباح والمساء وحصن المسلم.",
        descriptionEn = "Morning, evening, and daily remembrance.",
        defaultVisibility = FeatureVisibility.ALL
    ),
    QIBLA(
        key = "qibla",
        titleAr = "القبلة",
        titleEn = "Qibla",
        descriptionAr = "بوصلة تحديد اتجاه القبلة بدقة.",
        descriptionEn = "Accurate Qibla direction compass.",
        defaultVisibility = FeatureVisibility.ALL
    ),
    PRAYER_TIMES(
        key = "prayer_times",
        titleAr = "مواقيت الصلاة",
        titleEn = "Prayer Times",
        descriptionAr = "مواقيت الصلاة والأذان والإمساكية.",
        descriptionEn = "Prayer times, adhan, and imsakiyah.",
        defaultVisibility = FeatureVisibility.ALL
    ),
    WEATHER(
        key = "weather",
        titleAr = "الطقس",
        titleEn = "Weather",
        descriptionAr = "حالة الطقس والتوقعات والتنبيهات الجوية.",
        descriptionEn = "Weather forecasts and alerts.",
        defaultVisibility = FeatureVisibility.ALL
    ),
    ISLAMIC_LIBRARY(
        key = "islamic_library",
        titleAr = "مكتبة الكتب الإسلامية",
        titleEn = "Islamic Library",
        descriptionAr = "الحديث والسيرة وقصص الأنبياء وأسماء الله.",
        descriptionEn = "Hadith, Seerah, Prophets, and Asma Allah.",
        defaultVisibility = FeatureVisibility.ALL
    ),
    QURAN_ASSISTANT(
        key = "quran_assistant",
        titleAr = "المساعد القرآني",
        titleEn = "Quran Assistant",
        descriptionAr = "المساعد القرآني بالمراجع الموثقة.",
        descriptionEn = "Source-grounded Quranic assistant.",
        defaultVisibility = FeatureVisibility.USERS_AND_GUESTS
    ),
    SHARE_CONTENT(
        key = "share_content",
        titleAr = "مشاركة المحتوى",
        titleEn = "Share Content",
        descriptionAr = "مشاركة الآيات والأحاديث كصور بهوية التطبيق.",
        descriptionEn = "Share verses and hadith as branded cards.",
        defaultVisibility = FeatureVisibility.ALL
    ),
    ACCOUNT_SETTINGS(
        key = "account_settings",
        titleAr = "إعدادات الحساب",
        titleEn = "Account Settings",
        descriptionAr = "إدارة الحساب السحابي والأجهزة المرتبطة والنسخ الاحتياطي.",
        descriptionEn = "Manage cloud account, linked devices, and backups.",
        defaultVisibility = FeatureVisibility.REGISTERED_ONLY,
        defaultLockedMsgAr = "يرجى تسجيل الدخول للوصول إلى إعدادات الحساب والمزامنة السحابية.",
        defaultLockedMsgEn = "Please sign in to access account settings and cloud sync."
    ),
    FUTURE_FEATURES(
        key = "future_features",
        titleAr = "المميزات المستقبلية",
        titleEn = "Future Features",
        descriptionAr = "مميزات قيد التطوير والإطلاق التدريجي.",
        descriptionEn = "Upcoming features under staged rollout.",
        defaultVisibility = FeatureVisibility.ADMIN_ONLY,
        defaultLockedMsgAr = "هذه الميزة قيد التطوير وستتوفر قريباً بإذن الله.",
        defaultLockedMsgEn = "This feature is under development and coming soon."
    );

    companion object {
        val ALL_KEYS: Set<String> = entries.map { it.key }.toSet()
        fun fromKey(key: String): AppFeatureKey? = entries.firstOrNull { it.key == key }
    }
}

@Keep
@IgnoreExtraProperties
data class FeatureFlagDoc(
    @DocumentId val id: String = "",
    val featureKey: String = "",
    val enabled: Boolean = true,
    val visibility: String = FeatureVisibility.ALL.key,
    val lockedMessageAr: String = "",
    val lockedMessageEn: String = "",
    val updatedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val visibilityEnum: FeatureVisibility
        get() = FeatureVisibility.fromKey(visibility)

    companion object {
        fun defaultFor(feature: AppFeatureKey): FeatureFlagDoc = FeatureFlagDoc(
            id = feature.key,
            featureKey = feature.key,
            enabled = true,
            visibility = feature.defaultVisibility.key,
            lockedMessageAr = feature.defaultLockedMsgAr,
            lockedMessageEn = feature.defaultLockedMsgEn
        )
    }
}

@Keep
@IgnoreExtraProperties
data class LinkedDeviceDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceId: String = "",
    val deviceName: String = "",
    val platform: String = "android",
    val appVersion: String = "1.0",
    val lastActiveAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class FeatureAccessState {
    ALLOWED,
    LOCKED_AUTH_REQUIRED,
    LOCKED_ADMIN_ONLY,
    LOCKED_DISABLED,
    HIDDEN
}

data class FeatureEvaluationResult(
    val feature: AppFeatureKey,
    val access: FeatureAccessState,
    val messageAr: String,
    val messageEn: String
) {
    val isVisibleInUi: Boolean get() = access != FeatureAccessState.HIDDEN
    val isAllowed: Boolean get() = access == FeatureAccessState.ALLOWED
    val isLocked: Boolean
        get() = access == FeatureAccessState.LOCKED_AUTH_REQUIRED ||
            access == FeatureAccessState.LOCKED_ADMIN_ONLY ||
            access == FeatureAccessState.LOCKED_DISABLED
}

object FeatureFlagEvaluator {
    fun evaluate(
        feature: AppFeatureKey,
        flags: Map<String, FeatureFlagDoc>,
        isGuest: Boolean,
        isAdmin: Boolean
    ): FeatureEvaluationResult {
        val doc = flags[feature.key] ?: FeatureFlagDoc.defaultFor(feature)
        val visibility = doc.visibilityEnum
        val msgAr = doc.lockedMessageAr.ifBlank { feature.defaultLockedMsgAr }
        val msgEn = doc.lockedMessageEn.ifBlank { feature.defaultLockedMsgEn }

        if (visibility == FeatureVisibility.HIDDEN) {
            return FeatureEvaluationResult(
                feature = feature,
                access = if (isAdmin) FeatureAccessState.ALLOWED else FeatureAccessState.HIDDEN,
                messageAr = msgAr,
                messageEn = msgEn
            )
        }
        if (visibility == FeatureVisibility.ADMIN_ONLY && !isAdmin) {
            return FeatureEvaluationResult(
                feature = feature,
                access = FeatureAccessState.HIDDEN,
                messageAr = msgAr,
                messageEn = msgEn
            )
        }
        if (!doc.enabled) {
            return FeatureEvaluationResult(
                feature = feature,
                access = FeatureAccessState.LOCKED_DISABLED,
                messageAr = msgAr,
                messageEn = msgEn
            )
        }
        if (visibility == FeatureVisibility.REGISTERED_ONLY && isGuest) {
            return FeatureEvaluationResult(
                feature = feature,
                access = FeatureAccessState.LOCKED_AUTH_REQUIRED,
                messageAr = msgAr.ifBlank { "هذه الميزة مخصصة للمستخدمين المسجلين. سجّل دخولك للمتابعة." },
                messageEn = msgEn.ifBlank { "This feature is for registered users. Sign in to continue." }
            )
        }
        return FeatureEvaluationResult(
            feature = feature,
            access = FeatureAccessState.ALLOWED,
            messageAr = msgAr,
            messageEn = msgEn
        )
    }

    fun defaultMap(): Map<String, FeatureFlagDoc> =
        AppFeatureKey.entries.associate { it.key to FeatureFlagDoc.defaultFor(it) }
}

/**
 * Pure validation helper for the sign-in, sign-up, and password reset forms.
 */
data class AuthValidationResult(
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null
) {
    val isValid: Boolean get() = emailError == null && passwordError == null && confirmPasswordError == null
}

object AuthFormValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateEmail(email: String, isArabic: Boolean): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> if (isArabic) "يرجى إدخال البريد الإلكتروني" else "Please enter your email address"
            !EMAIL_REGEX.matches(trimmed) -> if (isArabic) "صيغة البريد الإلكتروني غير صحيحة" else "Invalid email address format"
            else -> null
        }
    }

    fun validateSignIn(email: String, password: String, isArabic: Boolean): AuthValidationResult {
        val emailErr = validateEmail(email, isArabic)
        val passErr = when {
            password.isEmpty() -> if (isArabic) "يرجى إدخال كلمة المرور" else "Please enter your password"
            password.length < 6 -> if (isArabic) "كلمة المرور يجب أن تكون 6 أحرف على الأقل" else "Password must be at least 6 characters"
            else -> null
        }
        return AuthValidationResult(emailError = emailErr, passwordError = passErr)
    }

    fun validateSignUp(email: String, password: String, confirmPassword: String, isArabic: Boolean): AuthValidationResult {
        val base = validateSignIn(email, password, isArabic)
        val confirmErr = when {
            confirmPassword.isEmpty() -> if (isArabic) "يرجى تأكيد كلمة المرور" else "Please confirm your password"
            confirmPassword != password -> if (isArabic) "كلمتا المرور غير متطابقتين" else "Passwords do not match"
            else -> null
        }
        return base.copy(confirmPasswordError = confirmErr)
    }

    fun validateReset(email: String, isArabic: Boolean): AuthValidationResult =
        AuthValidationResult(emailError = validateEmail(email, isArabic))
}
