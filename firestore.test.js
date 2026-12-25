const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write user profiles or bookmarks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertFails(unauthDb.collection("reciters").get());
});

test("Owner can create and update user profile; cannot self-escalate role or include id", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "user",
      lastSurah: 1,
      lastAyah: 1,
      lastPage: 1,
      dailyGoalPages: 4,
      pagesReadToday: 0,
      totalPagesRead: 0,
      streakDays: 1,
      khatmahTargetDays: 30,
      khatmahCompletedJuz: [],
      fontSizeSp: 26,
      themeMode: "system",
      language: "ar",
      selectedReciterId: "ar.alafasy",
      selectedTranslationId: "en.sahih",
      selectedTafsirId: "ar.muyassar",
      reminderEnabled: false,
      reminderHour: 20,
      reminderMinute: 0,
      tasbihTotal: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastSurah: 2,
      lastAyah: 255,
      lastPage: 42,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot escalate role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot mutate createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot inject future timestamp on new doc
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      role: "user",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );
});

test("Cross-user isolation on profiles and bookmarks", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = new Date(Date.now() - 5000);
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      role: "user",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(BOB_UID).collection("bookmarks").doc("s2_a255").set({
      userId: BOB_UID,
      surahNumber: 2,
      ayahNumber: 255,
      ayahText: "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("bookmarks").get());
  await assertFails(aliceDb.collection("users").get());
});

test("Owner bookmark, azkar_progress, reading_logs, quiz_results CRUD succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("s1_a1").set({
      userId: ALICE_UID,
      surahNumber: 1,
      surahNameAr: "سُورَةُ ٱلْفَاتِحَةِ",
      surahNameEn: "Al-Faatiha",
      ayahNumber: 1,
      ayahText: "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
      page: 1,
      juz: 1,
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());

  // Reject extra id field matching @DocumentId exclusion
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("s1_a2").set({
      id: "s1_a2",
      userId: ALICE_UID,
      surahNumber: 1,
      ayahNumber: 2,
      ayahText: "test",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("azkar_progress").doc("morning_1").set({
      userId: ALICE_UID,
      category: "morning",
      count: 1,
      target: 1,
      dateKey: "2026-12-13",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reading_logs").doc("2026-12-13").set({
      userId: ALICE_UID,
      dateKey: "2026-12-13",
      pagesRead: 4,
      ayahsRead: 60,
      minutesSpent: 15,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quiz_results").doc("q1").set({
      userId: ALICE_UID,
      surahNumber: 67,
      surahNameAr: "الملك",
      score: 4,
      totalQuestions: 5,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Admin RBAC: verified admin can manage reciters/announcements/config; spoofed email & regular users denied", async () => {
  const now = new Date(Date.now() - 2000);
  const regularDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const spoofedDb = testEnv.authenticatedContext("spoof_1", { email: "gx4205587@gmail.com", email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();

  const reciterPayload = {
    nameAr: "الحصري مجود",
    nameEn: "Al-Husary Mujawwad",
    style: "مجود",
    riwayah: "حفص عن عاصم",
    editionId: "ar.husarymujawwad",
    sourceUrl: "https://cdn.islamic.network/quran/audio-surah/128/ar.husarymujawwad",
    photoUrl: "https://example.com/husary.jpg",
    licenseInfo: "Islamic Network / Tanzil (Licensed)",
    verified: true,
    bitrate: 128,
    active: true,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(regularDb.collection("reciters").doc("ar_husarymujawwad").set(reciterPayload));
  await assertFails(spoofedDb.collection("reciters").doc("ar_husarymujawwad").set(reciterPayload));
  await assertFails(adminDb.collection("reciters").doc("bad_http").set({ ...reciterPayload, sourceUrl: "http://insecure.example.com/{surah}.mp3" }));
  await assertSucceeds(adminDb.collection("reciters").doc("ar_husarymujawwad").set(reciterPayload));
  await assertSucceeds(regularDb.collection("reciters").get());

  await assertSucceeds(
    adminDb.collection("announcements").doc("ann_1").set({
      titleAr: "تذكير",
      titleEn: "Reminder",
      bodyAr: "اقرأ سورة الكهف يوم الجمعة",
      bodyEn: "Read Surah Al-Kahf on Friday",
      category: "general",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(regularDb.collection("announcements").get());

  await assertSucceeds(
    adminDb.collection("app_config").doc("global").set({
      defaultReciterId: "ar.alafasy",
      defaultTafsirId: "ar.muyassar",
      announcementAr: "",
      announcementEn: "",
      maintenanceMode: false,
      enabledLanguages: ["ar", "en"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(regularDb.collection("app_config").doc("global").update({ maintenanceMode: true, updatedAt: now }));

  // Admin audit logs: admin can create & read; regular user denied; immutable (no update/delete)
  const logPayload = {
    actorUid: ADMIN_UID,
    actorEmail: "gx4205587@gmail.com",
    action: "add_reciter",
    target: "ar.husarymujawwad",
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(regularDb.collection("admin_logs").doc("log_1").set(logPayload));
  await assertSucceeds(adminDb.collection("admin_logs").doc("log_1").set(logPayload));
  await assertSucceeds(adminDb.collection("admin_logs").get());
  await assertFails(adminDb.collection("admin_logs").doc("log_1").update({ action: "tampered" }));
  await assertFails(adminDb.collection("admin_logs").doc("log_1").delete());
});

test("Islamic Seasons Manager RBAC and schema validation", async () => {
  const now = new Date(Date.now() - 2000);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const regularDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();

  const ramadanPayload = {
    seasonKey: "ramadan",
    nameAr: "رمضان المبارك",
    nameEn: "Ramadan",
    greetingAr: "رمضان كريم ومبارك",
    greetingEn: "Ramadan Mubarak",
    cardTitleAr: "فضائل شهر رمضان",
    cardTitleEn: "Virtues of Ramadan",
    cardBodyAr: "شهر القرآن والرحمة والمغفرة",
    cardBodyEn: "Month of the Quran and mercy",
    enabled: true,
    priority: 90,
    startDate: "2027-02-08",
    endDate: "2027-03-09",
    isWeeklyFriday: false,
    primaryHex: "#1E3A5F",
    secondaryHex: "#D4AF37",
    backgroundLightHex: "#F4F6FA",
    backgroundDarkHex: "#0B1524",
    heroStartHex: "#0E2038",
    heroEndHex: "#1E3A5F",
    motifStyle: "crescent_lanterns",
    navStyle: "floating_pill",
    fontFamilyKey: "amiri",
    startTime: "18:00",
    endTime: "05:30",
    hijriMonth: 9,
    hijriStartDay: 1,
    hijriEndDay: 30,
    seasonDateType: "both",
    textPrimaryLightHex: "#101B2E",
    textPrimaryDarkHex: "#F1F5FF",
    fontScale: 1.05,
    iconStyle: "rounded",
    animationStyle: "crescent_glow",
    cardStyle: "elevated",
    preferredDarkMode: "follow",
    bannerImageUrl: "",
    logoUrl: "",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(unauthDb.collection("islamic_seasons").get());
  await assertFails(regularDb.collection("islamic_seasons").doc("ramadan").set(ramadanPayload));
  await assertFails(adminDb.collection("islamic_seasons").doc("bad_hex").set({ ...ramadanPayload, primaryHex: "not-a-color" }));
  await assertFails(adminDb.collection("islamic_seasons").doc("bad_http").set({ ...ramadanPayload, bannerImageUrl: "http://evil.example.com/a.jpg" }));
  await assertFails(adminDb.collection("islamic_seasons").doc("bad_logo").set({ ...ramadanPayload, logoUrl: "http://evil.example.com/logo.png" }));
  await assertFails(adminDb.collection("islamic_seasons").doc("bad_date").set({ ...ramadanPayload, startDate: "08-02-2027" }));
  await assertFails(adminDb.collection("islamic_seasons").doc("bad_time").set({ ...ramadanPayload, startTime: "25:99" }));
  await assertFails(adminDb.collection("islamic_seasons").doc("bad_scale").set({ ...ramadanPayload, fontScale: 2.5 }));
  await assertSucceeds(adminDb.collection("islamic_seasons").doc("ramadan").set(ramadanPayload));
  await assertSucceeds(regularDb.collection("islamic_seasons").get());
  await assertSucceeds(
    adminDb.collection("app_config").doc("global").set({
      defaultReciterId: "ar.alafasy",
      defaultTafsirId: "ar.muyassar",
      announcementAr: "",
      announcementEn: "",
      maintenanceMode: false,
      enabledLanguages: ["ar", "en"],
      seasonMode: "manual",
      manualSeasonKey: "ramadan",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("islamic_seasons").doc("ramadan").update({ enabled: false, startTime: "19:00", updatedAt: new Date(Date.now() - 500) }));
  await assertSucceeds(adminDb.collection("islamic_seasons").doc("ramadan").delete());
});

test("Global Cities Manager RBAC and schema validation", async () => {
  const now = new Date(Date.now() - 2000);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const regularDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();

  const cityPayload = {
    nameAr: "الخبر",
    nameEn: "Khobar",
    countryAr: "السعودية",
    countryEn: "Saudi Arabia",
    countryCode: "SA",
    regionAr: "المنطقة الشرقية",
    regionEn: "Eastern Province",
    latitude: 26.2172,
    longitude: 50.1971,
    timeZoneId: "Asia/Riyadh",
    defaultMethodId: "makkah",
    source: "Open-Meteo Geocoding",
    verified: true,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(unauthDb.collection("cities").get());
  await assertFails(regularDb.collection("cities").doc("sa_khobar").set(cityPayload));
  await assertFails(adminDb.collection("cities").doc("bad_lat").set({ ...cityPayload, latitude: 120.0 }));
  await assertFails(adminDb.collection("cities").doc("bad_lng").set({ ...cityPayload, longitude: -190.0 }));
  await assertFails(adminDb.collection("cities").doc("bad_tz").set({ ...cityPayload, timeZoneId: "not_a_tz" }));
  await assertFails(adminDb.collection("cities").doc("bad_cc").set({ ...cityPayload, countryCode: "SAU" }));
  await assertFails(adminDb.collection("cities").doc("bad_method").set({ ...cityPayload, defaultMethodId: "unknown" }));
  await assertSucceeds(adminDb.collection("cities").doc("sa_khobar").set(cityPayload));
  await assertSucceeds(regularDb.collection("cities").get());
  await assertSucceeds(adminDb.collection("cities").doc("sa_khobar").update({
    regionAr: "الشرقية",
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertSucceeds(adminDb.collection("cities").doc("sa_khobar").delete());
});

test("Ramadan Countdown config validation and RBAC on app_config/global", async () => {
  const now = new Date(Date.now() - 2000);
  const regularDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();

  const baseConfig = {
    defaultReciterId: "ar.alafasy",
    defaultTafsirId: "ar.muyassar",
    announcementAr: "",
    announcementEn: "",
    maintenanceMode: false,
    enabledLanguages: ["ar", "en"],
    seasonMode: "auto",
    manualSeasonKey: "",
    ramadanStartDate: "2027-02-08",
    ramadanEndDate: "2027-03-09",
    ramadanConfirmed: false,
    createdAt: now,
    updatedAt: now,
  };

  // Regular user cannot set or update Ramadan dates
  await assertFails(regularDb.collection("app_config").doc("global").set(baseConfig));

  // Admin rejected on invalid date format
  await assertFails(
    adminDb.collection("app_config").doc("global").set({
      ...baseConfig,
      ramadanStartDate: "08-02-2027",
    })
  );

  // Admin rejected on invalid end date format
  await assertFails(
    adminDb.collection("app_config").doc("global").set({
      ...baseConfig,
      ramadanEndDate: "2027/03/09",
    })
  );

  // Admin rejected on non-boolean ramadanConfirmed
  await assertFails(
    adminDb.collection("app_config").doc("global").set({
      ...baseConfig,
      ramadanConfirmed: "true",
    })
  );

  // Admin succeeds with valid unconfirmed date
  await assertSucceeds(adminDb.collection("app_config").doc("global").set(baseConfig));

  // Regular user can read config, cannot update Ramadan fields
  await assertSucceeds(regularDb.collection("app_config").doc("global").get());
  await assertFails(
    regularDb.collection("app_config").doc("global").update({
      ramadanConfirmed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can confirm official announcement and clear end date
  await assertSucceeds(
    adminDb.collection("app_config").doc("global").update({
      ramadanStartDate: "2027-02-09",
      ramadanEndDate: "",
      ramadanConfirmed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Imsakiyah admin method approval validation and RBAC on app_config/global", async () => {
  const now = new Date(Date.now() - 2000);
  const regularDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();

  const baseConfig = {
    defaultReciterId: "ar.alafasy",
    defaultTafsirId: "ar.muyassar",
    announcementAr: "",
    announcementEn: "",
    maintenanceMode: false,
    enabledLanguages: ["ar", "en"],
    seasonMode: "auto",
    manualSeasonKey: "",
    imsakiyahApprovedMethodId: "makkah",
    imsakOffsetMinutes: 10,
    imsakiyahMethodApproved: true,
    imsakiyahMethodNoteAr: "تُحسب فلكياً وفق تقويم أم القرى",
    imsakiyahMethodNoteEn: "Computed astronomically via Umm al-Qura",
    createdAt: now,
    updatedAt: now,
  };

  // Regular user denied
  await assertFails(regularDb.collection("app_config").doc("global").set(baseConfig));

  // Admin rejected on invalid calculation method ID
  await assertFails(
    adminDb.collection("app_config").doc("global").set({
      ...baseConfig,
      imsakiyahApprovedMethodId: "fake_random_method",
    })
  );

  // Admin rejected on out-of-range imsakOffsetMinutes
  await assertFails(
    adminDb.collection("app_config").doc("global").set({
      ...baseConfig,
      imsakOffsetMinutes: 45,
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("global").set({
      ...baseConfig,
      imsakOffsetMinutes: 2,
    })
  );

  // Admin succeeds with valid astronomical method approval
  await assertSucceeds(adminDb.collection("app_config").doc("global").set(baseConfig));
  await assertSucceeds(regularDb.collection("app_config").doc("global").get());

  // Regular user cannot alter approved calculation method
  await assertFails(
    regularDb.collection("app_config").doc("global").update({
      imsakiyahApprovedMethodId: "egypt",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can revert to city default (empty string)
  await assertSucceeds(
    adminDb.collection("app_config").doc("global").update({
      imsakiyahApprovedMethodId: "",
      imsakOffsetMinutes: 15,
      imsakiyahMethodApproved: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Islamic Calendar events RBAC, published visibility, and schema validation", async () => {
  const now = new Date(Date.now() - 2000);
  const regularDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();

  const eventPayload = {
    titleAr: "يوم عاشوراء",
    titleEn: "Day of Ashura",
    descriptionAr: "صيام مستحب في العاشر من محرم",
    descriptionEn: "Recommended fast on 10th Muharram",
    hijriMonth: 1,
    hijriDay: 10,
    startDate: "2027-06-15",
    endDate: "2027-06-15",
    category: "fasting",
    linkedSeasonKey: "",
    published: true,
    notifyBeforeDays: 2,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(regularDb.collection("islamic_events").doc("ashura").set(eventPayload));
  await assertFails(adminDb.collection("islamic_events").doc("bad_month").set({ ...eventPayload, hijriMonth: 13 }));
  await assertFails(adminDb.collection("islamic_events").doc("bad_cat").set({ ...eventPayload, category: "unknown" }));
  await assertSucceeds(adminDb.collection("islamic_events").doc("ashura").set(eventPayload));
  await assertSucceeds(regularDb.collection("islamic_events").doc("ashura").get());

  // Draft event cannot be read via get by regular user
  await assertSucceeds(adminDb.collection("islamic_events").doc("draft_evt").set({ ...eventPayload, published: false }));
  await assertFails(regularDb.collection("islamic_events").doc("draft_evt").get());
  await assertSucceeds(adminDb.collection("islamic_events").doc("draft_evt").get());
  await assertSucceeds(adminDb.collection("islamic_events").doc("draft_evt").delete());
});

test("Granular per-section admin permissions, prayer defaults, notifications, and undo audit logs", async () => {
  const now = new Date(Date.now() - 2000);
  const superAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();
  const citiesModUid = "mod_cities_1";
  const citiesModDb = testEnv.authenticatedContext(citiesModUid, { email: "citiesmod@example.com", email_verified: true }).firestore();

  // Super admin grants only 'cities' permission
  await assertSucceeds(
    superAdminDb.collection("admins").doc(citiesModUid).set({
      email: "citiesmod@example.com",
      displayName: "Cities Moderator",
      permissions: ["cities"],
      enabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cities moderator CAN manage cities
  await assertSucceeds(
    citiesModDb.collection("cities").doc("ae_sharjah").set({
      nameAr: "الشارقة",
      nameEn: "Sharjah",
      countryAr: "الإمارات",
      countryEn: "UAE",
      countryCode: "AE",
      latitude: 25.3463,
      longitude: 55.4209,
      timeZoneId: "Asia/Dubai",
      defaultMethodId: "dubai",
      source: "Open-Meteo Geocoding",
      verified: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cities moderator CANNOT manage announcements, events, themes, or admins
  await assertFails(
    citiesModDb.collection("announcements").doc("mod_ann").set({
      titleAr: "إشعار",
      titleEn: "Alert",
      bodyAr: "اختبار",
      bodyEn: "Test",
      published: true,
      targetAudience: "all",
      priority: "normal",
      scheduledDate: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    citiesModDb.collection("islamic_events").doc("mod_evt").set({
      titleAr: "مناسبة",
      titleEn: "Event",
      hijriMonth: 1,
      hijriDay: 1,
      category: "general",
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(superAdminDb.collection("admins").doc(citiesModUid).update({ enabled: false, permissions: ["cities"], email: "citiesmod@example.com", displayName: "Cities Moderator", updatedAt: new Date(Date.now() + 60000) }));

  // Super admin can save extended announcements, prayer defaults + globalConfigVersion, and undo snapshot log
  await assertSucceeds(
    superAdminDb.collection("announcements").doc("ann_pub").set({
      titleAr: "تنبيه هام",
      titleEn: "Important",
      bodyAr: "تحديث مواقيت الصلاة",
      bodyEn: "Prayer times updated",
      category: "prayer",
      published: true,
      targetAudience: "ar",
      scheduledDate: "2027-02-01",
      priority: "high",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    superAdminDb.collection("app_config").doc("global").set({
      defaultReciterId: "ar.alafasy",
      defaultTafsirId: "ar.muyassar",
      announcementAr: "",
      announcementEn: "",
      maintenanceMode: false,
      enabledLanguages: ["ar", "en"],
      defaultPrayerMethodId: "egypt",
      defaultAsrMadhabId: "hanafi",
      defaultHighLatRuleId: "angle_based",
      defaultFajrOffset: -2,
      defaultMaghribOffset: 1,
      globalConfigVersion: 2,
      lastPublishedBy: "gx4205587@gmail.com",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    superAdminDb.collection("app_config").doc("global").update({
      defaultAsrMadhabId: "invalid_madhab",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    superAdminDb.collection("admin_logs").doc("log_undo_1").set({
      actorUid: ADMIN_UID,
      actorEmail: "gx4205587@gmail.com",
      action: "update_city",
      target: "ae_sharjah",
      section: "cities",
      targetCollection: "cities",
      targetDocId: "ae_sharjah",
      previousSnapshotJson: '{"nameAr":"الشارقة","nameEn":"Sharjah"}',
      canUndo: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(superAdminDb.collection("admin_logs").doc("log_undo_1").delete());

  // Disabling the moderator revokes access to cities too
  await assertSucceeds(
    superAdminDb.collection("admins").doc(citiesModUid).update({
      enabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(citiesModDb.collection("cities").doc("ae_sharjah").delete());
});

test("Extended admin notifications schema validation and cancellation rules", async () => {
  const now = new Date(Date.now() - 2000);
  const regularDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();

  const extendedAnn = {
    titleAr: "فضل صيام يوم عرفة",
    titleEn: "Virtue of Fasting Arafah",
    bodyAr: "صيام يوم عرفة يكفر السنة الماضية والباقية.",
    bodyEn: "Fasting the Day of Arafah expiates sins of two years.",
    category: "occasions",
    published: true,
    targetAudience: "hadramawt_users",
    scheduledDate: "2027-05-15",
    scheduledTime: "08:30",
    priority: "high",
    imageUrl: "https://example.com/arafah-banner.png",
    targetSection: "calendar",
    dedupeKey: "arafah_2027",
    deliveryStatus: "scheduled",
    cancelled: false,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(regularDb.collection("announcements").doc("ext_1").set(extendedAnn));
  await assertFails(adminDb.collection("announcements").doc("bad_img").set({ ...extendedAnn, imageUrl: "http://insecure.example.com/a.png" }));
  await assertFails(adminDb.collection("announcements").doc("bad_time").set({ ...extendedAnn, scheduledTime: "25:99" }));
  await assertFails(adminDb.collection("announcements").doc("bad_aud").set({ ...extendedAnn, targetAudience: "everyone_spam" }));
  await assertFails(adminDb.collection("announcements").doc("bad_status").set({ ...extendedAnn, deliveryStatus: "unknown" }));
  await assertSucceeds(adminDb.collection("announcements").doc("ext_1").set(extendedAnn));

  // Admin can cancel an active notification
  await assertSucceeds(
    adminDb.collection("announcements").doc("ext_1").update({
      published: false,
      cancelled: true,
      deliveryStatus: "cancelled",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Regular user cannot cancel or alter
  await assertFails(
    regularDb.collection("announcements").doc("ext_1").update({
      cancelled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Multi-language UserProfile + private user backups isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      role: "user",
      language: "fr",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid language code rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "xx",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner backup succeeds; cross-user backup read/write fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("bk_1").set({
      userId: ALICE_UID,
      appVersion: "2.0",
      summary: "5 bookmarks, 3 zakat records",
      itemsCount: 8,
      payloadJson: '{"version":1}',
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("backups").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("backups").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("backups").doc("bk_hack").set({
      userId: BOB_UID,
      appVersion: "2.0",
      summary: "hack",
      itemsCount: 1,
      payloadJson: "{}",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Group Khatmahs & Juz claims enforce membership and owner protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("group_khatmahs").get());

  await assertSucceeds(
    aliceDb.collection("group_khatmahs").doc("khatmah_1").set({
      title: "ختمة العشر الأوائل",
      description: "ختمة مباركة",
      inviteCode: "NOOR2026",
      ownerUid: ALICE_UID,
      ownerName: "Alice",
      targetDays: 10,
      memberUids: [ALICE_UID],
      completedJuzCount: 0,
      status: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob joins by adding himself to memberUids
  await assertSucceeds(
    bobDb.collection("group_khatmahs").doc("khatmah_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot alter ownerUid or targetDays
  await assertFails(
    bobDb.collection("group_khatmahs").doc("khatmah_1").update({
      targetDays: 5,
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob claims Juz 5 and completes it
  await assertSucceeds(
    bobDb.collection("group_khatmahs").doc("khatmah_1").collection("juz_claims").doc("juz_5").set({
      juzNumber: 5,
      claimedByUid: BOB_UID,
      claimedByName: "Bob",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("group_khatmahs").doc("khatmah_1").collection("juz_claims").doc("juz_5").update({
      claimedByUid: BOB_UID,
      claimedByName: "Bob",
      completed: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Unrelated Bob cannot delete Alice's group khatmah
  await assertFails(bobDb.collection("group_khatmahs").doc("khatmah_1").delete());
  await assertSucceeds(aliceDb.collection("group_khatmahs").doc("khatmah_1").delete());
});

test("User reports enforce owner create/filtered-list and admin-only triage", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // User cannot submit pre-resolved status
  await assertFails(
    aliceDb.collection("user_reports").doc("rep_bad").set({
      userId: ALICE_UID,
      type: "bug",
      title: "Fake status",
      description: "Trying resolved status on create",
      status: "resolved",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid report creation
  await assertSucceeds(
    aliceDb.collection("user_reports").doc("rep_1").set({
      userId: ALICE_UID,
      reporterName: "Alice",
      type: "content_error",
      targetRef: "حديث ١",
      title: "تنسيق رقم التخريج",
      description: "ملاحظة على رقم الصفحة في التخريج",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can query her own reports; cannot list all reports or read Bob's
  await assertSucceeds(aliceDb.collection("user_reports").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("user_reports").get());
  await assertFails(bobDb.collection("user_reports").doc("rep_1").get());

  // User cannot self-resolve
  await assertFails(
    aliceDb.collection("user_reports").doc("rep_1").update({
      status: "resolved",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can list all and resolve
  await assertSucceeds(adminDb.collection("user_reports").get());
  await assertSucceeds(
    adminDb.collection("user_reports").doc("rep_1").update({
      status: "resolved",
      adminNote: "تمت المراجعة والتحديث بنجاح",
      resolvedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Encyclopedia books allow authenticated read and admin-only license-verified writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  const book = {
    titleAr: "الأربعون النووية",
    titleEn: "Al-Arba'in al-Nawawiyyah",
    authorAr: "الإمام النووي",
    authorEn: "Imam al-Nawawi",
    categoryAr: "الحديث",
    descriptionAr: "كتاب جامع لأهم قواعد الدين",
    licenseInfo: "Public Domain Classical Text",
    licenseVerified: true,
    published: true,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(aliceDb.collection("encyclopedia_books").doc("bk_nawawi").set(book));
  await assertSucceeds(adminDb.collection("encyclopedia_books").doc("bk_nawawi").set(book));
  await assertSucceeds(aliceDb.collection("encyclopedia_books").get());
});

test("Weather Manager RBAC: config, admin alerts (non-official enforced), error logs, and admin-only server key metadata", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);
  const nowMs = Date.now();

  // Weather settings in app_config/global
  await assertFails(
    aliceDb.collection("app_config").doc("global").set({
      defaultReciterId: "ar.alafasy",
      defaultTafsirId: "ar.muyassar",
      maintenanceMode: false,
      weatherEnabled: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("global").set({
      defaultReciterId: "ar.alafasy",
      defaultTafsirId: "ar.muyassar",
      maintenanceMode: false,
      weatherEnabled: true,
      weatherProvider: "invalid_provider",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("app_config").doc("global").set({
      defaultReciterId: "ar.alafasy",
      defaultTafsirId: "ar.muyassar",
      maintenanceMode: false,
      weatherEnabled: true,
      weatherProvider: "open_meteo",
      weatherRefreshMinutes: 30,
      weatherProxyUrl: "",
      weatherServerKeyConfigured: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("app_config").doc("global").get());

  // Admin weather alert MUST have isOfficial: false and valid expiration
  const validAlert = {
    titleAr: "تنبيه رياح نشطة في ساحل حضرموت",
    titleEn: "Active Winds Advisory in Coastal Hadramawt",
    messageAr: "تنبيه إرشادي من إدارة التطبيق بخصوص نشاط الرياح.",
    messageEn: "App admin advisory regarding gusty coastal winds.",
    alertType: "admin_advisory",
    severity: "moderate",
    regionCityId: "mukalla",
    regionNameAr: "مدينة المكلا",
    regionNameEn: "Al Mukalla",
    active: true,
    isOfficial: false,
    issuedAtMs: nowMs - 60000,
    expiresAtMs: nowMs + 3600000,
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(aliceDb.collection("weather_alerts").doc("wa_1").set(validAlert));
  await assertFails(adminDb.collection("weather_alerts").doc("wa_fake_official").set({ ...validAlert, isOfficial: true }));
  await assertFails(adminDb.collection("weather_alerts").doc("wa_bad_exp").set({ ...validAlert, expiresAtMs: nowMs - 120000 }));
  await assertSucceeds(adminDb.collection("weather_alerts").doc("wa_1").set(validAlert));
  await assertSucceeds(aliceDb.collection("weather_alerts").get());

  // Admin-only server key metadata: NEVER readable or writable by regular or unauth users
  const secretMeta = {
    providerName: "server_proxy",
    serverProxyUrl: "https://weather-proxy.example.com/v1/forecast",
    keyConfiguredOnServer: true,
    keyHintLabel: "Server Env KEY_2026",
    updatedByEmail: "gx4205587@gmail.com",
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(unauthDb.collection("weather_admin_secrets").get());
  await assertFails(aliceDb.collection("weather_admin_secrets").get());
  await assertFails(aliceDb.collection("weather_admin_secrets").doc("default").set(secretMeta));
  await assertSucceeds(adminDb.collection("weather_admin_secrets").doc("default").set(secretMeta));
  await assertFails(aliceDb.collection("weather_admin_secrets").doc("default").get());
  await assertSucceeds(adminDb.collection("weather_admin_secrets").doc("default").get());

  // Error logs: signed-in user can submit own log; only admin can read list
  const errLog = {
    userId: ALICE_UID,
    cityId: "mukalla",
    provider: "open_meteo",
    httpCode: 503,
    errorCode: "http_503",
    errorMessage: "Upstream timeout",
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(aliceDb.collection("weather_error_logs").doc("err_1").set(errLog));
  await assertFails(aliceDb.collection("weather_error_logs").get());
  await assertSucceeds(adminDb.collection("weather_error_logs").get());
});

test("App Releases Manager RBAC, HTTPS links, SHA-256 validation, and createdAt immutability", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();
  const modUid = "mod_updates_1";
  const modDb = testEnv.authenticatedContext(modUid, { email: "updatesmod@example.com", email_verified: true }).firestore();
  const citiesModUid = "mod_cities_only";
  const citiesModDb = testEnv.authenticatedContext(citiesModUid, { email: "cities@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("admins").doc(modUid).set({
      email: "updatesmod@example.com",
      displayName: "Updates Admin",
      permissions: ["app_updates"],
      enabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("admins").doc(citiesModUid).set({
      email: "cities@example.com",
      displayName: "Cities Only",
      permissions: ["cities"],
      enabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  const validRelease = {
    androidVersionName: "1.2.0",
    androidVersionCode: 3,
    minSupportedVersionCode: 1,
    iosLatestVersion: "1.2.0",
    iosMinSupportedVersion: "1.0",
    releaseDate: "2026-12-18",
    featuresAr: "تحسينات شاملة في الأداء وإضافة قسم التحديثات",
    featuresEn: "Performance improvements and in-app updates manager",
    changelogAr: ["إصلاحات في نظام الصوتيات", "تحسين تنبيهات الأذان"],
    changelogEn: ["Audio stability fixes", "Adhan notification polish"],
    androidApkUrl: "https://cdn.example.com/releases/noor-v1.2.0.apk",
    androidApkSha256: "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
    androidApkSizeBytes: 24500000,
    googlePlayUrl: "https://play.google.com/store/apps/details?id=com.aistudio.nooralquran.qrmzva",
    iosDirectUrl: "https://example.com/ios/noor",
    appStoreUrl: "https://apps.apple.com/app/id000000",
    mandatory: false,
    published: true,
    updatedByEmail: "updatesmod@example.com",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(unauthDb.collection("app_releases").doc("current").get());
  await assertFails(unauthDb.collection("app_releases").doc("current").set(validRelease));
  await assertFails(aliceDb.collection("app_releases").doc("current").set(validRelease));
  await assertFails(citiesModDb.collection("app_releases").doc("current").set(validRelease));

  await assertFails(modDb.collection("app_releases").doc("bad_http").set({ ...validRelease, androidApkUrl: "http://insecure.example.com/app.apk" }));
  await assertFails(modDb.collection("app_releases").doc("bad_sha").set({ ...validRelease, androidApkSha256: "not-hex-sha" }));
  await assertFails(modDb.collection("app_releases").doc("bad_date").set({ ...validRelease, releaseDate: "18-12-2026" }));

  await assertSucceeds(modDb.collection("app_releases").doc("current").set(validRelease));
  await assertSucceeds(aliceDb.collection("app_releases").doc("current").get());

  await assertSucceeds(
    modDb.collection("app_releases").doc("current").update({
      mandatory: true,
      minSupportedVersionCode: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    modDb.collection("app_releases").doc("current").update({
      createdAt: new Date(Date.now() - 400),
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("feature_flags: signed-in read, feature_flags admin write, invalid visibility denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();
  const flagModUid = "mod_flags_1";
  const flagModDb = testEnv.authenticatedContext(flagModUid, { email: "flags@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("admins").doc(flagModUid).set({
      email: "flags@example.com",
      displayName: "Flags Admin",
      permissions: ["feature_flags"],
      enabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  const validFlag = {
    featureKey: "weather",
    enabled: true,
    visibility: "registered_only",
    lockedMessageAr: "سجّل دخولك للطقس",
    lockedMessageEn: "Sign in for weather",
    updatedByEmail: "flags@example.com",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(unauthDb.collection("feature_flags").doc("weather").get());
  await assertFails(aliceDb.collection("feature_flags").doc("weather").set(validFlag));
  await assertFails(flagModDb.collection("feature_flags").doc("weather").set({ ...validFlag, visibility: "everyone_bad" }));
  await assertFails(flagModDb.collection("feature_flags").doc("weather").set({ ...validFlag, featureKey: "mismatch" }));

  await assertSucceeds(flagModDb.collection("feature_flags").doc("weather").set(validFlag));
  await assertSucceeds(aliceDb.collection("feature_flags").doc("weather").get());
  await assertSucceeds(
    flagModDb.collection("feature_flags").doc("weather").update({
      enabled: false,
      visibility: "hidden",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("feature_flags").doc("weather").delete());
  await assertSucceeds(flagModDb.collection("feature_flags").doc("weather").delete());
});

test("users/{uid}/devices: owner-only CRUD, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  const validDevice = {
    userId: ALICE_UID,
    deviceId: "dev_abc123",
    deviceName: "Pixel 9 Pro",
    platform: "android",
    appVersion: "1.0",
    lastActiveAtMs: Date.now() - 1000,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_abc123").set(validDevice));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_abc123").set({ ...validDevice, platform: "windows" }));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_abc123").set(validDevice));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_abc123").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_abc123").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_abc123").delete());
});

test("Multi-quality reciters and radio_episodes enforce HTTPS URLs, valid formats, and bitrate bounds", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();
  const regularDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  const validMultiReciter = {
    nameAr: "مشاري العفاسي",
    nameEn: "Mishary Alafasy",
    style: "مرتل",
    riwayah: "حفص عن عاصم",
    editionId: "ar.alafasy",
    sourceUrl: "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/{surah}.mp3",
    photoUrl: "",
    licenseInfo: "Islamic Network",
    verified: true,
    bitrate: 128,
    active: true,
    lowQualityUrl: "https://cdn.example.com/32/{surah3}.opus",
    mediumQualityUrl: "https://cdn.islamic.network/quran/audio-surah/64/ar.alafasy/{surah}.mp3",
    highQualityUrl: "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/{surah}.mp3",
    lowBitrate: 32,
    mediumBitrate: 64,
    highBitrate: 128,
    audioFormat: "mp3",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(regularDb.collection("reciters").doc("multi_1").set(validMultiReciter));
  await assertFails(adminDb.collection("reciters").doc("bad_http_q").set({ ...validMultiReciter, lowQualityUrl: "http://insecure.example.com/a.mp3" }));
  await assertFails(adminDb.collection("reciters").doc("bad_fmt_q").set({ ...validMultiReciter, audioFormat: "wav" }));
  await assertFails(adminDb.collection("reciters").doc("bad_br_q").set({ ...validMultiReciter, highBitrate: 999 }));
  await assertSucceeds(adminDb.collection("reciters").doc("multi_1").set(validMultiReciter));

  const validMultiEpisode = {
    stationId: "quran_kareem",
    titleAr: "حلقة مسجلة متعددة الجودات",
    titleEn: "Multi-Quality Recorded Episode",
    reciterNameAr: "العفاسي",
    reciterNameEn: "Alafasy",
    surahNumber: 1,
    category: "quran",
    audioUrl: "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/1.mp3",
    durationSec: 60,
    estimatedSizeBytes: 1000000,
    sortOrder: 1,
    downloadAllowed: true,
    licenseInfo: "Licensed",
    licenseVerified: true,
    published: true,
    lowQualityUrl: "https://cdn.example.com/32/001.opus",
    mediumQualityUrl: "https://cdn.islamic.network/quran/audio-surah/64/ar.alafasy/1.mp3",
    highQualityUrl: "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/1.mp3",
    lowBitrate: 32,
    mediumBitrate: 64,
    highBitrate: 128,
    lowSizeBytes: 240000,
    mediumSizeBytes: 480000,
    highSizeBytes: 960000,
    audioFormat: "m4a",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(regularDb.collection("radio_episodes").doc("ep_multi_1").set(validMultiEpisode));
  await assertFails(adminDb.collection("radio_episodes").doc("ep_bad_http").set({ ...validMultiEpisode, mediumQualityUrl: "http://evil.example.com/a.mp3" }));
  await assertFails(adminDb.collection("radio_episodes").doc("ep_bad_fmt").set({ ...validMultiEpisode, audioFormat: "flac" }));
  await assertSucceeds(adminDb.collection("radio_episodes").doc("ep_multi_1").set(validMultiEpisode));
  await assertSucceeds(regularDb.collection("radio_episodes").doc("ep_multi_1").get());
});

test("Central app_settings/theme allows public guest & user get, blocks list/delete and non-admin writes, and validates schema", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const regularDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "gx4205587@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  const validTheme = {
    isPublished: true,
    publishedThemeKey: "ramadan",
    nameAr: "ثيم رمضان",
    nameEn: "Ramadan Theme",
    greetingAr: "رمضان مبارك",
    greetingEn: "Ramadan Mubarak",
    primaryHex: "#1B3B6F",
    secondaryHex: "#E5B94C",
    backgroundLightHex: "#F4F6FB",
    backgroundDarkHex: "#081224",
    textPrimaryLightHex: "#10203B",
    textPrimaryDarkHex: "#EDF3FC",
    cardSurfaceLightHex: "#FFFFFF",
    cardSurfaceDarkHex: "#10203B",
    heroStartHex: "#0B1D3A",
    heroEndHex: "#1E4B7A",
    motifStyle: "crescent_lanterns",
    navStyle: "floating_pill",
    fontFamilyKey: "cairo",
    fontScale: 1.05,
    fontWeightKey: "medium",
    iconStyle: "rounded",
    animationStyle: "crescent_glow",
    cardStyle: "elevated",
    cornerRadiusDp: 22,
    cardElevationDp: 4,
    cardOpacity: 0.96,
    mushafBgHex: "#FBF6E9",
    prayerCardAccentHex: "#1B3B6F",
    preferredDarkMode: "follow",
    bannerImageUrl: "",
    logoUrl: "",
    allowUserThemeSelection: false,
    autoSeasonalEnabled: true,
    separateMushafThemeEnabled: true,
    mushafThemeKey: "calm_reading",
    globalHijriOffsetDays: 0,
    previousThemeKey: "default",
    previousThemeJson: "{}",
    themeVersion: 2,
    publishedByEmail: "gx4205587@gmail.com",
    publishedAt: now,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(unauthDb.collection("app_settings").get());
  await assertFails(regularDb.collection("app_settings").get());
  await assertFails(unauthDb.collection("app_settings").doc("other_doc").get());

  await assertFails(unauthDb.collection("app_settings").doc("theme").set(validTheme));
  await assertFails(regularDb.collection("app_settings").doc("theme").set(validTheme));

  await assertFails(adminDb.collection("app_settings").doc("theme").set({ ...validTheme, primaryHex: "bad" }));
  await assertFails(adminDb.collection("app_settings").doc("theme").set({ ...validTheme, bannerImageUrl: "http://evil.com/x.png" }));
  await assertFails(adminDb.collection("app_settings").doc("theme").set({ ...validTheme, fontScale: 2.5 }));
  await assertFails(adminDb.collection("app_settings").doc("theme").set({ ...validTheme, cornerRadiusDp: 99 }));
  await assertFails(adminDb.collection("app_settings").doc("other_doc").set(validTheme));

  await assertSucceeds(adminDb.collection("app_settings").doc("theme").set(validTheme));
  await assertSucceeds(unauthDb.collection("app_settings").doc("theme").get());
  await assertSucceeds(regularDb.collection("app_settings").doc("theme").get());

  await assertSucceeds(
    adminDb.collection("app_settings").doc("theme").update({
      isPublished: false,
      themeVersion: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(adminDb.collection("app_settings").doc("theme").delete());
  await assertFails(regularDb.collection("app_settings").doc("theme").update({ isPublished: true, themeVersion: 99, updatedAt: new Date(Date.now() - 500) }));
});





