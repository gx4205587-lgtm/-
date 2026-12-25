package com.example.data

import com.example.model.ArabicTextNormalizer
import com.example.model.AyahDetail
import com.example.model.MadinahMushafReference
import com.example.model.QuranIntegrityEngine
import com.example.model.QuranIntegrityReport
import com.example.model.SearchMatch
import com.example.model.SurahInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.UUID

data class LoadedQuranResult<T>(
    val data: T,
    val fromOfflineCache: Boolean = false
)

class QuranRepository(
    private val api: AlQuranApi = NetworkModule.alQuranApi,
    private val dao: QuranCacheDao
) {
    fun observeAyahNotes(): Flow<List<AyahNoteEntity>> = dao.observeAllAyahNotes()
    fun observeSourceMetas(): Flow<List<QuranSourceMetaEntity>> = dao.observeSourceMetas()
    fun observeAuditLogs(): Flow<List<QuranAuditLogEntity>> = dao.observeAuditLogs()

    suspend fun getCachedSurahCount(): Int = withContext(Dispatchers.IO) {
        val masterCount = runCatching { dao.getMasterAyahCount() }.getOrDefault(0)
        if (masterCount >= MadinahMushafReference.EXPECTED_TOTAL_AYAHS) {
            MadinahMushafReference.EXPECTED_SURAHS
        } else {
            dao.getCachedSurahCount()
        }
    }

    suspend fun getMasterAyahCount(): Int = withContext(Dispatchers.IO) {
        runCatching { dao.getMasterAyahCount() }.getOrDefault(0)
    }

    suspend fun getAllCachedAyahsLimited(limit: Int = 500): List<CachedAyahEntity> = withContext(Dispatchers.IO) {
        runCatching { dao.getAllCachedAyahsLimited(limit) }.getOrDefault(emptyList())
    }

    suspend fun getAllSurahs(): Result<LoadedQuranResult<List<SurahInfo>>> = withContext(Dispatchers.IO) {
        try {
            val cached = dao.getAllSurahs()
            if (cached.size == 114) {
                return@withContext Result.success(
                    LoadedQuranResult(
                        cached.map {
                            SurahInfo(
                                it.number, it.nameAr, it.nameEn,
                                it.englishTranslation, it.revelationType, it.numberOfAyahs
                            )
                        },
                        fromOfflineCache = false
                    )
                )
            }
            val resp = api.getAllSurahs()
            val mapped = resp.data.map {
                SurahInfo(
                    number = it.number,
                    nameAr = it.name,
                    nameEn = it.englishName,
                    englishTranslation = it.englishNameTranslation,
                    revelationType = it.revelationType,
                    numberOfAyahs = it.numberOfAyahs
                )
            }
            if (mapped.size == MadinahMushafReference.EXPECTED_SURAHS) {
                dao.insertSurahs(
                    mapped.map {
                        CachedSurahEntity(
                            it.number, it.nameAr, it.nameEn,
                            it.englishTranslation, it.revelationType, it.numberOfAyahs
                        )
                    }
                )
            }
            Result.success(LoadedQuranResult(mapped, fromOfflineCache = false))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val cached = dao.getAllSurahs()
            if (cached.isNotEmpty()) {
                Result.success(
                    LoadedQuranResult(
                        cached.map {
                            SurahInfo(
                                it.number, it.nameAr, it.nameEn,
                                it.englishTranslation, it.revelationType, it.numberOfAyahs
                            )
                        },
                        fromOfflineCache = true
                    )
                )
            } else {
                Result.failure(e)
            }
        }
    }

    /**
     * Loads a surah prioritizing:
     * 1) Verified offline master_ayahs + independent edition_ayahs
     * 2) Legacy cached_ayahs
     * 3) AlQuran.cloud multi-edition API (verified against Madinah Mushaf surah ayah count before saving)
     */
    suspend fun getSurahWithEditions(
        surahNumber: Int,
        tafsirEdition: String,
        translationEdition: String
    ): Result<LoadedQuranResult<List<AyahDetail>>> = withContext(Dispatchers.IO) {
        try {
            val master = dao.getMasterSurahAyahs(surahNumber)
            val expectedCount = MadinahMushafReference.SURAH_AYAH_COUNTS[surahNumber.coerceIn(1, 114)]
            if (master.size == expectedCount) {
                val gNums = master.map { it.globalNumber }
                val tafsirMap = dao.getEditionTexts(tafsirEdition, gNums).associate { it.globalNumber to it.text }
                val transMap = dao.getEditionTexts(translationEdition, gNums).associate { it.globalNumber to it.text }
                val legacyMap = if (tafsirMap.isEmpty() || transMap.isEmpty()) {
                    dao.getSurahAyahs(surahNumber, tafsirEdition, translationEdition)
                        .associateBy { it.globalNumber }
                } else emptyMap()

                val merged = master.map { m ->
                    AyahDetail(
                        globalNumber = m.globalNumber,
                        numberInSurah = m.numberInSurah,
                        surahNumber = m.surahNumber,
                        surahNameAr = m.surahNameAr,
                        surahNameEn = m.surahNameEn,
                        textUthmani = m.textUthmani,
                        tafsirText = tafsirMap[m.globalNumber] ?: legacyMap[m.globalNumber]?.tafsirText.orEmpty(),
                        translationText = transMap[m.globalNumber] ?: legacyMap[m.globalNumber]?.translationText.orEmpty(),
                        juz = m.juz,
                        hizbQuarter = m.hizbQuarter,
                        page = m.page,
                        hasSajda = m.hasSajda || MadinahMushafReference.isSajdaAyah(m.surahNumber, m.numberInSurah)
                    )
                }
                return@withContext Result.success(LoadedQuranResult(merged, fromOfflineCache = true))
            }

            val cached = dao.getSurahAyahs(surahNumber, tafsirEdition, translationEdition)
            if (cached.size == expectedCount) {
                return@withContext Result.success(
                    LoadedQuranResult(
                        cached.map {
                            AyahDetail(
                                globalNumber = it.globalNumber,
                                numberInSurah = it.numberInSurah,
                                surahNumber = it.surahNumber,
                                surahNameAr = it.surahNameAr,
                                surahNameEn = it.surahNameEn,
                                textUthmani = it.textUthmani,
                                tafsirText = it.tafsirText,
                                translationText = it.translationText,
                                juz = it.juz,
                                hizbQuarter = it.hizbQuarter,
                                page = it.page,
                                hasSajda = MadinahMushafReference.isSajdaAyah(it.surahNumber, it.numberInSurah)
                            )
                        },
                        fromOfflineCache = true
                    )
                )
            }

            val editions = "quran-uthmani,$tafsirEdition,$translationEdition"
            val resp = api.getSurahEditions(surahNumber, editions)
            val uthmani = resp.data.getOrNull(0)
            val tafsir = resp.data.getOrNull(1)
            val translation = resp.data.getOrNull(2)

            if (uthmani == null || uthmani.ayahs.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Empty Quran response"))
            }

            val details = uthmani.ayahs.mapIndexed { idx, a ->
                AyahDetail(
                    globalNumber = a.number,
                    numberInSurah = a.numberInSurah,
                    surahNumber = surahNumber,
                    surahNameAr = uthmani.name,
                    surahNameEn = uthmani.englishName,
                    textUthmani = a.text,
                    tafsirText = tafsir?.ayahs?.getOrNull(idx)?.text.orEmpty(),
                    translationText = translation?.ayahs?.getOrNull(idx)?.text.orEmpty(),
                    juz = a.juz,
                    hizbQuarter = a.hizbQuarter,
                    page = a.page,
                    hasSajda = MadinahMushafReference.isSajdaAyah(surahNumber, a.numberInSurah)
                )
            }

            // Strict integrity guard before persisting Quran text
            if (QuranIntegrityEngine.verifySingleSurah(surahNumber, details)) {
                dao.insertAyahs(
                    details.map {
                        CachedAyahEntity(
                            surahNumber = it.surahNumber,
                            numberInSurah = it.numberInSurah,
                            tafsirEdition = tafsirEdition,
                            translationEdition = translationEdition,
                            globalNumber = it.globalNumber,
                            surahNameAr = it.surahNameAr,
                            surahNameEn = it.surahNameEn,
                            textUthmani = it.textUthmani,
                            tafsirText = it.tafsirText,
                            translationText = it.translationText,
                            juz = it.juz,
                            hizbQuarter = it.hizbQuarter,
                            page = it.page
                        )
                    }
                )
            }
            Result.success(LoadedQuranResult(details, fromOfflineCache = false))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val master = dao.getMasterSurahAyahs(surahNumber)
            if (master.isNotEmpty()) {
                return@withContext Result.success(
                    LoadedQuranResult(
                        master.map { m ->
                            AyahDetail(
                                globalNumber = m.globalNumber,
                                numberInSurah = m.numberInSurah,
                                surahNumber = m.surahNumber,
                                surahNameAr = m.surahNameAr,
                                surahNameEn = m.surahNameEn,
                                textUthmani = m.textUthmani,
                                tafsirText = dao.getEditionTextForAyah(tafsirEdition, m.globalNumber)?.text.orEmpty(),
                                translationText = dao.getEditionTextForAyah(translationEdition, m.globalNumber)?.text.orEmpty(),
                                juz = m.juz,
                                hizbQuarter = m.hizbQuarter,
                                page = m.page,
                                hasSajda = m.hasSajda
                            )
                        },
                        fromOfflineCache = true
                    )
                )
            }
            val cached = dao.getSurahAyahs(surahNumber, tafsirEdition, translationEdition)
            if (cached.isNotEmpty()) {
                Result.success(
                    LoadedQuranResult(
                        cached.map {
                            AyahDetail(
                                globalNumber = it.globalNumber,
                                numberInSurah = it.numberInSurah,
                                surahNumber = it.surahNumber,
                                surahNameAr = it.surahNameAr,
                                surahNameEn = it.surahNameEn,
                                textUthmani = it.textUthmani,
                                tafsirText = it.tafsirText,
                                translationText = it.translationText,
                                juz = it.juz,
                                hizbQuarter = it.hizbQuarter,
                                page = it.page,
                                hasSajda = MadinahMushafReference.isSajdaAyah(it.surahNumber, it.numberInSurah)
                            )
                        },
                        fromOfflineCache = true
                    )
                )
            } else {
                Result.failure(e)
            }
        }
    }

    /**
     * Fetches a single Madinah Mushaf page (1..604) with instant offline master_ayahs lookup.
     */
    suspend fun getMushafPage(page: Int): Result<List<AyahDetail>> = withContext(Dispatchers.IO) {
        val safePage = page.coerceIn(1, MadinahMushafReference.EXPECTED_PAGES)
        try {
            val master = dao.getMasterPageAyahs(safePage)
            if (master.isNotEmpty()) {
                return@withContext Result.success(
                    master.map { m ->
                        AyahDetail(
                            globalNumber = m.globalNumber,
                            numberInSurah = m.numberInSurah,
                            surahNumber = m.surahNumber,
                            surahNameAr = m.surahNameAr,
                            surahNameEn = m.surahNameEn,
                            textUthmani = m.textUthmani,
                            tafsirText = "",
                            translationText = "",
                            juz = m.juz,
                            hizbQuarter = m.hizbQuarter,
                            page = m.page,
                            hasSajda = m.hasSajda || MadinahMushafReference.isSajdaAyah(m.surahNumber, m.numberInSurah)
                        )
                    }
                )
            }
            val resp = api.getMushafPage(safePage)
            val ayahs = resp.data?.ayahs.orEmpty().map { a ->
                val sn = a.surah?.number ?: 1
                AyahDetail(
                    globalNumber = a.number,
                    numberInSurah = a.numberInSurah,
                    surahNumber = sn,
                    surahNameAr = a.surah?.name.orEmpty(),
                    surahNameEn = a.surah?.englishName.orEmpty(),
                    textUthmani = a.text,
                    tafsirText = "",
                    translationText = "",
                    juz = a.juz,
                    hizbQuarter = a.hizbQuarter,
                    page = a.page,
                    hasSajda = MadinahMushafReference.isSajdaAyah(sn, a.numberInSurah)
                )
            }
            Result.success(ayahs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fallback = dao.getCachedAyahsByPage(safePage)
            if (fallback.isNotEmpty()) {
                Result.success(
                    fallback.map { a ->
                        AyahDetail(
                            globalNumber = a.globalNumber,
                            numberInSurah = a.numberInSurah,
                            surahNumber = a.surahNumber,
                            surahNameAr = a.surahNameAr,
                            surahNameEn = a.surahNameEn,
                            textUthmani = a.textUthmani,
                            tafsirText = a.tafsirText,
                            translationText = a.translationText,
                            juz = a.juz,
                            hizbQuarter = a.hizbQuarter,
                            page = a.page,
                            hasSajda = MadinahMushafReference.isSajdaAyah(a.surahNumber, a.numberInSurah)
                        )
                    }
                )
            } else {
                Result.failure(e)
            }
        }
    }

    /**
     * Loads verified tafsir/translation text for a single ayah (used in Page View ayah sheet).
     */
    suspend fun getAyahCommentary(
        globalNumber: Int,
        surahNumber: Int,
        numberInSurah: Int,
        tafsirEdition: String,
        translationEdition: String
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val localTafsir = dao.getEditionTextForAyah(tafsirEdition, globalNumber)?.text.orEmpty()
        val localTrans = dao.getEditionTextForAyah(translationEdition, globalNumber)?.text.orEmpty()
        if (localTafsir.isNotBlank() && localTrans.isNotBlank()) return@withContext localTafsir to localTrans

        val legacy = dao.getSurahAyahs(surahNumber, tafsirEdition, translationEdition)
            .firstOrNull { it.numberInSurah == numberInSurah }
        if (legacy != null && (legacy.tafsirText.isNotBlank() || legacy.translationText.isNotBlank())) {
            return@withContext (localTafsir.ifBlank { legacy.tafsirText }) to (localTrans.ifBlank { legacy.translationText })
        }

        // Fetch online safely when not cached locally
        runCatching {
            val resp = api.getSurahEditions(surahNumber, "$tafsirEdition,$translationEdition")
            val tText = resp.data.getOrNull(0)?.ayahs?.firstOrNull { it.numberInSurah == numberInSurah }?.text.orEmpty()
            val trText = resp.data.getOrNull(1)?.ayahs?.firstOrNull { it.numberInSurah == numberInSurah }?.text.orEmpty()
            localTafsir.ifBlank { tText } to localTrans.ifBlank { trText }
        }.getOrDefault(localTafsir to localTrans)
    }

    /**
     * Downloads the ENTIRE verified Uthmani Quran (114 surahs / 6236 ayahs) for 100% offline reading.
     * Refuses to commit if ANY surah/ayah fails Madinah Mushaf integrity validation!
     */
    suspend fun downloadFullOfflineQuran(
        reviewerName: String = "Automated Verifier",
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): Result<QuranIntegrityReport> = withContext(Dispatchers.IO) {
        try {
            onProgress(0.15f, "جاري الاتصال بالمصدر المعتمد (AlQuran.cloud / Tanzil)...")
            val resp = api.getFullQuranEdition(MadinahMushafReference.SOURCE_EDITION_ID)
            val data = resp.data ?: return@withContext Result.failure(IllegalStateException("Empty full Quran response"))
            onProgress(0.45f, "تم تنزيل البيانات — جاري التحقق من سلامة 114 سورة و6236 آية...")

            val surahEntities = mutableListOf<CachedSurahEntity>()
            val ayahDetails = mutableListOf<AyahDetail>()
            data.surahs.forEach { s ->
                surahEntities.add(
                    CachedSurahEntity(
                        number = s.number,
                        nameAr = s.name,
                        nameEn = s.englishName,
                        englishTranslation = s.englishNameTranslation,
                        revelationType = s.revelationType,
                        numberOfAyahs = s.ayahs.size
                    )
                )
                s.ayahs.forEach { a ->
                    ayahDetails.add(
                        AyahDetail(
                            globalNumber = a.number,
                            numberInSurah = a.numberInSurah,
                            surahNumber = s.number,
                            surahNameAr = s.name,
                            surahNameEn = s.englishName,
                            textUthmani = a.text,
                            tafsirText = "",
                            translationText = "",
                            juz = a.juz,
                            hizbQuarter = a.hizbQuarter,
                            page = a.page,
                            hasSajda = MadinahMushafReference.isSajdaAyah(s.number, a.numberInSurah)
                        )
                    )
                }
            }

            val report = QuranIntegrityEngine.verifyFullQuran(ayahDetails)
            if (!report.verified) {
                dao.insertAuditLog(
                    QuranAuditLogEntity(
                        id = UUID.randomUUID().toString(),
                        action = "FULL_QURAN_REJECTED",
                        editionId = MadinahMushafReference.SOURCE_EDITION_ID,
                        details = report.summaryAr,
                        checksum = report.sha256Checksum,
                        reviewer = reviewerName,
                        status = "rejected"
                    )
                )
                return@withContext Result.failure(IllegalStateException(report.summaryAr))
            }

            onProgress(0.75f, "تمت مطابقة البصمة الرقمية — جاري الحفظ المحلي دون إنترنت...")
            val entities = ayahDetails.map {
                MasterAyahEntity(
                    globalNumber = it.globalNumber,
                    surahNumber = it.surahNumber,
                    numberInSurah = it.numberInSurah,
                    surahNameAr = it.surahNameAr,
                    surahNameEn = it.surahNameEn,
                    textUthmani = it.textUthmani,
                    juz = it.juz,
                    hizbQuarter = it.hizbQuarter,
                    page = it.page,
                    hasSajda = it.hasSajda
                )
            }
            dao.insertSurahs(surahEntities)
            dao.clearMasterAyahs()
            entities.chunked(500).forEach { chunk -> dao.insertMasterAyahs(chunk) }

            val approxBytes = entities.sumOf { it.textUthmani.toByteArray(Charsets.UTF_8).size.toLong() + 48L }
            dao.upsertSourceMeta(
                QuranSourceMetaEntity(
                    editionId = MadinahMushafReference.SOURCE_EDITION_ID,
                    kind = "text",
                    nameAr = MadinahMushafReference.SOURCE_NAME_AR,
                    nameEn = MadinahMushafReference.SOURCE_NAME_EN,
                    sourceUrl = MadinahMushafReference.SOURCE_URL,
                    version = "1.0-madinah",
                    sha256 = report.sha256Checksum,
                    surahCount = report.surahCount,
                    ayahCount = report.ayahCount,
                    verified = true,
                    sizeBytes = approxBytes,
                    downloadedAtMs = System.currentTimeMillis(),
                    approvedBy = reviewerName,
                    reviewNotes = "Validated 114/114 Surahs and 6236/6236 Ayahs with SHA-256 fingerprint."
                )
            )
            dao.insertAuditLog(
                QuranAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = "FULL_QURAN_VERIFIED_IMPORT",
                    editionId = MadinahMushafReference.SOURCE_EDITION_ID,
                    details = report.summaryAr,
                    checksum = report.sha256Checksum,
                    reviewer = reviewerName,
                    status = "approved"
                )
            )
            onProgress(1f, report.summaryAr)
            Result.success(report)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Downloads an entire Tafsir or Translation edition independently for offline use.
     */
    suspend fun downloadEditionOffline(
        editionId: String,
        kind: String, // "tafsir" | "translation"
        nameAr: String,
        nameEn: String,
        sourceUrl: String,
        reviewerName: String = "Automated Verifier",
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): Result<QuranSourceMetaEntity> = withContext(Dispatchers.IO) {
        try {
            onProgress(0.2f, "جاري تنزيل $nameAr...")
            val resp = api.getFullQuranEdition(editionId)
            val data = resp.data ?: return@withContext Result.failure(IllegalStateException("Empty edition response"))
            val rows = mutableListOf<EditionAyahEntity>()
            val checksumEntries = mutableListOf<Triple<Int, Int, String>>()
            data.surahs.forEach { s ->
                s.ayahs.forEach { a ->
                    rows.add(EditionAyahEntity(editionId = editionId, globalNumber = a.number, text = a.text))
                    checksumEntries.add(Triple(s.number, a.numberInSurah, a.text))
                }
            }
            if (rows.size < 6000) {
                return@withContext Result.failure(IllegalStateException("Incomplete edition (${rows.size} ayahs)"))
            }
            onProgress(0.7f, "جاري التحقق والحفظ المحلي (${rows.size} آية)...")
            dao.deleteEditionAyahs(editionId)
            rows.chunked(500).forEach { dao.insertEditionAyahs(it) }
            val sha = QuranIntegrityEngine.computeSha256FromStrings(checksumEntries)
            val bytes = rows.sumOf { it.text.toByteArray(Charsets.UTF_8).size.toLong() + 16L }
            val meta = QuranSourceMetaEntity(
                editionId = editionId,
                kind = kind,
                nameAr = nameAr,
                nameEn = nameEn,
                sourceUrl = sourceUrl.ifBlank { "https://api.alquran.cloud/v1/quran/$editionId" },
                version = "1.0",
                sha256 = sha,
                surahCount = data.surahs.size,
                ayahCount = rows.size,
                verified = data.surahs.size == MadinahMushafReference.EXPECTED_SURAHS &&
                    rows.size == MadinahMushafReference.EXPECTED_TOTAL_AYAHS,
                sizeBytes = bytes,
                downloadedAtMs = System.currentTimeMillis(),
                approvedBy = reviewerName,
                reviewNotes = "Downloaded & checksummed for offline use."
            )
            dao.upsertSourceMeta(meta)
            dao.insertAuditLog(
                QuranAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = "EDITION_DOWNLOADED",
                    editionId = editionId,
                    details = "$nameAr (${rows.size} آية)",
                    checksum = sha,
                    reviewer = reviewerName,
                    status = if (meta.verified) "approved" else "pending"
                )
            )
            onProgress(1f, "اكتمل تنزيل $nameAr")
            Result.success(meta)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteOfflineEdition(editionId: String, reviewerName: String = "User") = withContext(Dispatchers.IO) {
        if (editionId == MadinahMushafReference.SOURCE_EDITION_ID) {
            dao.clearMasterAyahs()
        } else {
            dao.deleteEditionAyahs(editionId)
        }
        dao.deleteSourceMeta(editionId)
        dao.insertAuditLog(
            QuranAuditLogEntity(
                id = UUID.randomUUID().toString(),
                action = "EDITION_REMOVED",
                editionId = editionId,
                details = "Removed local offline cache",
                checksum = "",
                reviewer = reviewerName,
                status = "verified"
            )
        )
    }

    suspend fun runLocalIntegrityAudit(reviewerName: String = "Admin Audit"): QuranIntegrityReport = withContext(Dispatchers.IO) {
        val allMaster = dao.getAllMasterAyahs()
        val ayahs = allMaster.map {
            AyahDetail(
                globalNumber = it.globalNumber,
                numberInSurah = it.numberInSurah,
                surahNumber = it.surahNumber,
                surahNameAr = it.surahNameAr,
                surahNameEn = it.surahNameEn,
                textUthmani = it.textUthmani,
                tafsirText = "",
                translationText = "",
                juz = it.juz,
                hizbQuarter = it.hizbQuarter,
                page = it.page,
                hasSajda = it.hasSajda
            )
        }
        val report = QuranIntegrityEngine.verifyFullQuran(ayahs)
        dao.insertAuditLog(
            QuranAuditLogEntity(
                id = UUID.randomUUID().toString(),
                action = "INTEGRITY_AUDIT_RUN",
                editionId = MadinahMushafReference.SOURCE_EDITION_ID,
                details = report.summaryAr,
                checksum = report.sha256Checksum,
                reviewer = reviewerName,
                status = if (report.verified) "verified" else "pending"
            )
        )
        report
    }

    suspend fun logAuditEvent(action: String, editionId: String, details: String, checksum: String, reviewer: String, status: String) =
        withContext(Dispatchers.IO) {
            dao.insertAuditLog(
                QuranAuditLogEntity(
                    id = UUID.randomUUID().toString(),
                    action = action,
                    editionId = editionId,
                    details = details,
                    checksum = checksum,
                    reviewer = reviewer,
                    status = status
                )
            )
        }

    // --- Personal Ayah Notes / Favorites / Needs Review ---
    suspend fun saveAyahNote(
        ayah: AyahDetail,
        noteText: String,
        isFavorite: Boolean,
        needsReview: Boolean
    ) = withContext(Dispatchers.IO) {
        val cleanNote = noteText.trim()
        if (cleanNote.isEmpty() && !isFavorite && !needsReview) {
            dao.deleteAyahNote(ayah.surahNumber, ayah.numberInSurah)
        } else {
            dao.upsertAyahNote(
                AyahNoteEntity(
                    surahNumber = ayah.surahNumber,
                    numberInSurah = ayah.numberInSurah,
                    surahNameAr = ayah.surahNameAr,
                    surahNameEn = ayah.surahNameEn,
                    ayahText = ayah.textUthmani,
                    page = ayah.page,
                    juz = ayah.juz,
                    noteText = cleanNote,
                    isFavorite = isFavorite,
                    needsReview = needsReview,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun toggleAyahFavorite(ayah: AyahDetail) = withContext(Dispatchers.IO) {
        val existing = dao.getAyahNote(ayah.surahNumber, ayah.numberInSurah)
        val nextFav = !(existing?.isFavorite ?: false)
        saveAyahNote(ayah, existing?.noteText.orEmpty(), nextFav, existing?.needsReview ?: false)
    }

    suspend fun toggleAyahNeedsReview(ayah: AyahDetail) = withContext(Dispatchers.IO) {
        val existing = dao.getAyahNote(ayah.surahNumber, ayah.numberInSurah)
        val nextRev = !(existing?.needsReview ?: false)
        saveAyahNote(ayah, existing?.noteText.orEmpty(), existing?.isFavorite ?: false, nextRev)
    }

    suspend fun getJuzStartSurahAndPage(juz: Int): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        val safeJuz = juz.coerceIn(1, MadinahMushafReference.EXPECTED_JUZ)
        val masterFirst = dao.getMasterJuzStart(safeJuz)
        if (masterFirst != null) {
            return@withContext Result.success(masterFirst.surahNumber to masterFirst.page)
        }
        try {
            val resp = api.getJuz(safeJuz)
            val first = resp.data?.ayahs?.firstOrNull()
            val page = first?.page ?: MadinahMushafReference.startPageForJuz(safeJuz)
            Result.success((first?.surah?.number ?: 1) to page)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Instant verified Madinah Mushaf offline fallback
            Result.success(1 to MadinahMushafReference.startPageForJuz(safeJuz))
        }
    }

    suspend fun getDailyAyah(): Result<AyahDetail> = withContext(Dispatchers.IO) {
        try {
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val dailyRefs = listOf(
                "2:286", "3:139", "13:28", "94:5", "94:6", "2:152", "3:159",
                "16:97", "29:69", "39:53", "65:3", "2:255", "24:35", "55:13",
                "14:7", "20:114", "17:82", "10:57", "41:34", "49:13"
            )
            val ref = dailyRefs[dayOfYear % dailyRefs.size]
            val parts = ref.split(":")
            val sNum = parts[0].toInt()
            val aNum = parts[1].toInt()
            val local = dao.getMasterSurahAyahs(sNum).firstOrNull { it.numberInSurah == aNum }
            if (local != null) {
                return@withContext Result.success(
                    AyahDetail(
                        globalNumber = local.globalNumber,
                        numberInSurah = local.numberInSurah,
                        surahNumber = local.surahNumber,
                        surahNameAr = local.surahNameAr,
                        surahNameEn = local.surahNameEn,
                        textUthmani = local.textUthmani,
                        tafsirText = "",
                        translationText = "",
                        juz = local.juz,
                        hizbQuarter = local.hizbQuarter,
                        page = local.page,
                        hasSajda = local.hasSajda
                    )
                )
            }
            val resp = api.getAyah(ref)
            val a = resp.data ?: return@withContext Result.failure(IllegalStateException("Daily ayah missing"))
            Result.success(
                AyahDetail(
                    globalNumber = a.number,
                    numberInSurah = a.numberInSurah,
                    surahNumber = a.surah?.number ?: 1,
                    surahNameAr = a.surah?.name.orEmpty(),
                    surahNameEn = a.surah?.englishName.orEmpty(),
                    textUthmani = a.text,
                    tafsirText = "",
                    translationText = "",
                    juz = a.juz,
                    hizbQuarter = a.hizbQuarter,
                    page = a.page
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Searches locally across ALL downloaded master_ayahs (6236 when offline pack is installed)
     * with Arabic diacritics normalization, then falls back to cached_ayahs.
     */
    suspend fun searchLocalMasterQuran(keyword: String, limit: Int = 60): List<SearchMatch> = withContext(Dispatchers.IO) {
        val norm = ArabicTextNormalizer.normalize(keyword)
        if (norm.length < 2) return@withContext emptyList()
        val master = dao.getAllMasterAyahs()
        if (master.isNotEmpty()) {
            return@withContext master.asSequence()
                .filter { ArabicTextNormalizer.normalize(it.textUthmani).contains(norm) }
                .take(limit)
                .map { SearchMatch(it.globalNumber, it.numberInSurah, it.surahNumber, it.surahNameAr, it.surahNameEn, it.textUthmani) }
                .toList()
        }
        dao.getAllCachedAyahsLimited(1200).asSequence()
            .filter {
                ArabicTextNormalizer.normalize(it.textUthmani).contains(norm) ||
                    it.translationText.contains(keyword.trim(), ignoreCase = true)
            }
            .take(limit)
            .map { SearchMatch(it.globalNumber, it.numberInSurah, it.surahNumber, it.surahNameAr, it.surahNameEn, it.textUthmani) }
            .toList()
    }

    suspend fun searchQuran(keyword: String): Result<List<SearchMatch>> = withContext(Dispatchers.IO) {
        try {
            val q = keyword.trim()
            if (q.length < 2) return@withContext Result.success(emptyList())
            val localMaster = searchLocalMasterQuran(q, limit = 60)
            if (dao.getMasterAyahCount() >= MadinahMushafReference.EXPECTED_TOTAL_AYAHS && localMaster.isNotEmpty()) {
                return@withContext Result.success(localMaster)
            }
            val resp = api.searchQuran(q)
            val matches = resp.data?.matches.orEmpty().take(50).map { m ->
                SearchMatch(
                    globalNumber = m.number,
                    numberInSurah = m.numberInSurah,
                    surahNumber = m.surah?.number ?: 1,
                    surahNameAr = m.surah?.name.orEmpty(),
                    surahNameEn = m.surah?.englishName.orEmpty(),
                    text = m.text
                )
            }
            Result.success(if (matches.isNotEmpty()) matches else localMaster)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val local = searchLocalMasterQuran(keyword, limit = 60)
            if (local.isNotEmpty()) Result.success(local) else Result.failure(e)
        }
    }

    suspend fun getAllMasterAyahsForSearch(): List<MasterAyahEntity> = withContext(Dispatchers.IO) {
        runCatching { dao.getAllMasterAyahs() }.getOrDefault(emptyList())
    }

    suspend fun getEditionTextsMap(editionId: String): Map<Int, String> = withContext(Dispatchers.IO) {
        runCatching { dao.getAllEditionTexts(editionId).associate { it.globalNumber to it.text } }
            .getOrDefault(emptyMap())
    }
}
