package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MadinahMushafReference
import com.example.model.MushafFontOption
import com.example.model.MushafPaperTheme
import com.example.model.TajweedHighlighter
import com.example.model.TajweedRule
import com.example.model.toArabicDigits
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.HarmattanFontFamily
import com.example.ui.theme.LateefFontFamily
import com.example.ui.theme.NotoNaskhFontFamily
import com.example.ui.theme.QuranFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun mushafFontFamily(option: MushafFontOption): FontFamily = when (option) {
    MushafFontOption.SCHEHERAZADE -> QuranFontFamily
    MushafFontOption.AMIRI -> AmiriFontFamily
    MushafFontOption.LATEEF -> LateefFontFamily
    MushafFontOption.NOTO_NASKH -> NotoNaskhFontFamily
    MushafFontOption.HARMATTAN -> HarmattanFontFamily
}

/**
 * Authentic Madinah-style double-bordered Mushaf page frame with geometric corner rosettes.
 */
@Composable
fun OrnamentalMadinahFrame(
    paperTheme: MushafPaperTheme,
    modifier: Modifier = Modifier,
    contentPadding: Dp = 14.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(paperTheme.pageBackground)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerInset = 4.dp.toPx()
            val innerInset = 10.dp.toPx()
            val outerW = size.width - outerInset * 2
            val outerH = size.height - outerInset * 2
            val innerW = size.width - innerInset * 2
            val innerH = size.height - innerInset * 2

            // Outer ornate gold/emerald border
            drawRoundRect(
                color = paperTheme.frameOuter.copy(alpha = 0.85f),
                topLeft = Offset(outerInset, outerInset),
                size = Size(outerW.coerceAtLeast(1f), outerH.coerceAtLeast(1f)),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )
            // Inner delicate border
            drawRoundRect(
                color = paperTheme.frameInner.copy(alpha = 0.55f),
                topLeft = Offset(innerInset, innerInset),
                size = Size(innerW.coerceAtLeast(1f), innerH.coerceAtLeast(1f)),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )

            // 8-point corner rosettes
            val r = 6.dp.toPx()
            val corners = listOf(
                Offset(innerInset, innerInset),
                Offset(size.width - innerInset, innerInset),
                Offset(innerInset, size.height - innerInset),
                Offset(size.width - innerInset, size.height - innerInset)
            )
            corners.forEach { c ->
                val starPath = Path()
                for (k in 0 until 16) {
                    val angle = k * (PI / 8.0)
                    val radius = if (k % 2 == 0) r else r * 0.52f
                    val px = c.x + (radius * cos(angle)).toFloat()
                    val py = c.y + (radius * sin(angle)).toFloat()
                    if (k == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
                }
                starPath.close()
                drawPath(starPath, color = paperTheme.pageBackground)
                drawPath(starPath, color = paperTheme.frameOuter, style = Stroke(width = 1.1.dp.toPx()))
                drawCircle(color = paperTheme.frameInner, radius = r * 0.22f, center = c)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
        ) {
            content()
        }
    }
}

/**
 * Madinah Mushaf ornamental Surah cartouche header.
 */
@Composable
fun OrnamentalSurahBanner(
    surahNameAr: String,
    surahNumber: Int,
    paperTheme: MushafPaperTheme,
    isArabic: Boolean = true,
    modifier: Modifier = Modifier
) {
    val ayahCount = MadinahMushafReference.SURAH_AYAH_COUNTS.getOrElse(surahNumber) { 0 }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(paperTheme.ayahBadgeFill.copy(alpha = 0.85f))
            .border(1.5.dp, paperTheme.frameOuter.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
    ) {
        // Subtle inner geometric side medallions
        Canvas(modifier = Modifier.matchParentSize()) {
            val midY = size.height / 2f
            val r = (size.height * 0.28f).coerceAtMost(14.dp.toPx())
            listOf(22.dp.toPx(), size.width - 22.dp.toPx()).forEach { cx ->
                val center = Offset(cx, midY)
                drawCircle(
                    color = paperTheme.frameInner.copy(alpha = 0.16f),
                    radius = r,
                    center = center
                )
                drawCircle(
                    color = paperTheme.frameOuter.copy(alpha = 0.8f),
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawCircle(
                    color = paperTheme.frameInner.copy(alpha = 0.85f),
                    radius = r * 0.35f,
                    center = center
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 42.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = surahNameAr.ifBlank { "سورة ${surahNumber.toArabicDigits()}" },
                    fontFamily = AmiriFontFamily,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = paperTheme.headerTint,
                    textAlign = TextAlign.Center
                )
                if (ayahCount > 0) {
                    Text(
                        text = if (isArabic) {
                            "سورة ${surahNumber.toArabicDigits()} • ${ayahCount.toArabicDigits()} آية"
                        } else {
                            "Surah $surahNumber • $ayahCount Ayahs"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = paperTheme.secondaryText
                    )
                }
            }
        }
    }
}

/**
 * Ornate circular Islamic rosette badge displaying the ayah number.
 */
@Composable
fun AyahRosetteBadge(
    number: Int,
    paperTheme: MushafPaperTheme,
    isHighlighted: Boolean = false,
    sizeDp: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val outerR = (size.minDimension / 2f) * 0.94f
            val innerR = outerR * 0.72f
            val starPath = Path()
            for (k in 0 until 16) {
                val angle = k * (PI / 8.0)
                val rad = if (k % 2 == 0) outerR else innerR
                val px = c.x + (rad * cos(angle)).toFloat()
                val py = c.y + (rad * sin(angle)).toFloat()
                if (k == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
            }
            starPath.close()
            drawPath(
                starPath,
                color = if (isHighlighted) paperTheme.frameOuter.copy(alpha = 0.35f) else paperTheme.ayahBadgeFill
            )
            drawPath(
                starPath,
                color = if (isHighlighted) paperTheme.frameOuter else paperTheme.frameInner.copy(alpha = 0.85f),
                style = Stroke(width = 1.3.dp.toPx())
            )
            drawCircle(
                color = paperTheme.frameOuter.copy(alpha = 0.45f),
                radius = outerR * 0.62f,
                center = c,
                style = Stroke(width = 0.7.dp.toPx())
            )
        }
        Text(
            text = number.toArabicDigits(),
            fontFamily = AmiriFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = paperTheme.headerTint,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Color-coded key explaining Tajweed rules and Waqf pause marks.
 */
@Composable
fun TajweedLegendCard(
    isDark: Boolean,
    isArabic: Boolean,
    showWaqfMarks: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (isArabic) "مفتاح ألوان أحكام التجويد" else "Tajweed Color Key",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            TajweedRule.entries.forEach { rule ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(rule.colorFor(isDark))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) rule.labelAr else rule.labelEn,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = rule.colorFor(isDark)
                        )
                        Text(
                            text = if (isArabic) rule.descAr else rule.descEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (showWaqfMarks && isArabic) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = "علامات الوقف والابتداء في مصحف المدينة",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                TajweedHighlighter.waqfLegend.take(6).forEach { w ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = w.symbol.toString(),
                            fontFamily = QuranFontFamily,
                            fontSize = 18.sp,
                            color = TajweedRule.WAQF.colorFor(isDark),
                            modifier = Modifier.width(26.dp),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${w.titleAr}: ${w.descAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
