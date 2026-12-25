package com.example.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString

enum class TajweedRule(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val descAr: String,
    val descEn: String,
    val lightColor: Color,
    val darkColor: Color
) {
    GHUNNAH(
        id = "ghunnah",
        labelAr = "غنة (نّ / مّ)",
        labelEn = "Ghunnah",
        descAr = "صوت يخرج من الخيشوم بمقدار حركتين عند النون والميم المشددتين",
        descEn = "Nasal resonance (2 counts) on Noon/Meem with Shaddah",
        lightColor = Color(0xFF0E8A4F),
        darkColor = Color(0xFF56D696)
    ),
    QALQALAH(
        id = "qalqalah",
        labelAr = "قلقلة (قطب جد)",
        labelEn = "Qalqalah",
        descAr = "اضطراب الحرف الساكن من حروف (ق ط ب ج د) حتى يُسمع له نبرة",
        descEn = "Echoing bounce on quiescent letters (ق ط ب ج د)",
        lightColor = Color(0xFF1565C0),
        darkColor = Color(0xFF6BB1FF)
    ),
    MADD(
        id = "madd",
        labelAr = "مد (ـٰ / ٓ)",
        labelEn = "Madd (Elongation)",
        descAr = "إطالة الصوت بحرف المد أو الألف الخنجرية والعلامة الممدودة",
        descEn = "Prolongation marked by superscript alif or maddah sign",
        lightColor = Color(0xFFC62828),
        darkColor = Color(0xFFFF7B7B)
    ),
    IDGHAM_IKHFA(
        id = "idgham_ikhfa",
        labelAr = "إدغام وإخفاء / تنوين",
        labelEn = "Idgham / Ikhfa / Tanween",
        descAr = "أحكام النون الساكنة والتنوين عند تلاقيها مع حروف الإدغام أو الإخفاء أو الإقلاب",
        descEn = "Noon Sakinah / Tanween merging, hiding, or conversion",
        lightColor = Color(0xFFD86B00),
        darkColor = Color(0xFFFFB25A)
    ),
    IQLAB(
        id = "iqlab",
        labelAr = "إقلاب (ۢ)",
        labelEn = "Iqlab",
        descAr = "قلب النون الساكنة أو التنوين ميماً مخفاة بغنة قبل الباء",
        descEn = "Conversion of Noon/Tanween into concealed Meem before Ba",
        lightColor = Color(0xFF7B1FA2),
        darkColor = Color(0xFFD98BFF)
    ),
    WAQF(
        id = "waqf",
        labelAr = "علامات الوقف والابتداء",
        labelEn = "Waqf & Stop Marks",
        descAr = "رموز الوقف اللازم والجائز والأولى (مـ ۖ ۗ ۚ ۛ ۜ)",
        descEn = "Pause and continuation marks from Madinah Mushaf",
        lightColor = Color(0xFF00796B),
        darkColor = Color(0xFF60E0CE)
    );

    fun colorFor(isDark: Boolean): Color = if (isDark) darkColor else lightColor
}

data class WaqfSymbolInfo(
    val symbol: Char,
    val titleAr: String,
    val descAr: String
)

/**
 * Character-preserving deterministic Tajweed & Waqf highlighter.
 * GUARANTEES output AnnotatedString.text == input rawText (zero character alterations).
 */
object TajweedHighlighter {
    private const val SHADDAH = '\u0651'
    private const val SUKUN = '\u0652'
    private const val SMALL_HEAD_KHA = '\u06E1' // Uthmani sukun
    private const val FATHATAN = '\u064B'
    private const val DAMMATAN = '\u064C'
    private const val KASRATAN = '\u064D'
    private const val SUPERSCRIPT_ALEF = '\u0670'
    private const val MADDAH_ABOVE = '\u0653'
    private const val SMALL_HIGH_MEEM_IQLAB = '\u06E2'
    private const val SMALL_LOW_MEEM_IQLAB = '\u06ED'

    private val qalqalahLetters = setOf('ق', 'ط', 'ب', 'ج', 'د')
    private val tanweenMarks = setOf(FATHATAN, DAMMATAN, KASRATAN, '\u0657', '\u0658')
    private val waqfSymbols = setOf('\u06D6', '\u06D7', '\u06D8', '\u06D9', '\u06DA', '\u06DB', '\u06DC', '\u06DE', '\u06E9')
    private val idghamIkhfaTriggers = setOf(
        'ي', 'ر', 'م', 'ل', 'و', 'ن',
        'ت', 'ث', 'ج', 'د', 'ذ', 'ز', 'س', 'ش', 'ص', 'ض', 'ط', 'ظ', 'ف', 'ق', 'ك'
    )

    val waqfLegend: List<WaqfSymbolInfo> = listOf(
        WaqfSymbolInfo('\u06D8', "الوقف اللازم (مـ)", "يلزم الوقف لئلا يفسد المعنى"),
        WaqfSymbolInfo('\u06D6', "الوصل أولى (صلے)", "الوقف جائز ولكن الوصل أولى"),
        WaqfSymbolInfo('\u06D7', "الوقف أولى (قلے)", "الوصل جائز ولكن الوقف أولى"),
        WaqfSymbolInfo('\u06DA', "الوقف الجائز (ج)", "يستوي فيه الوقف والوصل"),
        WaqfSymbolInfo('\u06D9', "لا تقف (لا)", "النهي عن الوقف المخل بالمعنى"),
        WaqfSymbolInfo('\u06DB', "تعانق الوقف (ۛ)", "يجوز الوقف على أحد الموضعين دون الآخر"),
        WaqfSymbolInfo('\u06DC', "سكتة (س)", "سكتة لطيفة دون تنفس"),
        WaqfSymbolInfo('\u06DE', "بداية ربع الحزب (۞)", "علامة بداية ربع جديد"),
        WaqfSymbolInfo('\u06E9', "سجدة التلاوة (۩)", "موضع سجود التلاوة")
    )

    fun extractWaqfInfos(text: String): List<WaqfSymbolInfo> =
        waqfLegend.filter { text.indexOf(it.symbol) >= 0 }

    fun buildAnnotated(
        rawText: String,
        enabled: Boolean,
        isDark: Boolean
    ): AnnotatedString {
        if (!enabled || rawText.isEmpty()) return AnnotatedString(rawText)

        return buildAnnotatedString {
            append(rawText)
            val len = rawText.length
            var i = 0
            while (i < len) {
                val ch = rawText[i]

                // Waqf & Sajda & Rub' marks
                if (ch in waqfSymbols) {
                    addStyle(SpanStyle(color = TajweedRule.WAQF.colorFor(isDark)), i, i + 1)
                    i++
                    continue
                }

                // Collect combining marks immediately following the base letter
                var markEnd = i + 1
                var hasShaddah = false
                var hasSukun = false
                var hasTanween = false
                var hasMadd = false
                var hasIqlab = false

                while (markEnd < len && isArabicCombiningMark(rawText[markEnd])) {
                    when (rawText[markEnd]) {
                        SHADDAH -> hasShaddah = true
                        SUKUN, SMALL_HEAD_KHA -> hasSukun = true
                        MADDAH_ABOVE, SUPERSCRIPT_ALEF -> hasMadd = true
                        SMALL_HIGH_MEEM_IQLAB, SMALL_LOW_MEEM_IQLAB -> hasIqlab = true
                        in tanweenMarks -> hasTanween = true
                    }
                    markEnd++
                }

                val nextBaseIdx = findNextBaseLetterIndex(rawText, markEnd)
                val nextBaseChar = if (nextBaseIdx < len) rawText[nextBaseIdx] else null

                when {
                    // Iqlab mark
                    hasIqlab -> {
                        addStyle(SpanStyle(color = TajweedRule.IQLAB.colorFor(isDark)), i, markEnd)
                    }
                    // Ghunnah: Noon or Meem with Shaddah
                    (ch == 'ن' || ch == 'م') && hasShaddah -> {
                        addStyle(SpanStyle(color = TajweedRule.GHUNNAH.colorFor(isDark)), i, markEnd)
                    }
                    // Qalqalah: قطب جد with Sukun
                    ch in qalqalahLetters && hasSukun -> {
                        addStyle(SpanStyle(color = TajweedRule.QALQALAH.colorFor(isDark)), i, markEnd)
                    }
                    // Madd: Superscript Alef or Maddah above
                    hasMadd || ch == MADDAH_ABOVE || ch == SUPERSCRIPT_ALEF || ch == 'آ' -> {
                        addStyle(SpanStyle(color = TajweedRule.MADD.colorFor(isDark)), i, markEnd)
                    }
                    // Noon Sakinah / Tanween rules
                    (ch == 'ن' && hasSukun && nextBaseChar == 'ب') || (hasTanween && nextBaseChar == 'ب') -> {
                        addStyle(SpanStyle(color = TajweedRule.IQLAB.colorFor(isDark)), i, markEnd)
                    }
                    (ch == 'ن' && hasSukun && nextBaseChar in idghamIkhfaTriggers) ||
                        (hasTanween && nextBaseChar in idghamIkhfaTriggers) -> {
                        addStyle(SpanStyle(color = TajweedRule.IDGHAM_IKHFA.colorFor(isDark)), i, markEnd)
                    }
                }

                i = markEnd
            }
        }
    }

    private fun isArabicCombiningMark(ch: Char): Boolean {
        val code = ch.code
        return code in 0x0610..0x061A ||
            code in 0x064B..0x065F ||
            code == 0x0670 ||
            code in 0x06D6..0x06DC ||
            code in 0x06DF..0x06E8 ||
            code in 0x06EA..0x06ED
    }

    private fun findNextBaseLetterIndex(text: String, start: Int): Int {
        var idx = start
        while (idx < text.length) {
            val c = text[idx]
            if (c == ' ' || c == '\u00A0' || isArabicCombiningMark(c) || c in waqfSymbols) {
                idx++
            } else {
                break
            }
        }
        return idx
    }
}
