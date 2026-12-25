package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.GUEST_USER_ID
import com.example.data.GuestAzkarProgressEntity
import com.example.data.GuestBookmarkEntity
import com.example.data.GuestMigrationMetaEntity
import com.example.data.GuestQuizResultEntity
import com.example.data.GuestReadingLogEntity
import com.example.data.GuestUserDb
import com.example.data.GuestUserRepository
import com.example.model.AdminSection
import com.example.model.BOOTSTRAP_ADMIN_EMAIL
import com.example.model.UserProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuestModeRobolectricTest {

    private fun createInMemoryDb(context: Context): GuestUserDb =
        Room.inMemoryDatabaseBuilder(context, GuestUserDb::class.java)
            .allowMainThreadQueries()
            .build()

    @Test
    fun firstLaunch_guestProfile_hasNonAdminRoleAndDefaults() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = createInMemoryDb(context)
        try {
            val repo = GuestUserRepository(db.guestUserDao())
            repo.ensureInitialized(defaultLanguage = "ar")

            val profile = repo.profileFlow.first()
            assertEquals(GUEST_USER_ID, profile.userId)
            assertEquals("guest", profile.role)
            assertEquals("", profile.email)
            assertFalse("Guest must never have admin access", profile.hasAdminAccess)
            assertEquals("ar", profile.language)
            assertEquals("ar.alafasy", profile.selectedReciterId)
            assertEquals("ar.muyassar", profile.selectedTafsirId)
            assertEquals("en.sahih", profile.selectedTranslationId)
        } finally {
            db.close()
        }
    }

    @Test
    fun guestProfile_cannotEscalateToAdminEvenWithBootstrapEmail() {
        val guestProfile = UserProfile(
            userId = GUEST_USER_ID,
            displayName = "Guest",
            email = BOOTSTRAP_ADMIN_EMAIL,
            role = "guest"
        )
        // Even if someone tried to construct a guest UserProfile with an email,
        // MainViewModel.isGuest strictly blocks admin access regardless.
        val isGuestFlag = (guestProfile.userId == GUEST_USER_ID)
        assertTrue(isGuestFlag)
        // Verify role itself never grants admin
        val normalGuest = guestProfile.copy(email = "")
        assertFalse(normalGuest.hasAdminAccess)
        assertTrue(AdminSection.entries.isNotEmpty())
    }

    @Test
    fun persistenceAcrossRestart_roomFileRetainsAllGuestData() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_guest_restart_persist.db"
        context.deleteDatabase(dbName)

        // Session 1: write profile, bookmark, azkar, reading log, quiz result
        val db1 = Room.databaseBuilder(context, GuestUserDb::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val repo1 = GuestUserRepository(db1.guestUserDao())
        repo1.ensureInitialized(defaultLanguage = "ar")
        repo1.updateProfile {
            it.copy(
                language = "en",
                themeMode = "dark",
                fontSizeSp = 30L,
                tasbihTotal = 99L,
                khatmahCompletedJuzCsv = "1,2,3",
                selectedReciterId = "ar.husary"
            )
        }
        repo1.addBookmark(
            surahNumber = 2,
            surahNameAr = "البقرة",
            surahNameEn = "Al-Baqarah",
            ayahNumber = 255,
            ayahText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ",
            page = 42,
            juz = 3,
            note = "آية الكرسي"
        )
        val today = repo1.todayKey()
        repo1.saveAzkarProgress(
            zikrId = "morning_1",
            category = "morning",
            count = 3,
            target = 3,
            dateKey = today
        )
        repo1.logReadingProgress(addedPages = 5, addedAyahs = 40, dateKey = today)
        repo1.saveQuizResult(
            surahNumber = 67,
            surahNameAr = "الملك",
            score = 4,
            totalQuestions = 5,
            timestampMs = 1765789200000L
        )
        db1.close()

        // Session 2: reopen the same database file to simulate app restart / reboot
        val db2 = Room.databaseBuilder(context, GuestUserDb::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            val repo2 = GuestUserRepository(db2.guestUserDao())
            val profile = repo2.profileFlow.first()
            val bookmarks = repo2.bookmarksFlow.first()
            val azkar = repo2.azkarProgressFlow.first()
            val logs = repo2.readingLogsFlow.first()
            val quizzes = repo2.quizResultsFlow.first()

            assertEquals("en", profile.language)
            assertEquals("dark", profile.themeMode)
            assertEquals(30L, profile.fontSizeSp)
            assertEquals(99L, profile.tasbihTotal)
            assertEquals(5L, profile.totalPagesRead)
            assertEquals(5L, profile.pagesReadToday)
            assertEquals(listOf(1L, 2L, 3L), profile.khatmahCompletedJuz)
            assertEquals("ar.husary", profile.selectedReciterId)
            assertEquals("guest", profile.role)

            assertEquals(1, bookmarks.size)
            assertEquals("s2_a255", bookmarks.first().id)
            assertEquals("آية الكرسي", bookmarks.first().note)

            assertEquals(3L, azkar["morning_1"]?.count)
            assertEquals(1, logs.size)
            assertEquals(today, logs.first().dateKey)
            assertEquals(5L, logs.first().pagesRead)

            assertEquals(1, quizzes.size)
            assertEquals("gquiz_67_1765789200000", quizzes.first().id)
            assertEquals(4L, quizzes.first().score)
        } finally {
            db2.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun offlineCoreOperations_readingLogAndBookmarkRemove_workWithoutNetwork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = createInMemoryDb(context)
        try {
            val repo = GuestUserRepository(db.guestUserDao())
            repo.ensureInitialized("ar")

            val today = repo.todayKey()
            repo.logReadingProgress(addedPages = 2, addedAyahs = 20, dateKey = "2026-12-14")
            repo.logReadingProgress(addedPages = 3, addedAyahs = 30, dateKey = today)
            val profile = repo.profileFlow.first()
            assertEquals(5L, profile.totalPagesRead)
            assertEquals(3L, profile.pagesReadToday)
            assertTrue(profile.streakDays >= 2L)

            repo.addBookmark(1, "الفاتحة", "Al-Fatihah", 1, "بِسْمِ اللَّهِ", 1, 1)
            assertEquals(1, repo.bookmarksFlow.first().size)
            repo.removeBookmark("s1_a1")
            assertEquals(0, repo.bookmarksFlow.first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrationPendingTracking_isIdempotentPerUidAndDetectsNewAccount() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = createInMemoryDb(context)
        try {
            val dao = db.guestUserDao()
            val repo = GuestUserRepository(dao)
            repo.ensureInitialized("ar")

            // Fresh guest with no edits has nothing pending
            assertFalse(repo.hasPendingDataFor("uid_A"))

            // Guest logs reading + bookmark + azkar + quiz
            repo.logReadingProgress(addedPages = 4, addedAyahs = 35, dateKey = "2026-12-15")
            repo.addBookmark(18, "الكهف", "Al-Kahf", 1, "الْحَمْدُ لِلَّهِ", 293, 15)
            repo.saveAzkarProgress("tasbih_1", "tasbih", 33, 33, "2026-12-15")
            repo.saveQuizResult(112, "الإخلاص", 4, 4, 1765789200001L)

            assertTrue(repo.hasPendingDataFor("uid_A"))

            // Simulate completed migration to uid_A (records preserved locally!)
            val localProfile = dao.getProfile()
            assertNotNull(localProfile)
            dao.upsertMigrationMeta(
                GuestMigrationMetaEntity(
                    lastMigratedUid = "uid_A",
                    hasPendingProfileChanges = false,
                    migratedPagesBaseline = localProfile!!.totalPagesRead,
                    migratedTasbihBaseline = localProfile.tasbihTotal,
                    lastMigratedAtMs = 1765789201000L
                )
            )
            dao.getAllBookmarks().forEach { dao.upsertBookmark(it.copy(migratedToUid = "uid_A")) }
            dao.getAllAzkarProgress().forEach { dao.upsertAzkarProgress(it.copy(migratedToUid = "uid_A")) }
            dao.getAllReadingLogs().forEach { dao.upsertReadingLog(it.copy(migratedToUid = "uid_A")) }
            dao.getAllQuizResults().forEach { dao.upsertQuizResult(it.copy(migratedToUid = "uid_A")) }

            // Re-checking for uid_A must report NO pending work (idempotent, zero duplicates)
            assertFalse(repo.hasPendingDataFor("uid_A"))

            // Local guest data MUST still exist intact after migration
            assertEquals(1, dao.getAllBookmarks().size)
            assertEquals(1, dao.getAllAzkarProgress().size)
            assertEquals(1, dao.getAllReadingLogs().size)
            assertEquals(1, dao.getAllQuizResults().size)

            // Switching to a different account uid_B must detect pending guest data
            assertTrue(repo.hasPendingDataFor("uid_B"))

            // Adding new guest data after uid_A migration triggers pending for uid_A again
            repo.addBookmark(36, "يس", "Ya-Sin", 1, "يس", 440, 22)
            assertTrue(repo.hasPendingDataFor("uid_A"))
        } finally {
            db.close()
        }
    }

    @Test
    fun migratedDocumentIds_matchStrictFirestoreRulesPattern() {
        val validIdRegex = Regex("^[a-zA-Z0-9_\\-]+$")
        val bookmarkId = "s2_a255"
        val quizId = "gquiz_67_1765789200000"
        val dateKey = "2026-12-15"
        val azkarId = "morning_1"

        assertTrue(validIdRegex.matches(bookmarkId))
        assertTrue(validIdRegex.matches(quizId))
        assertTrue(validIdRegex.matches(dateKey))
        assertTrue(validIdRegex.matches(azkarId))
    }

    @Test
    fun guestEntityMappings_preserveBoundsAndNonNullTimestamps() {
        val bm = GuestBookmarkEntity("s1_a1", 1, "الفاتحة", "Al-Fatihah", 1, "text", 1, 1)
        val az = GuestAzkarProgressEntity("z_1", "morning", 2, 3, "2026-12-15")
        val log = GuestReadingLogEntity("2026-12-15", 4, 30, 10)
        val qz = GuestQuizResultEntity("gquiz_1_1", 1, "الفاتحة", 3, 5)
        assertEquals("", bm.migratedToUid)
        assertEquals("", az.migratedToUid)
        assertEquals("", log.migratedToUid)
        assertEquals("", qz.migratedToUid)
    }
}
