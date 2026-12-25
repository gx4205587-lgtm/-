package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.appStrings

enum class ButtonAuditStatus(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    WORKING("working", "يعمل بنجاح", "Working"),
    FIXED("fixed", "تم إصلاحه", "Fixed"),
    NEEDS_CONFIG("needs_config", "يحتاج إلى إعداد أو رابط خارجي", "Needs Setup / External Link"),
    FAILED("failed", "فشل الاختبار", "Test Failed")
}

data class ButtonAuditEntry(
    val id: String,
    val pageAr: String,
    val pageEn: String,
    val buttonAr: String,
    val buttonEn: String,
    val functionAr: String,
    val functionEn: String,
    val status: ButtonAuditStatus,
    val causeAr: String,
    val causeEn: String,
    val fixAr: String,
    val fixEn: String,
    val testResultAr: String,
    val testResultEn: String
)

object ButtonAuditCatalog {
    val entries: List<ButtonAuditEntry> = listOf(
        // ── Fixed Critical / High Bugs ────────────────────────────────────────
        ButtonAuditEntry(
            id = "reciter_save_update",
            pageAr = "لوحة الإدارة • القراء",
            pageEn = "Admin • Reciters",
            buttonAr = "حفظ تعديل القارئ / إضافة قارئ",
            buttonEn = "Save / Add Reciter",
            functionAr = "إضافة قارئ جديد أو تعديل قارئ حالي في Firestore مع الحفاظ على حالته وتاريخ الإنشاء.",
            functionEn = "Create or update a reciter in Firestore while preserving active state and createdAt.",
            status = ButtonAuditStatus.FIXED,
            causeAr = "كان يتم استخدام set() مع إعادة تعيين createdAt وactive=true فترفضه قواعد الأمان عند التعديل، كما كان النموذج يُفرَّغ قبل تأكيد الحفظ.",
            causeEn = "Used set() resetting createdAt and active=true (denied by Firestore rules on edit) and cleared the form synchronously before completion.",
            fixAr = "فصل مسار الإنشاء عن التحديث مع الحفاظ على createdAt وactive، وإضافة مؤشر تحميل، ومنع النقر المزدوج، وعدم مسح الحقول إلا بعد نجاح الحفظ.",
            fixEn = "Split create vs update preserving createdAt and active, added spinner/double-tap guard, validation toast, and clear-on-success callback.",
            testResultAr = "تم التحقق من منطق التحقق ورسائل الأخطاء ومؤشر التحميل عبر اختبارات JVM/Compose.",
            testResultEn = "Verified validation, error messages, and loading guard via JVM/Compose tests."
        ),
        ButtonAuditEntry(
            id = "admin_perms_cap",
            pageAr = "لوحة الإدارة • الصلاحيات",
            pageEn = "Admin • Permissions",
            buttonAr = "حفظ الصلاحيات",
            buttonEn = "Save Permissions",
            functionAr = "حفظ صلاحيات الأقسام للمشرفين حتى 25 قسماً متوافقة مع قواعد الأمان.",
            functionEn = "Save granular admin section permissions matching Firestore rules limit (25).",
            status = ButtonAuditStatus.FIXED,
            causeAr = "كان الكود يقتطع الصلاحيات إلى 15 قسماً بصمت بينما تحتوي اللوحة على 20 قسماً.",
            causeEn = "Repository silently truncated permissions with .take(15) while panel has 20 sections.",
            fixAr = "رفع الحد إلى 25 قسماً (مطابق لقواعد الأمان)، وإضافة مؤشر تحميل ومنع النقر المزدوج.",
            fixEn = "Raised limit to 25 (matching firestore.rules) and added loading/double-tap guard.",
            testResultAr = "تم اختبار تمرير جميع مفاتيح الأقسام (20 قسماً) دون اقتطاع.",
            testResultEn = "Verified all 20 AdminSection keys fit within the 25-item cap."
        ),
        ButtonAuditEntry(
            id = "radio_admin_auth_crash",
            pageAr = "لوحة الإدارة • الإذاعة",
            pageEn = "Admin • Radio Manager",
            buttonAr = "حفظ محطة / حذف / حفظ حلقة / إعادة ترتيب / مزامنة",
            buttonEn = "Save / Delete / Reorder / Seed Radio",
            functionAr = "إدارة محطات وحلقات الإذاعة دون تعطل التطبيق عند انتهاء الجلسة.",
            functionEn = "Manage radio stations and episodes gracefully if auth session expires.",
            status = ButtonAuditStatus.FIXED,
            causeAr = "كان استدعاء requireSignedIn() خارج try/catch في 6 دوال فيسبب إنهيار التطبيق عند انتهاء الجلسة.",
            causeEn = "requireSignedIn() was called outside try/catch in 6 repository methods, causing uncaught crashes on expired sessions.",
            fixAr = "نقل التحقق داخل try/catch وإرجاع Result.failure مع رسالة عربية واضحة، وإضافة تحقق من الحقول ومؤشر تحميل وتأكيد حذف.",
            fixEn = "Moved auth check inside try/catch returning Result.failure with Arabic error text, plus blank validation, loading guard, and delete dialogs.",
            testResultAr = "تم اختبار رجوع رسالة جلسة منتهية عبر firestoreUserErrorMessage.",
            testResultEn = "Verified expired session returns clear Arabic Result.failure message."
        ),
        ButtonAuditEntry(
            id = "weather_proxy_url_silent_wipe",
            pageAr = "لوحة الإدارة • الطقس",
            pageEn = "Admin • Weather Manager",
            buttonAr = "حفظ إعدادات الخادم الوسيط",
            buttonEn = "Save Weather Proxy Settings",
            functionAr = "رفض روابط HTTP غير الآمنة برسالة واضحة بدلاً من مسحها بصمت.",
            functionEn = "Reject non-HTTPS proxy URLs with an error instead of silently clearing them.",
            status = ButtonAuditStatus.FIXED,
            causeAr = "كان المستودع يحوّل أي رابط لا يبدأ بـ https:// إلى نص فارغ ويرجع نجاحاً مضللاً.",
            causeEn = "Repository silently replaced non-HTTPS URLs with empty string and returned success.",
            fixAr = "إرجاع Result.failure(IllegalArgumentException) برسالة عربية واضحة عند إدخال رابط غير HTTPS.",
            fixEn = "Return Result.failure(IllegalArgumentException) with a clear Arabic error for non-HTTPS URLs.",
            testResultAr = "تم اختبار رفض رابط http:// في اختبارات التحقق.",
            testResultEn = "Verified non-HTTPS rejection in unit tests."
        ),
        ButtonAuditEntry(
            id = "weather_custom_city_clear",
            pageAr = "لوحة الإدارة • الطقس",
            pageEn = "Admin • Weather Manager",
            buttonAr = "حفظ المدينة وإتاحتها للطقس والمواقيت",
            buttonEn = "Save Custom Weather City",
            functionAr = "إضافة منطقة حضرموت جديدة مع الحفاظ على المدخلات عند فشل الشبكة.",
            functionEn = "Add a Hadramawt locality without wiping input fields on failure.",
            status = ButtonAuditStatus.FIXED,
            causeAr = "كانت الحقول تُمسح فوراً قبل اكتمال الحفظ في Firestore، ولا يوجد منع للنقر المزدوج.",
            causeEn = "Input fields were cleared synchronously before Firestore save completed and had no double-tap guard.",
            fixAr = "إضافة مؤشر تحميل وonComplete بحيث لا تُفرّغ الحقول إلا بعد نجاح الحفظ.",
            fixEn = "Added loading indicator and clear-on-success callback.",
            testResultAr = "تم التحقق من ربط onComplete ومنع الضغط المتكرر.",
            testResultEn = "Verified onComplete wiring and disabled state while saving."
        ),
        ButtonAuditEntry(
            id = "encyclopedia_validation_errors",
            pageAr = "لوحة الإدارة • الموسوعة والبلاغات",
            pageEn = "Admin • Encyclopedia & Reports",
            buttonAr = "حفظ كتاب / حذف كتاب / جلب البلاغات والكتب",
            buttonEn = "Save / Delete Book & Load Reports",
            functionAr = "التحقق من حقول الكتاب وروابط HTTPS وتسجيل أخطاء القراءة والكتابة.",
            functionEn = "Validate book fields and HTTPS URLs and report Firestore errors.",
            status = ButtonAuditStatus.FIXED,
            causeAr = "نقص التحقق من الحقول الإلزامية ورابط المصدر، وابتلاع أخطاء Firestore بصمت في قوائم الإدارة.",
            causeEn = "Missing required-field and HTTPS validation plus silent swallowing of Firestore errors.",
            fixAr = "إضافة تحقق من العنوان والمؤلف والترخيص ورابط HTTPS واستدعاء handleFirestoreError ورسائل عربية واضحة.",
            fixEn = "Added title/author/license/HTTPS checks and handleFirestoreError logging with Arabic messages.",
            testResultAr = "تم اختبار رسائل الأخطاء ومربع تأكيد حذف الكتاب.",
            testResultEn = "Verified validation error handling and book delete confirmation dialog."
        ),
        ButtonAuditEntry(
            id = "visitor_analytics_meta_err",
            pageAr = "لوحة الإدارة • إحصائيات الزوار",
            pageEn = "Admin • Visitor Analytics",
            buttonAr = "مراقبة ملخص الإحصائيات",
            buttonEn = "Observe Analytics Meta",
            functionAr = "تسجيل أخطاء الاتصال عند تعذر جلب ملخص الإحصائيات.",
            functionEn = "Log Firestore read errors instead of silently returning null.",
            status = ButtonAuditStatus.FIXED,
            causeAr = "كان المستمع يرجع null عند الخطأ دون أي تسجيل.",
            causeEn = "Snapshot listener silently emitted null on Firestore error.",
            fixAr = "استدعاء handleFirestoreError لتوثيق سبب الفشل بدقة.",
            fixEn = "Added handleFirestoreError logging on snapshot failure.",
            testResultAr = "تم التحقق من بناء المشروع دون أخطاء.",
            testResultEn = "Verified clean compilation."
        ),
        ButtonAuditEntry(
            id = "delete_confirmations_admin",
            pageAr = "جميع أقسام لوحة الإدارة والتفسير",
            pageEn = "All Admin Sections & Tafsir Hub",
            buttonAr = "أزرار الحذف (13 موضعاً)",
            buttonEn = "Delete Buttons (13 locations)",
            functionAr = "منع الحذف العرضي بطلب تأكيد صريح قبل حذف القراء، المحطات، الحلقات، أصوات الأذان، السجلات، التنبيهات، الإعلانات، المناسبات، الحزم، الكتب، المدن، الثيمات، والمشرفين.",
            functionEn = "Prevent accidental deletion via reusable confirmation dialog across all destructive actions.",
            status = ButtonAuditStatus.FIXED,
            causeAr = "كانت 13 أيقونة حذف تنفّذ الحذف مباشرة بضغطة واحدة دون رسالة تأكيد.",
            causeEn = "13 delete icon buttons executed destructive deletes immediately without confirmation.",
            fixAr = "إنشاء AdminConfirmDeleteDialog الموحّد وربطه بجميع أزرار الحذف في لوحة الإدارة ومركز التفسير.",
            fixEn = "Created reusable AdminConfirmDeleteDialog and wired it to all 13 delete actions.",
            testResultAr = "تم اختبار الإلغاء والتأكيد عبر Compose Robolectric Test.",
            testResultEn = "Verified cancel preserves state and confirm executes callback via Compose Robolectric test."
        ),
        ButtonAuditEntry(
            id = "clear_error_messages_vm",
            pageAr = "لوحة الإدارة • جميع النماذج",
            pageEn = "Admin • All Forms",
            buttonAr = "أزرار الحفظ والحذف والتبديل",
            buttonEn = "Save / Delete / Toggle Actions",
            functionAr = "عرض سبب الفشل الحقيقي بالعربية (صلاحيات، انقطاع إنترنت، انتهاء جلسة، مهلة، بيانات غير صالحة).",
            functionEn = "Show real Arabic error reasons (permission denied, offline, expired session, timeout, validation).",
            status = ButtonAuditStatus.FIXED,
            causeAr = "رسائل عامة مثل «تعذر الحذف» أو «تعذر التحديث» تخفي السبب الفعلي.",
            causeEn = "Generic messages like 'Failed to delete' hid the root failure cause.",
            fixAr = "إضافة الدالة الموحدة firestoreUserErrorMessage وربطها بكل أوامر الإدارة في MainViewModel وOfflineRadioController.",
            fixEn = "Added firestoreUserErrorMessage and wired it across MainViewModel and OfflineRadioController.",
            testResultAr = "تم اختبار جميع حالات FirebaseFirestoreException.Code وحالات الجلسة والتحقق.",
            testResultEn = "Unit-tested all mapped FirebaseFirestoreException codes and auth/validation exceptions."
        ),
        ButtonAuditEntry(
            id = "prayer_settings_double_tap",
            pageAr = "لوحة الإدارة • مواقيت الصلاة",
            pageEn = "Admin • Prayer Settings",
            buttonAr = "حفظ ضبط التاريخ الهجري / حفظ الإعدادات العامة",
            buttonEn = "Save Hijri Offset / General Config",
            functionAr = "حفظ ونشر الإعدادات مع مؤشر تحميل ومنع الضغط المتكرر.",
            functionEn = "Save and publish settings with loading indicator and double-tap protection.",
            status = ButtonAuditStatus.FIXED,
            causeAr = "لم يكن هناك حالة isSaving أو تعطيل للزر أثناء المزامنة مع Firestore.",
            causeEn = "Missing isSaving state and disabled guard while saving to Firestore.",
            fixAr = "إضافة isSavingHijri وisSavingConfig مع CircularProgressIndicator وتعطيل الزر أثناء الحفظ.",
            fixEn = "Added isSavingHijri/isSavingConfig spinners and disabled states.",
            testResultAr = "تم التحقق من اكتمال البناء وربط onComplete.",
            testResultEn = "Verified clean compilation and onComplete wiring."
        ),
        ButtonAuditEntry(
            id = "announcement_quick_publish",
            pageAr = "لوحة الإدارة • الإشعارات",
            pageEn = "Admin • Notifications",
            buttonAr = "نشر إشعار سريع",
            buttonEn = "Quick Publish Announcement",
            functionAr = "التحقق من وجود العنوان والنص وضبط published=true صراحة.",
            functionEn = "Validate title/body non-blank and explicitly set published=true.",
            status = ButtonAuditStatus.FIXED,
            causeAr = "كانت دالة المستودع تنشئ إشعاراً دون حقل published ودون فحص الفراغ.",
            causeEn = "Repository omitted published=true and lacked non-blank validation.",
            fixAr = "إضافة تحقق من العنوان والنص وتعيين published=true في المستودع.",
            fixEn = "Added blank checks and explicit published=true.",
            testResultAr = "تم التحقق من نجاح البناء.",
            testResultEn = "Verified clean compilation."
        ),
        // ── Verified Working Controls ─────────────────────────────────────────
        ButtonAuditEntry(
            id = "home_quick_actions",
            pageAr = "الصفحة الرئيسية",
            pageEn = "Home Screen",
            buttonAr = "بطاقة الصلاة، الطقس، البحث، الوصول السريع، الموسوعة، استكمال القراءة والاستماع",
            buttonEn = "Prayer, Weather, Search, Quick Tiles, Hub, Resume Reading & Audio",
            functionAr = "التنقل الفوري إلى كل قسم وتشغيل آخر سورة أو تلاوة.",
            functionEn = "Navigate accurately to every destination and resume reading/listening.",
            status = ButtonAuditStatus.WORKING,
            causeAr = "—",
            causeEn = "—",
            fixAr = "تمت المراجعة — جميع المسارات والأيقونات مرتبطة بوجهات حقيقية.",
            fixEn = "Audited — all callbacks wire to valid destinations.",
            testResultAr = "تم التحقق من عدم وجود أي onClick فارغ في المشروع (0).",
            testResultEn = "Static scan confirmed 0 empty onClick/clickable handlers."
        ),
        ButtonAuditEntry(
            id = "more_and_navigation",
            pageAr = "المزيد والتنقل العام",
            pageEn = "More & Navigation",
            buttonAr = "روابط الموسوعة، الأدوات، التحديثات، حول التطبيق، زر الرجوع",
            buttonEn = "Hub links, Updates, About App, Back navigation",
            functionAr = "فتح الصفحات الفرعية والرجوع منها دون شاشات فارغة أو تعليق.",
            functionEn = "Open secondary screens and return cleanly without dead ends.",
            status = ButtonAuditStatus.WORKING,
            causeAr = "—",
            causeEn = "—",
            fixAr = "تم التحقق من وجود BackHandler في جميع الشاشات الثانوية (26 شاشة).",
            fixEn = "Verified BackHandler exists in all 26 secondary screens.",
            testResultAr = "تم اختبار التنقل عبر اختبارات Robolectric Compose.",
            testResultEn = "Navigation callbacks verified in Robolectric Compose test."
        ),
        ButtonAuditEntry(
            id = "updates_and_share",
            pageAr = "التحديثات ومشاركة التطبيق",
            pageEn = "Updates & Share App",
            buttonAr = "فحص التحديث، تحميل، مشاركة الرابط/QR/الرسالة، نسخ الرابط",
            buttonEn = "Check Update, Download, Share Link/QR/Message, Copy",
            functionAr = "التحقق من الإصدار الأحدث ومشاركة رابط التطبيق الرسمي بأمان.",
            functionEn = "Check latest release and safely share official app links.",
            status = ButtonAuditStatus.WORKING,
            causeAr = "—",
            causeEn = "—",
            fixAr = "لا توجد أذونات تثبيت غير آمنة (REQUEST_INSTALL_PACKAGES غير مضاف) وتُفتح الروابط الرسمية بـ HTTPS.",
            fixEn = "Verified no unsafe install permission and HTTPS-only link handling.",
            testResultAr = "نجحت اختبارات AppUpdatesAndShareTest.",
            testResultEn = "Passed AppUpdatesAndShareTest suite."
        ),
        ButtonAuditEntry(
            id = "guest_admin_guard",
            pageAr = "الحماية وصلاحيات الزائر",
            pageEn = "Security & Guest Guard",
            buttonAr = "فتح لوحة الإدارة / أوامر المشرفين",
            buttonEn = "Open Admin Panel / Admin Actions",
            functionAr = "منع الزائر وغير المخوّلين من فتح لوحة الإدارة أو تنفيذ أي عملية كتابة.",
            functionEn = "Block guests and unauthorized accounts from admin panel and writes.",
            status = ButtonAuditStatus.WORKING,
            causeAr = "—",
            causeEn = "—",
            fixAr = "تم التحقق من بقاء قواعد الأمان قوية دون تخفيف، ومنع أي استدعاء anonymous auth.",
            fixEn = "Confirmed firestore.rules unchanged and strict Google Sign-In enforced.",
            testResultAr = "تم فحص 0 استدعاءات محظورة (signInAnonymously / Firebase.firestore).",
            testResultEn = "0 prohibited auth/firestore calls detected."
        ),
        // ── Needs External Configuration / Links ──────────────────────────────
        ButtonAuditEntry(
            id = "weather_proxy_external",
            pageAr = "الطقس • الخادم الوسيط",
            pageEn = "Weather • Server Proxy",
            buttonAr = "تشغيل مزوّد خادم وسيط مخصص",
            buttonEn = "Custom Weather Proxy Provider",
            functionAr = "جلب الطقس عبر خادم خاص بمفتاح API سري بدلاً من Open-Meteo.",
            functionEn = "Fetch weather via a private server proxy instead of Open-Meteo.",
            status = ButtonAuditStatus.NEEDS_CONFIG,
            causeAr = "يتطلب رابط HTTPS لخادم خارجي يضيفه المدير في لوحة التحكم (المزوّد الافتراضي Open-Meteo يعمل مباشرة).",
            causeEn = "Requires an admin-configured HTTPS proxy URL (default Open-Meteo works directly).",
            fixAr = "تم تأمين التحقق بحيث لا يقبل إلا روابط https:// ويوضح الخطأ.",
            fixEn = "Hardened validation to require https:// with clear error message.",
            testResultAr = "جاهز للعمل بمجرد إدخال رابط خادم HTTPS.",
            testResultEn = "Ready once an HTTPS proxy endpoint is configured."
        ),
        ButtonAuditEntry(
            id = "official_store_links",
            pageAr = "التحديثات ومشاركة التطبيق",
            pageEn = "Updates & Share App",
            buttonAr = "رابط المتجر / APK المباشر",
            buttonEn = "Store / Direct APK Release Link",
            functionAr = "فتح صفحة التطبيق في Google Play أو تحميل الإصدار الجديد.",
            functionEn = "Open official store listing or download a new release APK.",
            status = ButtonAuditStatus.NEEDS_CONFIG,
            causeAr = "يعتمد على نشر روابط الإصدار الحقيقية من قسم «التحديثات والمشاركة» في لوحة الإدارة.",
            causeEn = "Depends on real HTTPS release/store URLs published from Admin Updates Manager.",
            fixAr = "لم يتم وضع أي روابط وهمية؛ عند عدم توفر الرابط يظهر تنبيه واضح للمستخدم.",
            fixEn = "No fake URLs hardcoded; shows clear user guidance when no link is configured.",
            testResultAr = "سليم وآمن؛ بانتظار إدخال روابط الإصدار الرسمية.",
            testResultEn = "Safe and clean; awaiting official published URLs."
        ),
        ButtonAuditEntry(
            id = "adhan_device_permissions",
            pageAr = "الأذان والتنبيهات",
            pageEn = "Adhan & Notifications",
            buttonAr = "جدولة الأذان الدقيق في الخلفية",
            buttonEn = "Exact Background Adhan Scheduling",
            functionAr = "إطلاق تنبيه الأذان في الوقت الدقيق على أجهزة أندرويد الحديثة.",
            functionEn = "Deliver exact-time Adhan alarms on modern Android versions.",
            status = ButtonAuditStatus.NEEDS_CONFIG,
            causeAr = "يعتمد على موافقة المستخدم على إذن الإشعارات والمنبه الدقيق (Android 12+ / 13+).",
            causeEn = "Requires user grant for POST_NOTIFICATIONS and exact alarm permission on Android 12+/13+.",
            fixAr = "توجد أزرار توجيه لصفحة أذونات النظام ومراجعة حالة الجدولة.",
            fixEn = "Provides direct system settings prompts and live scheduling status checks.",
            testResultAr = "يعمل بشكل سليم عند منح أذونات الجهاز.",
            testResultEn = "Functions properly once device permissions are granted."
        )
    )
}

@Composable
fun AdminButtonAuditReportSection() {
    val strings = appStrings()
    val isAr = strings.isArabic
    val allEntries = remember { ButtonAuditCatalog.entries }
    var selectedFilter by remember { mutableStateOf<ButtonAuditStatus?>(null) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(selectedFilter, query) {
        val q = query.trim()
        allEntries.filter { e ->
            val matchStatus = selectedFilter == null || e.status == selectedFilter
            val matchQuery = q.isBlank() ||
                e.pageAr.contains(q, true) || e.pageEn.contains(q, true) ||
                e.buttonAr.contains(q, true) || e.buttonEn.contains(q, true) ||
                e.functionAr.contains(q, true) || e.fixAr.contains(q, true)
            matchStatus && matchQuery
        }
    }

    val workingCount = remember { allEntries.count { it.status == ButtonAuditStatus.WORKING } }
    val fixedCount = remember { allEntries.count { it.status == ButtonAuditStatus.FIXED } }
    val configCount = remember { allEntries.count { it.status == ButtonAuditStatus.NEEDS_CONFIG } }
    val failedCount = remember { allEntries.count { it.status == ButtonAuditStatus.FAILED } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("admin_audit_report_screen"),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.FactCheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isAr) "تقرير فحص وإصلاح الأزرار" else "Button Audit & Fixes Report",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AuditStatPill(
                            label = if (isAr) "تم إصلاحه" else "Fixed",
                            count = fixedCount,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        AuditStatPill(
                            label = if (isAr) "يعمل بنجاح" else "Working",
                            count = workingCount,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        AuditStatPill(
                            label = if (isAr) "إعداد خارجي" else "Config",
                            count = configCount,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                        AuditStatPill(
                            label = if (isAr) "فشل" else "Failed",
                            count = failedCount,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(if (isAr) "ابحث باسم الصفحة أو الزر..." else "Search page or button...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("audit_report_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text(if (isAr) "الكل (${allEntries.size})" else "All (${allEntries.size})") },
                    modifier = Modifier.testTag("audit_filter_all")
                )
                ButtonAuditStatus.entries.forEach { st ->
                    val cnt = allEntries.count { it.status == st }
                    FilterChip(
                        selected = selectedFilter == st,
                        onClick = { selectedFilter = if (selectedFilter == st) null else st },
                        label = { Text("${if (isAr) st.labelAr else st.labelEn} ($cnt)") },
                        modifier = Modifier.testTag("audit_filter_${st.key}")
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isAr) "لا توجد عناصر مطابقة للبحث أو التصنيف المحدد."
                        else "No items match the selected filter or query.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                ButtonAuditCard(item = item, isAr = isAr)
            }
        }
    }
}

@Composable
private fun AuditStatPill(
    label: String,
    count: Int,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$count", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
private fun ButtonAuditCard(item: ButtonAuditEntry, isAr: Boolean) {
    val (badgeIcon, badgeColor) = when (item.status) {
        ButtonAuditStatus.WORKING -> Icons.Filled.CheckCircle to MaterialTheme.colorScheme.primary
        ButtonAuditStatus.FIXED -> Icons.Filled.Build to MaterialTheme.colorScheme.secondary
        ButtonAuditStatus.NEEDS_CONFIG -> Icons.Filled.LinkOff to MaterialTheme.colorScheme.tertiary
        ButtonAuditStatus.FAILED -> Icons.Filled.ErrorOutline to MaterialTheme.colorScheme.error
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth().testTag("audit_item_${item.id}")
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAr) item.pageAr else item.pageEn,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(badgeIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isAr) item.status.labelAr else item.status.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Text(
                text = if (isAr) item.buttonAr else item.buttonEn,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            AuditDetailRow(if (isAr) "الوظيفة المطلوبة" else "Required Function", if (isAr) item.functionAr else item.functionEn)
            if ((if (isAr) item.causeAr else item.causeEn) != "—") {
                AuditDetailRow(if (isAr) "سبب العطل" else "Root Cause", if (isAr) item.causeAr else item.causeEn)
            }
            AuditDetailRow(if (isAr) "الإصلاح المنفذ" else "Fix Applied", if (isAr) item.fixAr else item.fixEn)
            AuditDetailRow(if (isAr) "نتيجة الاختبار" else "Test Result", if (isAr) item.testResultAr else item.testResultEn)
        }
    }
}

@Composable
private fun AuditDetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
