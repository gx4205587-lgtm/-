package com.example.ui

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.IslamicSeasonDoc
import com.example.model.IslamicSeasonResolver
import com.example.ui.theme.Gold300
import com.example.ui.theme.parseSeasonColor
import com.example.ui.theme.seasonFontFamily

/**
 * Lightweight vector Islamic ornaments rendered via Compose Canvas with optional calm pulse animation.
 */
@Composable
fun SeasonMotifOverlay(
    motifStyle: String,
    accentColor: Color = Gold300,
    modifier: Modifier = Modifier,
    animationStyle: String = "gentle"
) {
    if (motifStyle == "none") return
    val usePulse = animationStyle in setOf("gentle", "sparkles", "crescent_glow")
    val pulseAlpha: Float = if (usePulse) {
        val transition = rememberInfiniteTransition(label = "season_motif_pulse")
        val animated by transition.animateFloat(
            initialValue = if (animationStyle == "sparkles") 0.72f else 0.85f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (animationStyle == "crescent_glow") 2600 else 3200),
                repeatMode = RepeatMode.Reverse
            ),
            label = "motif_alpha"
        )
        animated
    } else 1.0f
    val dynamicAccent = accentColor.copy(alpha = (accentColor.alpha * pulseAlpha).coerceIn(0.15f, 1f))
    Canvas(modifier = modifier) {
        when (motifStyle) {
            "crescent_lanterns" -> {
                drawCrescentMoon(
                    center = Offset(size.width * 0.14f, size.height * 0.28f),
                    radius = size.minDimension * 0.14f,
                    color = dynamicAccent.copy(alpha = 0.85f),
                    cutoutColor = Color.Transparent
                )
                drawLantern(
                    topCenter = Offset(size.width * 0.86f, 0f),
                    chainLen = size.height * 0.18f,
                    lanternHeight = size.minDimension * 0.22f,
                    color = accentColor.copy(alpha = 0.72f)
                )
                drawLantern(
                    topCenter = Offset(size.width * 0.74f, 0f),
                    chainLen = size.height * 0.10f,
                    lanternHeight = size.minDimension * 0.16f,
                    color = accentColor.copy(alpha = 0.55f)
                )
                drawSparkStar(Offset(size.width * 0.28f, size.height * 0.18f), 7f, accentColor.copy(alpha = 0.7f))
                drawSparkStar(Offset(size.width * 0.52f, size.height * 0.13f), 5f, accentColor.copy(alpha = 0.55f))
                drawSparkStar(Offset(size.width * 0.08f, size.height * 0.50f), 4f, accentColor.copy(alpha = 0.5f))
            }
            "stars_geometric" -> {
                drawRubElHizb(
                    center = Offset(size.width * 0.85f, size.height * 0.26f),
                    outerSize = size.minDimension * 0.34f,
                    color = accentColor.copy(alpha = 0.22f)
                )
                drawRubElHizb(
                    center = Offset(size.width * 0.10f, size.height * 0.82f),
                    outerSize = size.minDimension * 0.24f,
                    color = accentColor.copy(alpha = 0.16f)
                )
                drawSparkStar(Offset(size.width * 0.22f, size.height * 0.22f), 5f, accentColor.copy(alpha = 0.45f))
            }
            "kaaba_rays" -> {
                // Subtle golden rays radiating from top corner + geometric kiswah border line
                val origin = Offset(size.width * 0.85f, -size.height * 0.1f)
                for (i in 0..7) {
                    val endX = size.width * (0.05f + i * 0.13f)
                    drawLine(
                        color = accentColor.copy(alpha = 0.10f + (if (i % 2 == 0) 0.05f else 0f)),
                        start = origin,
                        end = Offset(endX, size.height * 1.1f),
                        strokeWidth = 10f
                    )
                }
                drawLine(
                    color = accentColor.copy(alpha = 0.45f),
                    start = Offset(0f, size.height * 0.08f),
                    end = Offset(size.width, size.height * 0.08f),
                    strokeWidth = 3f
                )
                drawSparkStar(Offset(size.width * 0.15f, size.height * 0.20f), 6f, accentColor.copy(alpha = 0.55f))
            }
            "mosque_arch" -> {
                val baseColor = accentColor.copy(alpha = 0.20f)
                val domeW = size.width * 0.26f
                val domeH = size.height * 0.42f
                val domeX = size.width * 0.68f
                val bottomY = size.height
                val domePath = Path().apply {
                    moveTo(domeX, bottomY)
                    lineTo(domeX, bottomY - domeH * 0.45f)
                    quadraticTo(domeX + domeW * 0.15f, bottomY - domeH * 0.88f, domeX + domeW * 0.5f, bottomY - domeH)
                    quadraticTo(domeX + domeW * 0.85f, bottomY - domeH * 0.88f, domeX + domeW, bottomY - domeH * 0.45f)
                    lineTo(domeX + domeW, bottomY)
                    close()
                }
                drawPath(domePath, color = baseColor)
                // Twin slender minarets
                drawRect(baseColor, topLeft = Offset(domeX - 24f, bottomY - domeH * 0.92f), size = Size(14f, domeH * 0.92f))
                drawRect(baseColor, topLeft = Offset(domeX + domeW + 10f, bottomY - domeH * 0.92f), size = Size(14f, domeH * 0.92f))
                drawSparkStar(Offset(domeX + domeW * 0.5f, bottomY - domeH - 12f), 5f, accentColor.copy(alpha = 0.65f))
            }
            "olive_minimal" -> {
                drawLine(
                    color = accentColor.copy(alpha = 0.35f),
                    start = Offset(size.width * 0.08f, size.height * 0.14f),
                    end = Offset(size.width * 0.92f, size.height * 0.14f),
                    strokeWidth = 2f
                )
                drawCircle(accentColor.copy(alpha = 0.16f), radius = size.minDimension * 0.30f, center = Offset(size.width * 0.92f, size.height * 0.08f), style = Stroke(2f))
                drawCircle(accentColor.copy(alpha = 0.12f), radius = size.minDimension * 0.20f, center = Offset(size.width * 0.92f, size.height * 0.08f), style = Stroke(2f))
            }
        }
    }
}

private fun DrawScope.drawCrescentMoon(
    center: Offset,
    radius: Float,
    color: Color,
    @Suppress("UNUSED_PARAMETER") cutoutColor: Color
) {
    // Pure vector crescent path (no PorterDuff clear needed — safe on every GPU layer)
    val path = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }
    val inner = Path().apply {
        val innerR = radius * 0.80f
        val offsetX = radius * 0.34f
        val offsetY = -radius * 0.16f
        addOval(
            androidx.compose.ui.geometry.Rect(
                center.x + offsetX - innerR,
                center.y + offsetY - innerR,
                center.x + offsetX + innerR,
                center.y + offsetY + innerR
            )
        )
    }
    val crescent = Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, path, inner)
    drawPath(crescent, color = color)
}

private fun DrawScope.drawLantern(
    topCenter: Offset,
    chainLen: Float,
    lanternHeight: Float,
    color: Color
) {
    val bodyTop = topCenter.y + chainLen
    val w = lanternHeight * 0.52f
    // Hanging chain
    drawLine(color, start = topCenter, end = Offset(topCenter.x, bodyTop), strokeWidth = 2.2f, cap = StrokeCap.Round)
    // Cap dome
    val capPath = Path().apply {
        moveTo(topCenter.x - w * 0.35f, bodyTop + lanternHeight * 0.20f)
        quadraticTo(topCenter.x, bodyTop - lanternHeight * 0.04f, topCenter.x + w * 0.35f, bodyTop + lanternHeight * 0.20f)
        close()
    }
    drawPath(capPath, color = color)
    // Body hexagon
    val bodyPath = Path().apply {
        moveTo(topCenter.x - w * 0.35f, bodyTop + lanternHeight * 0.20f)
        lineTo(topCenter.x + w * 0.35f, bodyTop + lanternHeight * 0.20f)
        lineTo(topCenter.x + w * 0.45f, bodyTop + lanternHeight * 0.72f)
        lineTo(topCenter.x, bodyTop + lanternHeight * 0.96f)
        lineTo(topCenter.x - w * 0.45f, bodyTop + lanternHeight * 0.72f)
        close()
    }
    drawPath(bodyPath, color = color.copy(alpha = color.alpha * 0.45f))
    drawPath(bodyPath, color = color, style = Stroke(width = 2.2f))
    // Warm glow core
    drawCircle(
        color = color.copy(alpha = 0.85f),
        radius = w * 0.16f,
        center = Offset(topCenter.x, bodyTop + lanternHeight * 0.50f)
    )
}

private fun DrawScope.drawRubElHizb(center: Offset, outerSize: Float, color: Color) {
    val half = outerSize / 2f
    val stroke = Stroke(width = 2.2f)
    drawRect(color, topLeft = Offset(center.x - half, center.y - half), size = Size(outerSize, outerSize), style = stroke)
    rotate(degrees = 45f, pivot = center) {
        drawRect(color, topLeft = Offset(center.x - half, center.y - half), size = Size(outerSize, outerSize), style = stroke)
    }
    drawCircle(color, radius = outerSize * 0.22f, center = center, style = stroke)
}

private fun DrawScope.drawSparkStar(center: Offset, radius: Float, color: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.30f, center.y - radius * 0.30f)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + radius * 0.30f, center.y + radius * 0.30f)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.30f, center.y + radius * 0.30f)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - radius * 0.30f, center.y - radius * 0.30f)
        close()
    }
    drawPath(p, color = color)
}

/**
 * Interactive miniature preview showing how a seasonal theme will transform the Home Hero,
 * greeting message, special occasion card, motifs, typography, and Navigation Bar before publishing.
 */
@Composable
fun SeasonPreviewCard(
    season: IslamicSeasonDoc,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = parseSeasonColor(season.primaryHex, Color(0xFF0B6E4F))
    val secondary = parseSeasonColor(season.secondaryHex, Color(0xFFD4AF37))
    val bgLight = parseSeasonColor(season.backgroundLightHex, Color(0xFFFAF8F2))
    val rawTextLight = parseSeasonColor(season.textPrimaryLightHex, Color(0xFF1A1F1C))
    val textLight = if (IslamicSeasonResolver.contrastRatio(season.textPrimaryLightHex, season.backgroundLightHex) >= 4.5) {
        rawTextLight
    } else Color(0xFF1A1F1C)
    val heroStart = parseSeasonColor(season.heroStartHex, Color(0xFF062B20))
    val heroEnd = parseSeasonColor(season.heroEndHex, Color(0xFF0B6E4F))
    val ff = seasonFontFamily(season.fontFamilyKey)
    val scale = season.fontScale.toFloat().coerceIn(0.85f, 1.30f)
    val cornerDp = when (season.cardStyle) {
        "bordered" -> 14.dp
        "elevated" -> 22.dp
        else -> 20.dp
    }

    Surface(
        shape = RoundedCornerShape(cornerDp),
        color = bgLight,
        tonalElevation = if (season.cardStyle == "elevated") 4.dp else 0.dp,
        shadowElevation = if (season.cardStyle == "elevated") 4.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (season.cardStyle == "bordered") 2.dp else 1.2.dp,
                color = secondary.copy(alpha = 0.65f),
                shape = RoundedCornerShape(cornerDp)
            )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Mock Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(heroStart, heroEnd)))
            ) {
                if (season.bannerImageUrl.startsWith("https://", ignoreCase = true)) {
                    AsyncImage(
                        model = season.bannerImageUrl,
                        contentDescription = season.nameEn,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(heroStart.copy(alpha = 0.50f), heroEnd.copy(alpha = 0.85f))))
                    )
                }
                SeasonMotifOverlay(
                    motifStyle = season.motifStyle,
                    accentColor = secondary,
                    animationStyle = season.animationStyle,
                    modifier = Modifier.fillMaxSize()
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) season.greetingAr.ifBlank { season.nameAr } else season.greetingEn.ifBlank { season.nameEn },
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = (11f * scale).sp,
                            color = secondary,
                            fontFamily = ff,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (season.logoUrl.startsWith("https://", ignoreCase = true)) {
                            AsyncImage(
                                model = season.logoUrl,
                                contentDescription = season.nameEn,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, secondary, CircleShape)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (isArabic) season.nameAr else season.nameEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = (16f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontFamily = ff,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isArabic) "معاينة التصميم المباشرة" else "Live Theme Preview",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            // Mock Special Occasion Card
            val cardTitle = if (isArabic) season.cardTitleAr else season.cardTitleEn
            val cardBody = if (isArabic) season.cardBodyAr else season.cardBodyEn
            if (cardTitle.isNotBlank() || cardBody.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = primary.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth().border(1.dp, secondary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(cardTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = primary, fontFamily = ff, maxLines = 1)
                        Text(cardBody, style = MaterialTheme.typography.labelSmall, color = textLight.copy(alpha = 0.88f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Mock Nav Bar reflecting navStyle
            val navBg = when (season.navStyle) {
                "accent_bar" -> primary
                "floating_pill" -> Color.White
                else -> bgLight
            }
            val navTint = if (season.navStyle == "accent_bar") Color.White else primary
            val navShape = if (season.navStyle == "floating_pill") RoundedCornerShape(50) else RoundedCornerShape(12.dp)
            Surface(
                shape = navShape,
                color = navBg,
                tonalElevation = if (season.navStyle == "floating_pill") 4.dp else 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (season.navStyle == "floating_pill") Modifier.border(1.dp, secondary.copy(alpha = 0.5f), navShape)
                        else Modifier
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(Icons.Filled.Home, Icons.Filled.MenuBook, Icons.Filled.Mosque, Icons.Filled.AutoAwesome, Icons.Filled.MoreHoriz).forEachIndexed { i, ic ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (i == 0) secondary.copy(alpha = 0.30f) else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(ic, contentDescription = null, tint = if (i == 0) (if (season.navStyle == "accent_bar") secondary else primary) else navTint.copy(alpha = 0.55f), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
