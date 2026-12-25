# نور القرآن — Noor Al-Quran (Android)

> تطبيق إسلامي متكامل مبني بلغة **Kotlin وJetpack Compose** مع **Firebase (Auth + Firestore)** و**Room** للعمل دون إنترنت.

## المعمارية (Clean Feature-Oriented MVVM)
- `app/src/main/java/com/example/model/` — نماذج المصحف (114 سورة / 6236 آية)، نماذج Firestore الآمنة (`@Keep`, `@DocumentId`, `@ServerTimestamp`)، وقاعدة بيانات الأذكار الموثوقة (حصن المسلم).
- `app/src/main/java/com/example/data/`
  - `NetworkApis.kt` — عملاء Retrofit/Moshi لمصدر النص القرآني العثماني المعتمد (`api.alquran.cloud`) وواجهة مواقيت الصلاة (`api.aladhan.com`).
  - `QuranCacheDb.kt` — قاعدة بيانات Room المحلية لتخزين السور والآيات والتفسير والترجمات للعمل دون إنترنت.
  - `OfflinePrayerCalculator.kt` — حاسبة فلكية محلية لمواقيت الصلاة (أم القرى، رابطة العالم الإسلامي، المصرية، ISNA، كراتشي + مذهبا الشافعي والحنفي) وتاريخ هجري تقريبي دون إنترنت.
  - `AudioPlayerController.kt` — مشغل صوتيات `MediaPlayer` مع تحكم بالسرعة والتكرار ومؤقت النوم والتحميل وإدارة الملفات المحملة محلياً.
  - `AppPreferencesStore.kt` — تخزين DataStore لموقع الصلاة وطريقة الحساب والمذهب وآخر موضع استماع وهدف الحفظ الأسبوعي.
  - `FirestoreRepository.kt` + `AuthHelper.kt` — مصادقة Google عبر Jetpack `CredentialManager` ومزامنة سحابية آمنة مع سجل نشاط المدير (`admin_logs`).
  - `ShareAndReminderHelpers.kt` — مشاركة الآيات كنص أو بطاقة صورة عالية الدقة + إشعارات وتذكير القراءة اليومي.
- `app/src/main/java/com/example/ui/` — واجهات Compose بالزمردي والذهبي مع دعم العربية (RTL) والإنجليزية (LTR) والوضع الليلي والنهاري والتخطيط المتكيف للهواتف والأجهزة اللوحية.

## موثوقية النص القرآني والترخيص
- **لا يُستخدم أي ذكاء اصطناعي لتوليد النص القرآني أو تصحيحه أو تفسيره.**
- النص العثماني والتفاسير والترجمات تُجلب مباشرة من `api.alquran.cloud` (مستند إلى مشروع Tanzil / مجمع الملك فهد لطباعة المصحف الشريف) وتُخزَّن محلياً في Room.
- يرجى مراجعة شروط استخدام [Tanzil](https://tanzil.net/docs/text_license) و[Al-Quran Cloud](https://alquran.cloud/terms) قبل النشر التجاري.

## الأمان والصلاحيات
- قواعد Firestore الصفرية (`firestore.rules`) مختبرة عبر `firestore.test.js` (`5/5 PASS`).
- أدوار الإدارة المدعومة: `admin`, `editor`, `moderator`, `user` (لا يُسمح برفع الصلاحيات من العميل أبداً).
- لا توجد مفاتيح سرية أو صلاحيات Admin SDK داخل كود التطبيق.

## الاختبارات والتحقق
```bash
# اختبارات الوحدة (القبلة، حساب المواقيت دون إنترنت، الأذكار)
./gradlew :app:testDebugUnitTest

# اختبارات قواعد أمان Firestore
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js

# بناء نسخة Debug / Release
./gradlew :app:assembleDebug
./gradlew :app:bundleRelease
```

## نطاق المنصة
- هذا المشروع مُنشأ كـ **Android أصلي (Kotlin/Jetpack Compose)** داخل بيئة AI Studio Android.
- لبناء نسخ iOS أو لوحة إدارة ويب Next.js بـ Firebase Admin SDK أو Cloud Functions/FCM/Storage، يلزم تنفيذها في مستودع منفصل (خارج بيئة Android الحالية).
