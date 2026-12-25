package com.example.data

import com.example.model.BookmarkDoc
import com.example.model.DailyDeedsState
import com.example.model.HifzReviewItem
import com.example.model.UserProfile
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.firstOrNull

data class BackupAyahBookmark(
    val surahNumber: Int = 1,
    val surahNameAr: String = "",
    val surahNameEn: String = "",
    val ayahNumber: Int = 1,
    val ayahText: String = "",
    val page: Int = 1,
    val juz: Int = 1,
    val note: String = ""
)

data class BackupHadithItem(
    val hadithId: String = "",
    val collectionAr: String = "",
    val titleAr: String = "",
    val note: String = ""
)

data class BackupAzkarFav(
    val zikrId: String = "",
    val categoryId: String = ""
)

data class BackupLibraryBookmark(
    val itemId: String = "",
    val sectionType: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val progressLabel: String = ""
)

data class BackupZakatItem(
    val id: String = "",
    val nisabStandard: String = "gold_85g",
    val nisabThreshold: Double = 0.0,
    val netWealth: Double = 0.0,
    val zakatDue: Double = 0.0,
    val currencyCode: String = "USD",
    val summaryNote: String = "",
    val isPaid: Boolean = false,
    val createdAtMs: Long = 0L
)

data class BackupSadaqahItem(
    val id: String = "",
    val amount: Double = 0.0,
    val currencyCode: String = "USD",
    val category: String = "",
    val note: String = "",
    val createdAtMs: Long = 0L
)

data class BackupTasmeeItem(
    val id: String = "",
    val surahNumber: Int = 1,
    val surahNameAr: String = "",
    val ayahStart: Int = 1,
    val ayahEnd: Int = 1,
    val accuracyPercent: Int = 0,
    val mistakeCount: Int = 0,
    val totalWords: Int = 0,
    val weakWordsCsv: String = "",
    val createdAtMs: Long = 0L
)

data class NoorBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMs: Long = System.currentTimeMillis(),
    val appName: String = "Noor Al-Hijrain",
    val language: String = "ar",
    val lastSurah: Int = 1,
    val lastAyah: Int = 1,
    val lastPage: Int = 1,
    val khatmahTargetDays: Int = 30,
    val khatmahCompletedJuz: List<Int> = emptyList(),
    val tasbihTotal: Long = 0L,
    val ayahBookmarks: List<BackupAyahBookmark> = emptyList(),
    val hadithBookmarks: List<BackupHadithItem> = emptyList(),
    val azkarFavorites: List<BackupAzkarFav> = emptyList(),
    val libraryBookmarks: List<BackupLibraryBookmark> = emptyList(),
    val hifzItems: List<HifzReviewItem> = emptyList(),
    val dailyDeedsState: DailyDeedsState = DailyDeedsState(),
    val zakatRecords: List<BackupZakatItem> = emptyList(),
    val sadaqahEntries: List<BackupSadaqahItem> = emptyList(),
    val tasmeeSessions: List<BackupTasmeeItem> = emptyList()
) {
    val totalItemsCount: Int
        get() = ayahBookmarks.size + hadithBookmarks.size + azkarFavorites.size +
            libraryBookmarks.size + hifzItems.size + zakatRecords.size +
            sadaqahEntries.size + tasmeeSessions.size + khatmahCompletedJuz.size
}

data class RestoreSummary(
    val addedAyahBookmarks: Int = 0,
    val addedHadithBookmarks: Int = 0,
    val addedAzkarFavorites: Int = 0,
    val addedLibraryBookmarks: Int = 0,
    val addedHifzItems: Int = 0,
    val addedZakatRecords: Int = 0,
    val mergedKhatmahJuzCount: Int = 0
)

/**
 * Versioned Backup & Non-Destructive Restore Manager.
 * Guarantees restoring a backup merges missing items and union-merges completed Juz
 * without ever wiping or overwriting existing user records.
 */
object BackupRestoreManager {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val payloadAdapter = moshi.adapter(NoorBackupPayload::class.java)

    fun encodePayload(payload: NoorBackupPayload): String = payloadAdapter.toJson(payload)

    fun decodePayload(rawJson: String): Result<NoorBackupPayload> = runCatching {
        val clean = rawJson.trim()
        require(clean.startsWith("{")) { "Invalid backup file format." }
        payloadAdapter.fromJson(clean) ?: throw IllegalArgumentException("Empty backup payload.")
    }

    suspend fun buildCurrentBackup(
        profile: UserProfile,
        bookmarks: List<BookmarkDoc>,
        encyclopediaRepo: EncyclopediaRepository,
        prefs: AppPreferencesStore
    ): NoorBackupPayload {
        val snap = encyclopediaRepo.getAllSnapshotData()
        val hifz = prefs.hifzItemsFlow.firstOrNull().orEmpty()
        val deeds = prefs.dailyDeedsStateFlow.firstOrNull() ?: DailyDeedsState()

        return NoorBackupPayload(
            schemaVersion = 1,
            exportedAtMs = System.currentTimeMillis(),
            language = profile.language,
            lastSurah = profile.lastSurah.toInt(),
            lastAyah = profile.lastAyah.toInt(),
            lastPage = profile.lastPage.toInt(),
            khatmahTargetDays = profile.khatmahTargetDays.toInt(),
            khatmahCompletedJuz = profile.khatmahCompletedJuz.map { it.toInt() }.distinct().sorted(),
            tasbihTotal = profile.tasbihTotal,
            ayahBookmarks = bookmarks.map {
                BackupAyahBookmark(
                    surahNumber = it.surahNumber.toInt(),
                    surahNameAr = it.surahNameAr,
                    surahNameEn = it.surahNameEn,
                    ayahNumber = it.ayahNumber.toInt(),
                    ayahText = it.ayahText,
                    page = it.page.toInt(),
                    juz = it.juz.toInt(),
                    note = it.note
                )
            },
            hadithBookmarks = snap.hadithBookmarks.map {
                BackupHadithItem(it.hadithId, it.collectionAr, it.titleAr, it.note)
            },
            azkarFavorites = snap.azkarFavorites.map {
                BackupAzkarFav(it.zikrId, it.categoryId)
            },
            libraryBookmarks = snap.libraryBookmarks.map {
                BackupLibraryBookmark(it.itemId, it.sectionType, it.titleAr, it.titleEn, it.progressLabel)
            },
            hifzItems = hifz,
            dailyDeedsState = deeds,
            zakatRecords = snap.zakatRecords.map {
                BackupZakatItem(
                    id = it.id,
                    nisabStandard = it.nisabStandard,
                    nisabThreshold = it.nisabThreshold,
                    netWealth = it.netWealth,
                    zakatDue = it.zakatDue,
                    currencyCode = it.currencyCode,
                    summaryNote = it.summaryNote,
                    isPaid = it.isPaid,
                    createdAtMs = it.createdAtMs
                )
            },
            sadaqahEntries = snap.sadaqahEntries.map {
                BackupSadaqahItem(it.id, it.amount, it.currencyCode, it.category, it.note, it.createdAtMs)
            },
            tasmeeSessions = snap.tasmeeSessions.map {
                BackupTasmeeItem(
                    id = it.id,
                    surahNumber = it.surahNumber,
                    surahNameAr = it.surahNameAr,
                    ayahStart = it.ayahStart,
                    ayahEnd = it.ayahEnd,
                    accuracyPercent = it.accuracyPercent,
                    mistakeCount = it.mistakeCount,
                    totalWords = it.totalWords,
                    weakWordsCsv = it.weakWordsCsv,
                    createdAtMs = it.createdAtMs
                )
            }
        )
    }

    suspend fun restoreNonDestructive(
        payload: NoorBackupPayload,
        currentBookmarks: List<BookmarkDoc>,
        currentProfile: UserProfile,
        encyclopediaRepo: EncyclopediaRepository,
        prefs: AppPreferencesStore,
        onMergeAyahBookmark: suspend (BackupAyahBookmark) -> Unit,
        onMergeProfileKhatmah: suspend (targetDays: Int, mergedJuz: List<Long>, mergedTasbih: Long) -> Unit
    ): RestoreSummary {
        // 1. Encyclopedia local entities (non-destructive)
        val beforeSnap = encyclopediaRepo.getAllSnapshotData()
        val incomingSnap = EncyclopediaSnapshot(
            hadithBookmarks = payload.hadithBookmarks.map {
                HadithBookmarkEntity(it.hadithId, it.collectionAr, it.titleAr, it.note)
            },
            azkarFavorites = payload.azkarFavorites.map {
                AzkarFavoriteEntity(it.zikrId, it.categoryId)
            },
            libraryBookmarks = payload.libraryBookmarks.map {
                LibraryBookmarkEntity(it.itemId, it.sectionType, it.titleAr, it.titleEn, it.progressLabel)
            },
            zakatRecords = payload.zakatRecords.map {
                ZakatRecordEntity(
                    id = it.id,
                    nisabStandard = it.nisabStandard,
                    nisabThreshold = it.nisabThreshold,
                    netWealth = it.netWealth,
                    zakatDue = it.zakatDue,
                    currencyCode = it.currencyCode,
                    summaryNote = it.summaryNote,
                    isPaid = it.isPaid,
                    createdAtMs = it.createdAtMs
                )
            },
            sadaqahEntries = payload.sadaqahEntries.map {
                SadaqahEntryEntity(it.id, it.amount, it.currencyCode, it.category, it.note, it.createdAtMs)
            },
            tasmeeSessions = payload.tasmeeSessions.map {
                TasmeeSessionEntity(
                    id = it.id,
                    surahNumber = it.surahNumber,
                    surahNameAr = it.surahNameAr,
                    ayahStart = it.ayahStart,
                    ayahEnd = it.ayahEnd,
                    accuracyPercent = it.accuracyPercent,
                    mistakeCount = it.mistakeCount,
                    totalWords = it.totalWords,
                    weakWordsCsv = it.weakWordsCsv,
                    createdAtMs = it.createdAtMs
                )
            }
        )
        encyclopediaRepo.mergeSnapshotNonDestructive(incomingSnap)
        val afterSnap = encyclopediaRepo.getAllSnapshotData()

        // 2. Quran ayah bookmarks (non-destructive: only add missing s{surah}_a{ayah})
        val existingBmKeys = currentBookmarks.map { "${it.surahNumber}_${it.ayahNumber}" }.toSet()
        var addedBm = 0
        payload.ayahBookmarks.forEach { bm ->
            val key = "${bm.surahNumber}_${bm.ayahNumber}"
            if (key !in existingBmKeys) {
                onMergeAyahBookmark(bm)
                addedBm++
            }
        }

        // 3. Hifz SM-2 items merge
        val existingHifz = prefs.hifzItemsFlow.firstOrNull().orEmpty()
        val existingHifzIds = existingHifz.map { it.id }.toSet()
        val newHifz = payload.hifzItems.filter { it.id !in existingHifzIds }
        if (newHifz.isNotEmpty()) {
            prefs.saveHifzItems(existingHifz + newHifz)
        }

        // 4. Union-merge Khatmah Juz & max Tasbih
        val mergedJuz = (currentProfile.khatmahCompletedJuz + payload.khatmahCompletedJuz.map { it.toLong() })
            .filter { it in 1L..30L }
            .distinct()
            .sorted()
        val targetDays = if (currentProfile.khatmahCompletedJuz.isEmpty() && payload.khatmahTargetDays in 1..365) {
            payload.khatmahTargetDays
        } else currentProfile.khatmahTargetDays.toInt()
        val maxTasbih = maxOf(currentProfile.tasbihTotal, payload.tasbihTotal)
        onMergeProfileKhatmah(targetDays, mergedJuz, maxTasbih)

        return RestoreSummary(
            addedAyahBookmarks = addedBm,
            addedHadithBookmarks = (afterSnap.hadithBookmarks.size - beforeSnap.hadithBookmarks.size).coerceAtLeast(0),
            addedAzkarFavorites = (afterSnap.azkarFavorites.size - beforeSnap.azkarFavorites.size).coerceAtLeast(0),
            addedLibraryBookmarks = (afterSnap.libraryBookmarks.size - beforeSnap.libraryBookmarks.size).coerceAtLeast(0),
            addedHifzItems = newHifz.size,
            addedZakatRecords = (afterSnap.zakatRecords.size - beforeSnap.zakatRecords.size).coerceAtLeast(0),
            mergedKhatmahJuzCount = mergedJuz.size
        )
    }
}
