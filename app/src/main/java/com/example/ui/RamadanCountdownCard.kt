package com.example.ui

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.RamadanCountdownInfo
import com.example.ui.theme.AmiriFontFamily
import java.util.Locale

@Composable
fun RamadanCountdownCard(
    info: RamadanCountdownInfo,
    isArabic: Boolean,
    onOpenKhatmah: () -> Unit,
    onHideCard: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenImsakiyah: () -> Unit = {}
) {
    val seasonSpec = com.example.ui.theme.LocalSeasonalThemeSpec.current
    val gold = seasonSpec.accentColor
    val warmAmber = androidx.compose.ui.graphics.lerp(gold, Color.White, 0.28f)
    val nightTop = seasonSpec.heroStartColor
    val nightMid = seasonSpec.heroEndColor
    val nightBottom = androidx.compose.ui.graphics.lerp(seasonSpec.heroStartColor, Color.Black, 0.25f)

    val transition = rememberInfiniteTransition(label = "ramadan_card_motion")
    val swayLeft by transition.animateFloat(
        initialValue = -5.5f,
        targetValue = 5.5f,
        animationSpec = infiniteRepeatable(tween(3400, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "lantern_left"
    )
    val swayRight by transition.animateFloat(
        initialValue = 4.5f,
        targetValue = -4.5f,
        animationSpec = infiniteRepeatable(tween(4200, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "lantern_right"
    )
    val glowPulse by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2600, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "crescent_glow"
    )
    val starPulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(2100, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "star_pulse"
    )

    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(nightTop, nightMid, nightBottom)))
            .border(1.2.dp, gold.copy(alpha = 0.55f), shape)
            .testTag(if (info.isRamadanNow) "ramadan_greeting_card" else "ramadan_countdown_card")
    ) {
        // Animated crescent moon, gently swaying golden lanterns, and twinkling stars
        Canvas(modifier = Modifier.matchParentSize()) {
            val moonCenter = Offset(size.width * 0.14f, size.height * 0.25f)
            val moonRadius = (size.minDimension * 0.13f).coerceIn(18f, 34f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(warmAmber.copy(alpha = 0.28f * glowPulse), Color.Transparent),
                    center = moonCenter,
                    radius = moonRadius * 2.4f
                ),
                radius = moonRadius * 2.4f,
                center = moonCenter
            )
            drawAnimatedCrescent(moonCenter, moonRadius, gold.copy(alpha = 0.92f))

            // Hanging lanterns swaying in opposite phases
            val rPivot = Offset(size.width * 0.87f, 0f)
            rotate(degrees = swayRight, pivot = rPivot) {
                drawSwingingLantern(
                    topCenter = rPivot,
                    chainLen = size.height * 0.14f,
                    bodyHeight = (size.minDimension * 0.24f).coerceIn(32f, 52f),
                    goldColor = gold,
                    glowAlpha = 0.65f + 0.3f * glowPulse
                )
            }
            val rPivot2 = Offset(size.width * 0.76f, 0f)
            rotate(degrees = swayLeft, pivot = rPivot2) {
                drawSwingingLantern(
                    topCenter = rPivot2,
                    chainLen = size.height * 0.08f,
                    bodyHeight = (size.minDimension * 0.17f).coerceIn(24f, 40f),
                    goldColor = warmAmber.copy(alpha = 0.85f),
                    glowAlpha = 0.55f + 0.35f * starPulse
                )
            }

            // Twinkling Islamic 4-point stars
            drawTwinkleStar(Offset(size.width * 0.28f, size.height * 0.16f), 6.5f, warmAmber.copy(alpha = 0.8f * starPulse))
            drawTwinkleStar(Offset(size.width * 0.54f, size.height * 0.12f), 5.0f, gold.copy(alpha = 0.7f * glowPulse))
            drawTwinkleStar(Offset(size.width * 0.36f, size.height * 0.24f), 3.8f, Color.White.copy(alpha = 0.55f * starPulse))
            drawTwinkleStar(Offset(size.width * 0.64f, size.height * 0.20f), 4.2f, warmAmber.copy(alpha = 0.65f * glowPulse))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar: Status Badge + Hide Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (info.isRamadanNow || info.isConfirmed) gold.copy(alpha = 0.22f)
                    else Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.border(
                        1.dp,
                        if (info.isRamadanNow || info.isConfirmed) gold.copy(alpha = 0.7f)
                        else warmAmber.copy(alpha = 0.48f),
                        RoundedCornerShape(50)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (info.isConfirmed && !info.isRamadanNow) {
                            Icon(Icons.Filled.Verified, null, tint = gold, modifier = Modifier.size(13.dp))
                        }
                        Text(
                            text = when {
                                info.isRamadanNow -> if (isArabic) "اليوم ${info.ramadanDayNumber} من رمضان ${info.targetHijriYear} هـ"
                                else "Day ${info.ramadanDayNumber} of Ramadan ${info.targetHijriYear} AH"
                                info.isConfirmed -> if (isArabic) "موعد مؤكد رسمياً" else "Officially Confirmed"
                                else -> if (isArabic) "تاريخ تقديري قابل للتعديل" else "Estimated Date"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (info.isRamadanNow || info.isConfirmed) gold else warmAmber,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("ramadan_status_badge")
                        )
                    }
                }
                IconButton(
                    onClick = onHideCard,
                    modifier = Modifier.size(32.dp).testTag("hide_ramadan_card_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.VisibilityOff,
                        contentDescription = if (isArabic) "إخفاء عداد رمضان" else "Hide Ramadan Countdown",
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (info.isRamadanNow) {
                // Automatic Ramadan Greeting Mode
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isArabic) "رمضان مبارك" else "Ramadan Mubarak",
                        fontFamily = if (isArabic) AmiriFontFamily else null,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = gold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isArabic) "تقبّل الله صيامكم وقيامكم، وجعل القرآن نور قلوبكم"
                        else "May Allah accept your fasting and prayers, and illuminate your heart with the Quran.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )
                }
            } else {
                // Countdown Mode (Days / Hours / Minutes)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isArabic) "العد التنازلي لشهر رمضان" else "Countdown to Ramadan",
                        fontFamily = if (isArabic) AmiriFontFamily else null,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (isArabic) "استعد لاستقبال شهر القرآن بالنية والختمة"
                        else "Prepare your heart and Khatmah plan for the blessed month",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }

                // Days | Hours | Minutes Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CountdownUnitBox(
                        value = "%02d".format(Locale.US, info.daysRemaining),
                        label = if (isArabic) "يوم" else "Days",
                        gold = gold,
                        modifier = Modifier.weight(1f).testTag("ramadan_days_text")
                    )
                    CountdownUnitBox(
                        value = "%02d".format(Locale.US, info.hoursRemaining),
                        label = if (isArabic) "ساعة" else "Hours",
                        gold = gold,
                        modifier = Modifier.weight(1f).testTag("ramadan_hours_text")
                    )
                    CountdownUnitBox(
                        value = "%02d".format(Locale.US, info.minutesRemaining),
                        label = if (isArabic) "دقيقة" else "Minutes",
                        gold = gold,
                        modifier = Modifier.weight(1f).testTag("ramadan_minutes_text")
                    )
                }

                // Hijri & Gregorian expected start date + official disclaimer
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.24f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.CalendarMonth, null, tint = gold, modifier = Modifier.size(15.dp))
                            Text(
                                text = if (isArabic) "${info.targetHijriAr} • ${info.targetGregorianAr}"
                                else "${info.targetHijriEn} • ${info.targetGregorianEn}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("ramadan_target_date_text")
                            )
                        }
                        if (!info.isConfirmed) {
                            Text(
                                text = if (isArabic) "موعد تقديري وفق التقويم الهجري، يُحدَّث فور إعلان الجهة الرسمية."
                                else "Estimated via Hijri calendar; updated upon official sighting announcement.",
                                style = MaterialTheme.typography.labelSmall,
                                color = warmAmber.copy(alpha = 0.85f),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }

            // Bottom quick action buttons: Khatmah + Imsakiyah
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenImsakiyah,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = gold
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, gold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .testTag("ramadan_card_imsakiyah_btn")
                ) {
                    Icon(Icons.Filled.CalendarMonth, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isArabic) "إمساكية رمضان" else "Imsakiyah",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = onOpenKhatmah,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = gold,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AutoStories, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isArabic) "خطة الختمة" else "Khatmah",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownUnitBox(
    value: String,
    label: String,
    gold: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.09f),
        modifier = modifier.border(1.dp, gold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = gold,
                fontSize = 26.sp
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

private fun DrawScope.drawAnimatedCrescent(center: Offset, radius: Float, color: Color) {
    val outer = Path().apply {
        addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }
    val inner = Path().apply {
        val innerR = radius * 0.80f
        val ox = radius * 0.36f
        val oy = -radius * 0.14f
        addOval(Rect(center.x + ox - innerR, center.y + oy - innerR, center.x + ox + innerR, center.y + oy + innerR))
    }
    val crescent = Path.combine(PathOperation.Difference, outer, inner)
    drawPath(crescent, color = color)
}

private fun DrawScope.drawSwingingLantern(
    topCenter: Offset,
    chainLen: Float,
    bodyHeight: Float,
    goldColor: Color,
    glowAlpha: Float
) {
    val bodyTop = topCenter.y + chainLen
    val w = bodyHeight * 0.50f
    drawLine(goldColor.copy(alpha = 0.7f), start = topCenter, end = Offset(topCenter.x, bodyTop), strokeWidth = 2f, cap = StrokeCap.Round)
    val cap = Path().apply {
        moveTo(topCenter.x - w * 0.36f, bodyTop + bodyHeight * 0.22f)
        quadraticTo(topCenter.x, bodyTop - bodyHeight * 0.06f, topCenter.x + w * 0.36f, bodyTop + bodyHeight * 0.22f)
        close()
    }
    drawPath(cap, color = goldColor)
    val body = Path().apply {
        moveTo(topCenter.x - w * 0.36f, bodyTop + bodyHeight * 0.22f)
        lineTo(topCenter.x + w * 0.36f, bodyTop + bodyHeight * 0.22f)
        lineTo(topCenter.x + w * 0.48f, bodyTop + bodyHeight * 0.72f)
        lineTo(topCenter.x, bodyTop + bodyHeight)
        lineTo(topCenter.x - w * 0.48f, bodyTop + bodyHeight * 0.72f)
        close()
    }
    drawPath(body, color = Color(0xFFFFD97D).copy(alpha = 0.28f * glowAlpha))
    drawPath(body, color = goldColor, style = Stroke(width = 2f))
    val flameCenter = Offset(topCenter.x, bodyTop + bodyHeight * 0.52f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF3B0).copy(alpha = glowAlpha), Color(0xFFFFB703).copy(alpha = 0.25f * glowAlpha), Color.Transparent),
            center = flameCenter,
            radius = w * 0.65f
        ),
        radius = w * 0.65f,
        center = flameCenter
    )
    drawCircle(color = Color(0xFFFFF3B0), radius = w * 0.14f, center = flameCenter)
}

private fun DrawScope.drawTwinkleStar(center: Offset, radius: Float, color: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.28f, center.y - radius * 0.28f)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + radius * 0.28f, center.y + radius * 0.28f)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.28f, center.y + radius * 0.28f)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - radius * 0.28f, center.y - radius * 0.28f)
        close()
    }
    drawPath(p, color = color)
}
