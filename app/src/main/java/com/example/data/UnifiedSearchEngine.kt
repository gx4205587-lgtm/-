package com.example.data

import com.example.model.ArabicTextNormalizer
import com.example.model.HadithEncyclopediaData
import com.example.model.IslamicLibraryData
import com.example.model.AzkarData

enum class SearchHitKind(val key: String, val labelAr: String, val labelEn: String) {
    ALL("all", "الكل", "All"),
    QURAN("quran", "القرآن الكريم", "Quran"),
    TAFSIR("tafsir", "التفسير", "Tafsir"),
    HADITH("hadith", "الحديث النبوي", "Hadith"),
    LIBRARY("library", "المكتبة والسيرة", "Library & Seerah"),
    AZKAR("azkar", "الأذكار", "Azkar")
}

data class UnifiedSearchHit(
    val id: String,
    val kind: SearchHitKind,
    val titleAr: String,
    val titleEn: String,
    val snippet: String,
    val reference: String,
    val surahNumber: Int = 0,
    val ayahNumber: Int = 0,
    val targetItemId: String = ""
)

/**
 * Unified offline/cached search engine across Quran Ayahs, downloaded Tafsir editions,
 * Hadith Encyclopedia, Islamic Library (Asma Allah, Seerah, Prophets, Books), and Azkar.
 */
object UnifiedSearchEngine {

    fun search(
        query: String,
        scope: SearchHitKind = SearchHitKind.ALL,
        quranAyahs: List<MasterAyahEntity> = emptyList(),
        cachedAyahs: List<CachedAyahEntity> = emptyList(),
        tafsirTextsByGlobal: Map<Int, String> = emptyMap(),
        limitPerKind: Int = 25
    ): List<UnifiedSearchHit> {
        val normQuery = ArabicTextNormalizer.normalize(query)
        if (normQuery.length < 2) return emptyList()
        val terms = normQuery.split(" ").filter { it.length >= 2 }
        if (terms.isEmpty()) return emptyList()

        val hits = mutableListOf<UnifiedSearchHit>()

        // 1. Quran Ayahs (prefer master_ayahs, fall back to cached_ayahs)
        if (scope == SearchHitKind.ALL || scope == SearchHitKind.QURAN) {
            var qCount = 0
            if (quranAyahs.isNotEmpty()) {
                for (a in quranAyahs) {
                    val norm = ArabicTextNormalizer.normalize(a.textUthmani)
                    if (matchesTerms(norm, normQuery, terms)) {
                        hits.add(
                            UnifiedSearchHit(
                                id = "q_${a.surahNumber}_${a.numberInSurah}",
                                kind = SearchHitKind.QURAN,
                                titleAr = "${a.surahNameAr} — آية ${a.numberInSurah}",
                                titleEn = "${a.surahNameEn} (${a.surahNumber}:${a.numberInSurah})",
                                snippet = a.textUthmani,
                                reference = "${a.surahNumber}:${a.numberInSurah}",
                                surahNumber = a.surahNumber,
                                ayahNumber = a.numberInSurah
                            )
                        )
                        qCount++
                        if (qCount >= limitPerKind) break
                    }
                }
            } else if (cachedAyahs.isNotEmpty()) {
                val seen = hashSetOf<String>()
                for (a in cachedAyahs) {
                    val key = "${a.surahNumber}:${a.numberInSurah}"
                    if (!seen.add(key)) continue
                    val norm = ArabicTextNormalizer.normalize(a.textUthmani)
                    if (matchesTerms(norm, normQuery, terms)) {
                        hits.add(
                            UnifiedSearchHit(
                                id = "qc_${a.surahNumber}_${a.numberInSurah}",
                                kind = SearchHitKind.QURAN,
                                titleAr = "${a.surahNameAr} — آية ${a.numberInSurah}",
                                titleEn = "${a.surahNameEn} ($key)",
                                snippet = a.textUthmani,
                                reference = key,
                                surahNumber = a.surahNumber,
                                ayahNumber = a.numberInSurah
                            )
                        )
                        qCount++
                        if (qCount >= limitPerKind) break
                    }
                }
            }
        }

        // 2. Tafsir search
        if (scope == SearchHitKind.ALL || scope == SearchHitKind.TAFSIR) {
            var tCount = 0
            if (tafsirTextsByGlobal.isNotEmpty() && quranAyahs.isNotEmpty()) {
                val masterByGlobal = quranAyahs.associateBy { it.globalNumber }
                for ((globalNum, tafsirText) in tafsirTextsByGlobal) {
                    val norm = ArabicTextNormalizer.normalize(tafsirText)
                    if (matchesTerms(norm, normQuery, terms)) {
                        val meta = masterByGlobal[globalNum]
                        hits.add(
                            UnifiedSearchHit(
                                id = "t_$globalNum",
                                kind = SearchHitKind.TAFSIR,
                                titleAr = if (meta != null) "تفسير ${meta.surahNameAr} (${meta.numberInSurah})" else "تفسير آية #$globalNum",
                                titleEn = if (meta != null) "Tafsir ${meta.surahNameEn} (${meta.surahNumber}:${meta.numberInSurah})" else "Tafsir #$globalNum",
                                snippet = tafsirText.take(180),
                                reference = if (meta != null) "${meta.surahNumber}:${meta.numberInSurah}" else "#$globalNum",
                                surahNumber = meta?.surahNumber ?: 0,
                                ayahNumber = meta?.numberInSurah ?: 0
                            )
                        )
                        tCount++
                        if (tCount >= limitPerKind) break
                    }
                }
            } else if (cachedAyahs.isNotEmpty()) {
                val seen = hashSetOf<String>()
                for (a in cachedAyahs) {
                    if (a.tafsirText.isBlank()) continue
                    val key = "${a.surahNumber}:${a.numberInSurah}"
                    if (!seen.add(key)) continue
                    val norm = ArabicTextNormalizer.normalize(a.tafsirText)
                    if (matchesTerms(norm, normQuery, terms)) {
                        hits.add(
                            UnifiedSearchHit(
                                id = "tc_${a.surahNumber}_${a.numberInSurah}",
                                kind = SearchHitKind.TAFSIR,
                                titleAr = "تفسير ${a.surahNameAr} (${a.numberInSurah})",
                                titleEn = "Tafsir ${a.surahNameEn} ($key)",
                                snippet = a.tafsirText.take(180),
                                reference = key,
                                surahNumber = a.surahNumber,
                                ayahNumber = a.numberInSurah
                            )
                        )
                        tCount++
                        if (tCount >= limitPerKind) break
                    }
                }
            }
        }

        // 3. Hadith Encyclopedia
        if (scope == SearchHitKind.ALL || scope == SearchHitKind.HADITH) {
            var hCount = 0
            for (h in HadithEncyclopediaData.allHadiths) {
                val searchable = ArabicTextNormalizer.normalize(
                    "${h.arabicText} ${h.englishText} ${h.narratorAr} ${h.narratorEn} ${h.takhrijAr} ${h.bookChapterAr} ${h.briefBenefitAr}"
                )
                if (matchesTerms(searchable, normQuery, terms)) {
                    hits.add(
                        UnifiedSearchHit(
                            id = "h_${h.id}",
                            kind = SearchHitKind.HADITH,
                            titleAr = "${h.collection.nameAr} (${h.hadithNumber})",
                            titleEn = "${h.collection.nameEn} (#${h.hadithNumber})",
                            snippet = h.arabicText.take(170),
                            reference = "${h.grade.labelAr} • ${h.takhrijAr}",
                            targetItemId = h.id
                        )
                    )
                    hCount++
                    if (hCount >= limitPerKind) break
                }
            }
        }

        // 4. Islamic Library (Asma Allah, Seerah, Prophets, Books)
        if (scope == SearchHitKind.ALL || scope == SearchHitKind.LIBRARY) {
            var lCount = 0
            for (name in IslamicLibraryData.asmaAlHusna) {
                val s = ArabicTextNormalizer.normalize("${name.arabicName} ${name.transliteration} ${name.meaningAr} ${name.meaningEn}")
                if (matchesTerms(s, normQuery, terms)) {
                    hits.add(
                        UnifiedSearchHit(
                            id = "asma_${name.number}",
                            kind = SearchHitKind.LIBRARY,
                            titleAr = "اسم الله: ${name.arabicName}",
                            titleEn = "Name of Allah: ${name.transliteration}",
                            snippet = "${name.meaningAr} — ${name.evidenceRef}",
                            reference = "أسماء الله الحسنى (${name.number})",
                            targetItemId = "asma_${name.number}"
                        )
                    )
                    lCount++
                    if (lCount >= limitPerKind) break
                }
            }
            if (lCount < limitPerKind) {
                for (ch in IslamicLibraryData.seerahChapters) {
                    val s = ArabicTextNormalizer.normalize("${ch.titleAr} ${ch.titleEn} ${ch.summaryAr} ${ch.detailsAr}")
                    if (matchesTerms(s, normQuery, terms)) {
                        hits.add(
                            UnifiedSearchHit(
                                id = "seerah_${ch.id}",
                                kind = SearchHitKind.LIBRARY,
                                titleAr = ch.titleAr,
                                titleEn = ch.titleEn,
                                snippet = ch.summaryAr.take(170),
                                reference = ch.eraAr,
                                targetItemId = ch.id
                            )
                        )
                        lCount++
                        if (lCount >= limitPerKind) break
                    }
                }
            }
            if (lCount < limitPerKind) {
                for (p in IslamicLibraryData.prophetStories) {
                    val s = ArabicTextNormalizer.normalize("${p.prophetAr} ${p.prophetEn} ${p.summaryAr} ${p.lessonsAr}")
                    if (matchesTerms(s, normQuery, terms)) {
                        hits.add(
                            UnifiedSearchHit(
                                id = "prophet_${p.id}",
                                kind = SearchHitKind.LIBRARY,
                                titleAr = p.prophetAr,
                                titleEn = p.prophetEn,
                                snippet = p.summaryAr.take(170),
                                reference = p.quranReference,
                                targetItemId = p.id
                            )
                        )
                        lCount++
                        if (lCount >= limitPerKind) break
                    }
                }
            }
        }

        // 5. Azkar & Duas
        if (scope == SearchHitKind.ALL || scope == SearchHitKind.AZKAR) {
            var aCount = 0
            for (z in AzkarData.items) {
                val s = ArabicTextNormalizer.normalize("${z.arabicText} ${z.translationEn} ${z.referenceAr}")
                if (matchesTerms(s, normQuery, terms)) {
                    hits.add(
                        UnifiedSearchHit(
                            id = "zikr_${z.id}",
                            kind = SearchHitKind.AZKAR,
                            titleAr = z.referenceAr,
                            titleEn = z.referenceEn,
                            snippet = z.arabicText.take(170),
                            reference = z.category.id,
                            targetItemId = z.id
                        )
                    )
                    aCount++
                    if (aCount >= limitPerKind) break
                }
            }
        }

        return hits
    }

    private fun matchesTerms(normalizedText: String, fullQuery: String, terms: List<String>): Boolean {
        if (normalizedText.contains(fullQuery)) return true
        return terms.all { normalizedText.contains(it) }
    }
}
