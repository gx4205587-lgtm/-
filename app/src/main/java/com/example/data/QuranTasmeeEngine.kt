package com.example.data

import com.example.model.ArabicTextNormalizer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class TasmeeWordStatus {
    CORRECT,
    SUBSTITUTED,
    MISSED,
    EXTRA
}

data class TasmeeWordToken(
    val expectedWord: String,
    val spokenWord: String,
    val status: TasmeeWordStatus
)

data class TasmeeEvaluationResult(
    val surahNumber: Int,
    val ayahStart: Int,
    val ayahEnd: Int,
    val expectedWordsCount: Int,
    val correctCount: Int,
    val substitutedCount: Int,
    val missedCount: Int,
    val extraCount: Int,
    val accuracyPercent: Int,
    val needsReview: Boolean,
    val weakWords: List<String>,
    val tokens: List<TasmeeWordToken>,
    val isValidInput: Boolean
)

/**
 * Deterministic word-level Quran Tasmee (recitation verification) engine.
 * Compares spoken/typed Arabic words against verified Uthmani Quran text using
 * ArabicTextNormalizer and Levenshtein dynamic-programming sequence alignment.
 * Never claims accuracy on blank input or skipped verses.
 */
object QuranTasmeeEngine {

    private val waqfMarks = setOf("ۖ", "ۗ", "ۘ", "ۙ", "ۚ", "ۛ", "ۜ", "۩", "۞", "۝")

    fun evaluate(
        surahNumber: Int,
        ayahStart: Int,
        ayahEnd: Int,
        referenceText: String,
        recitedText: String,
        allowMinorAsrSpellingNoise: Boolean = false
    ): TasmeeEvaluationResult {
        val expectedRaw = referenceText.trim()
            .split(Regex("\\s+"))
            .filter { w ->
                w.isNotBlank() && w !in waqfMarks && ArabicTextNormalizer.normalize(w).isNotBlank()
            }
        val spokenRaw = recitedText.trim()
            .split(Regex("\\s+"))
            .filter { w ->
                w.isNotBlank() && ArabicTextNormalizer.normalize(w).isNotBlank()
            }

        if (expectedRaw.isEmpty() || spokenRaw.isEmpty()) {
            val missedTokens = expectedRaw.map {
                TasmeeWordToken(expectedWord = it, spokenWord = "", status = TasmeeWordStatus.MISSED)
            }
            return TasmeeEvaluationResult(
                surahNumber = surahNumber,
                ayahStart = ayahStart,
                ayahEnd = ayahEnd,
                expectedWordsCount = expectedRaw.size,
                correctCount = 0,
                substitutedCount = 0,
                missedCount = expectedRaw.size,
                extraCount = 0,
                accuracyPercent = 0,
                needsReview = true,
                weakWords = expectedRaw.take(8),
                tokens = missedTokens,
                isValidInput = false
            )
        }

        val expectedNorm = expectedRaw.map { ArabicTextNormalizer.normalize(it) }
        val spokenNorm = spokenRaw.map { ArabicTextNormalizer.normalize(it) }

        val n = expectedNorm.size
        val m = spokenNorm.size

        // Wagner-Fischer / Needleman-Wunsch optimal word-level edit distance alignment
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) dp[i][0] = i
        for (j in 0..m) dp[0][j] = j

        for (i in 1..n) {
            for (j in 1..m) {
                val matched = wordsMatch(expectedNorm[i - 1], spokenNorm[j - 1], allowMinorAsrSpellingNoise)
                val subCost = dp[i - 1][j - 1] + if (matched) 0 else 1
                val delCost = dp[i - 1][j] + 1 // missed word in recitation
                val insCost = dp[i][j - 1] + 1 // extra word in recitation
                dp[i][j] = min(subCost, min(delCost, insCost))
            }
        }

        val aligned = mutableListOf<TasmeeWordToken>()
        var i = n
        var j = m
        while (i > 0 || j > 0) {
            when {
                i > 0 && j > 0 &&
                    dp[i][j] == dp[i - 1][j - 1] &&
                    wordsMatch(expectedNorm[i - 1], spokenNorm[j - 1], allowMinorAsrSpellingNoise) -> {
                    aligned.add(
                        TasmeeWordToken(
                            expectedWord = expectedRaw[i - 1],
                            spokenWord = spokenRaw[j - 1],
                            status = TasmeeWordStatus.CORRECT
                        )
                    )
                    i--
                    j--
                }
                i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] + 1 -> {
                    aligned.add(
                        TasmeeWordToken(
                            expectedWord = expectedRaw[i - 1],
                            spokenWord = spokenRaw[j - 1],
                            status = TasmeeWordStatus.SUBSTITUTED
                        )
                    )
                    i--
                    j--
                }
                i > 0 && dp[i][j] == dp[i - 1][j] + 1 -> {
                    aligned.add(
                        TasmeeWordToken(
                            expectedWord = expectedRaw[i - 1],
                            spokenWord = "",
                            status = TasmeeWordStatus.MISSED
                        )
                    )
                    i--
                }
                else -> {
                    aligned.add(
                        TasmeeWordToken(
                            expectedWord = "",
                            spokenWord = spokenRaw[j - 1],
                            status = TasmeeWordStatus.EXTRA
                        )
                    )
                    j--
                }
            }
        }
        aligned.reverse()

        val correctCount = aligned.count { it.status == TasmeeWordStatus.CORRECT }
        val substitutedCount = aligned.count { it.status == TasmeeWordStatus.SUBSTITUTED }
        val missedCount = aligned.count { it.status == TasmeeWordStatus.MISSED }
        val extraCount = aligned.count { it.status == TasmeeWordStatus.EXTRA }

        val rawAccuracy = ((correctCount - (extraCount * 0.5)) / max(1, expectedRaw.size) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)

        val weakWords = aligned
            .filter { it.status == TasmeeWordStatus.SUBSTITUTED || it.status == TasmeeWordStatus.MISSED }
            .mapNotNull { it.expectedWord.takeIf { w -> w.isNotBlank() } }
            .distinct()

        return TasmeeEvaluationResult(
            surahNumber = surahNumber,
            ayahStart = ayahStart,
            ayahEnd = ayahEnd,
            expectedWordsCount = expectedRaw.size,
            correctCount = correctCount,
            substitutedCount = substitutedCount,
            missedCount = missedCount,
            extraCount = extraCount,
            accuracyPercent = rawAccuracy,
            needsReview = rawAccuracy < 85 || (substitutedCount + missedCount) > 0 && rawAccuracy < 92,
            weakWords = weakWords,
            tokens = aligned,
            isValidInput = true
        )
    }

    private fun wordsMatch(expectedNorm: String, spokenNorm: String, allowMinorNoise: Boolean): Boolean {
        if (expectedNorm == spokenNorm) return true
        // Standardize optional Uthmani dagger alif differences (e.g. الرحمن vs الرحمان, ذلك vs ذالك, هذا vs هاذا)
        val eRelaxed = expectedNorm.replace("ا", "")
        val sRelaxed = spokenNorm.replace("ا", "")
        if (eRelaxed.length >= 3 && eRelaxed == sRelaxed) return true
        if (allowMinorNoise && expectedNorm.length >= 4 && spokenNorm.length >= 4) {
            return charLevenshtein(expectedNorm, spokenNorm) <= 1
        }
        return false
    }

    private fun charLevenshtein(a: String, b: String): Int {
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, curr.size)
        }
        return prev[b.length]
    }
}
