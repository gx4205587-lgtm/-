package com.example.ui.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.IslamicSeasonDoc
import com.example.model.IslamicSeasonResolver
import com.example.ui.SeasonMotifOverlay
import com.example.ui.appStrings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.parseSeasonColor
import com.example.ui.theme.seasonFontFamily
import java.util.Locale

/**
 * Interactive miniature phone preview switching live across Home, Mushaf, Azkar, and Settings
 * with Light/Dark polarity toggle so Admins can inspect contrast & script safety before publishing.
 */
@Composable
fun LiveThemePhonePreview(
    season: IslamicSeasonDoc,
    isArabic: Boolean,
    modifier: Modifier = Modifier,
    localBannerPreviewUri: Uri? = null
) {
    var previewScreen by remember { mutableIntStateOf(0) } // 0=Home, 1=Mushaf, 2=Azkar, 3=Settings
    var previewDark by remember(season.preferredDarkMode) {
        mutableStateOf(season.preferredDarkMode == "dark")
    }

    val safeSeason = remember(season) { IslamicSeasonResolver.sanitizeSeasonForUi(season) }
    val primary = parseSeasonColor(safeSeason.primaryHex, Color(0xFF0B6E4F))
    val secondary = parseSeasonColor(safeSeason.secondaryHex, Color(0xFFD4AF37))
    val bgLight = parseSeasonColor(safeSeason.backgroundLightHex, Color(0xFFFAF8F2))
    val bgDark = parseSeasonColor(safeSeason.backgroundDarkHex, Color(0xFF071A14))
    val bg = if (previewDark) bgDark else bgLight

    val textRawLight = parseSeasonColor(safeSeason.textPrimaryLightHex, Color(0xFF1A1F1C))
    val textRawDark = parseSeasonColor(safeSeason.textPrimaryDarkHex, Color(0xFFEDF5F1))
    val fg = if (previewDark) {
        if (IslamicSeasonResolver.contrastRatio(safeSeason.textPrimaryDarkHex, safeSeason.backgroundDarkHex) >= 4.5) textRawDark
        else Color(0xFFEDF5F1)
    } else {
        if (IslamicSeasonResolver.contrastRatio(safeSeason.textPrimaryLightHex, safeSeason.backgroundLightHex) >= 4.5) textRawLight
        else Color(0xFF1A1F1C)
    }
    val heroStart = parseSeasonColor(safeSeason.heroStartHex, Color(0xFF062B20))
    val heroEnd = parseSeasonColor(safeSeason.heroEndHex, Color(0xFF0B6E4F))
    val ff = seasonFontFamily(safeSeason.fontFamilyKey)
    val scale = safeSeason.fontScale.toFloat().coerceIn(0.85f, 1.30f)
    val cornerDp = when (safeSeason.cardStyle) {
        "bordered" -> 12.dp
        "elevated" -> 20.dp
        else -> 16.dp
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Screen switcher & Light/Dark toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf(
                    "home" to (if (isArabic) "الرئيسية" else "Home"),
                    "mushaf" to (if (isArabic) "المصحف" else "Mushaf"),
                    "azkar" to (if (isArabic) "الأذكار" else "Azkar"),
                    "settings" to (if (isArabic) "الإعدادات" else "Settings")
                )
                tabs.forEachIndexed { idx, (key, label) ->
                    FilterChip(
                        selected = previewScreen == idx,
                        onClick = { previewScreen = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("preview_tab_$key")
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .clickable { previewDark = !previewDark }
                    .testTag("preview_polarity_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (previewDark) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                        contentDescription = if (isArabic) "تبديل فاتح أو داكن" else "Toggle preview light or dark",
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (previewDark) (if (isArabic) "داكن" else "Dark") else (if (isArabic) "فاتح" else "Light"),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        // Phone bezel frame
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = bg,
            tonalElevation = 2.dp,
            border = BorderStroke(2.5.dp, Color(0xFF2B312E)),
            modifier = Modifier.fillMaxWidth().testTag("live_phone_preview_frame")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Notch pill
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(64.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(fg.copy(alpha = 0.22f))
                )

                when (previewScreen) {
                    0 -> { // Home
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(106.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Brush.verticalGradient(listOf(heroStart, heroEnd)))
                        ) {
                            val bannerModel: Any? = localBannerPreviewUri
                                ?: safeSeason.bannerImageUrl.takeIf { it.startsWith("https://", ignoreCase = true) }
                            if (bannerModel != null) {
                                AsyncImage(
                                    model = bannerModel,
                                    contentDescription = safeSeason.nameEn,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    Modifier.fillMaxSize().background(
                                        Brush.verticalGradient(listOf(heroStart.copy(alpha = 0.55f), heroEnd.copy(alpha = 0.85f)))
                                    )
                                )
                            }
                            SeasonMotifOverlay(
                                motifStyle = safeSeason.motifStyle,
                                accentColor = secondary,
                                animationStyle = safeSeason.animationStyle,
                                modifier = Modifier.fillMaxSize()
                            )
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isArabic) safeSeason.greetingAr.ifBlank { safeSeason.nameAr }
                                        else safeSeason.greetingEn.ifBlank { safeSeason.nameEn },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = (11f * scale).sp,
                                        color = secondary,
                                        fontFamily = ff,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (safeSeason.logoUrl.startsWith("https://", ignoreCase = true)) {
                                        AsyncImage(
                                            model = safeSeason.logoUrl,
                                            contentDescription = safeSeason.nameEn,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(24.dp).clip(CircleShape).border(1.dp, secondary, CircleShape)
                                        )
                                    }
                                }
                                Text(
                                    text = if (isArabic) safeSeason.nameAr else safeSeason.nameEn,
                                    fontSize = (16f * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontFamily = ff,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(cornerDp),
                            color = primary.copy(alpha = if (previewDark) 0.22f else 0.10f),
                            border = BorderStroke(if (safeSeason.cardStyle == "bordered") 1.5.dp else 1.dp, secondary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = (if (isArabic) safeSeason.cardTitleAr else safeSeason.cardTitleEn)
                                        .ifBlank { if (isArabic) "نور الهجرين — الرئيسية" else "Noor Al-Hijrain Home" },
                                    fontFamily = ff,
                                    fontSize = (13f * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (previewDark) secondary else primary
                                )
                                Text(
                                    text = (if (isArabic) safeSeason.cardBodyAr else safeSeason.cardBodyEn)
                                        .ifBlank { if (isArabic) "مواقيت الصلاة، ورد التلاوة اليومي، والأذكار" else "Prayer times, daily Quran reading, and Azkar" },
                                    fontSize = (11f * scale).sp,
                                    color = fg.copy(alpha = 0.88f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    1 -> { // Mushaf (strict contrast preservation showcase)
                        val paperBg = if (previewDark) Color(0xFF141917) else Color(0xFFFFFBF2)
                        val paperInk = if (previewDark) Color(0xFFF3EFE6) else Color(0xFF1C1917)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Top bar + 2dp seasonal accent indicator
                            Surface(
                                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                                color = if (previewDark) Color(0xFF1A221E) else Color.White,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("سُورَةُ ٱلْفَاتِحَةِ", fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold, color = paperInk, fontSize = 14.sp)
                                    Text(if (isArabic) "الصفحة ١" else "Page 1", style = MaterialTheme.typography.labelSmall, color = primary)
                                }
                            }
                            Box(Modifier.fillMaxWidth().height(2.5.dp).background(secondary))
                            Surface(
                                shape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp),
                                color = paperBg,
                                border = BorderStroke(1.dp, secondary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().testTag("preview_mushaf_paper")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "بِسْمِ اللَّهِ الرَّحْمَـٰنِ الرَّحِيمِ",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = paperInk,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ ۝١ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ ۝٢",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 18.sp,
                                        color = paperInk,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (isArabic) "تباين المصحف محفوظ تلقائياً لراحة القراءة" else "Mushaf contrast is strictly preserved",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = paperInk.copy(alpha = 0.65f)
                                    )
                                }
                            }
                        }
                    }

                    2 -> { // Azkar
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.horizontalGradient(listOf(heroStart, heroEnd)))
                            ) {
                                SeasonMotifOverlay(safeSeason.motifStyle, secondary, Modifier.fillMaxSize(), safeSeason.animationStyle)
                                Text(
                                    text = if (isArabic) "أذكار الصباح والمساء" else "Daily Azkar",
                                    fontFamily = ff,
                                    fontSize = (18f * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = secondary,
                                    modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 14.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(cornerDp),
                                color = primary.copy(alpha = if (previewDark) 0.18f else 0.08f),
                                border = BorderStroke(1.dp, secondary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = (15f * scale).sp,
                                        color = fg,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(shape = CircleShape, color = primary) {
                                        Text("١٠٠", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                            }
                        }
                    }

                    else -> { // Settings
                        Surface(
                            shape = RoundedCornerShape(cornerDp),
                            color = primary.copy(alpha = if (previewDark) 0.16f else 0.07f),
                            border = BorderStroke(1.dp, fg.copy(alpha = 0.18f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isArabic) "مظهر التطبيق" else "App Appearance",
                                    fontFamily = ff,
                                    fontSize = (14f * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = fg
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(shape = RoundedCornerShape(50), color = primary) {
                                        Text(
                                            text = if (isArabic) "تلقائي" else "Auto",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = Color.Transparent, border = BorderStroke(1.dp, secondary)) {
                                        Text(
                                            text = if (isArabic) "يدوي" else "Manual",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = fg,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Mock Nav Bar reflecting navStyle
                val navBg = when (safeSeason.navStyle) {
                    "accent_bar" -> primary
                    "floating_pill" -> if (previewDark) Color(0xFF14241E) else Color.White
                    else -> bg
                }
                val navTint = if (safeSeason.navStyle == "accent_bar") Color.White else primary
                val navShape = if (safeSeason.navStyle == "floating_pill") RoundedCornerShape(50) else RoundedCornerShape(12.dp)
                Surface(
                    shape = navShape,
                    color = navBg,
                    tonalElevation = if (safeSeason.navStyle == "floating_pill") 4.dp else 0.dp,
                    border = if (safeSeason.navStyle == "floating_pill") BorderStroke(1.dp, secondary.copy(alpha = 0.5f)) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(Icons.Filled.Home, Icons.Filled.MenuBook, Icons.Filled.Mosque, Icons.Filled.AutoAwesome, Icons.Filled.MoreHoriz).forEachIndexed { i, ic ->
                            Box(
                                modifier = Modifier.size(26.dp).clip(CircleShape)
                                    .background(if (i == previewScreen.coerceAtMost(4)) secondary.copy(alpha = 0.28f) else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    ic,
                                    contentDescription = null,
                                    tint = if (i == previewScreen.coerceAtMost(4)) (if (safeSeason.navStyle == "accent_bar") secondary else primary) else navTint.copy(alpha = 0.55f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeasonQuickPreviewSheet(
    season: IslamicSeasonDoc,
    allSeasons: List<IslamicSeasonDoc>,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onPublishNow: () -> Unit,
    onEdit: () -> Unit = {},
    isUserPreview: Boolean = false
) {
    val strings = appStrings()
    val contrastReport = remember(season) { IslamicSeasonResolver.validateThemeReadability(season) }
    val conflicts = remember(season, allSeasons) { IslamicSeasonResolver.detectScheduleConflicts(season, allSeasons) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isArabic) "معاينة حية: ${season.nameAr}" else "Live Preview: ${season.nameEn}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth().testTag("preview_local_only_badge")
            ) {
                Text(
                    text = if (isUserPreview) {
                        if (isArabic) "معاينة محلية على جهازك فقط قبل التطبيق" else "Local preview on your device only"
                    } else {
                        if (isArabic) "معاينة محلية فقط — لم يتم نشر هذا الثيم للمستخدمين بعد" else "Local preview only — not yet published to users"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            LiveThemePhonePreview(season = season, isArabic = isArabic)

            ContrastAndConflictSummaryCard(
                contrastReport = contrastReport,
                conflicts = conflicts,
                isArabic = isArabic
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onPublishNow,
                    modifier = Modifier.weight(1f).testTag(if (isUserPreview) "preview_apply_theme_btn" else "preview_publish_now_btn")
                ) {
                    Text(
                        if (isUserPreview) {
                            if (isArabic) "تطبيق الثيم الآن" else "Apply Theme"
                        } else {
                            if (isArabic) "نشر وتطبيق الآن" else "Publish Now"
                        }
                    )
                }
                if (!isUserPreview) {
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier.weight(0.7f)
                    ) { Text(if (isArabic) "تعديل" else "Edit") }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(0.6f)
                ) { Text(strings.closeBtn) }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ContrastAndConflictSummaryCard(
    contrastReport: com.example.model.ThemeContrastReport,
    conflicts: List<IslamicSeasonDoc>,
    isArabic: Boolean
) {
    val ok = contrastReport.isValid && conflicts.isEmpty()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (ok) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, if (ok) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isArabic) {
                        "تباين الفاتح ${String.format(Locale.US, "%.1f", contrastReport.lightTextContrast)}:1 • الداكن ${String.format(Locale.US, "%.1f", contrastReport.darkTextContrast)}:1"
                    } else {
                        "Contrast Light ${String.format(Locale.US, "%.1f", contrastReport.lightTextContrast)}:1 • Dark ${String.format(Locale.US, "%.1f", contrastReport.darkTextContrast)}:1"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            (if (isArabic) contrastReport.warningsAr else contrastReport.warningsEn).forEach { w ->
                Text("• $w", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
            if (conflicts.isNotEmpty()) {
                val names = conflicts.joinToString(", ") { if (isArabic) it.nameAr else it.nameEn }
                Text(
                    text = if (isArabic) "تعارض تواريخ مع: $names (الأعلى أولوية يفوز تلقائياً)" else "Date overlap with: $names (higher priority wins)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeasonEditorSheet(
    initial: IslamicSeasonDoc,
    allSeasons: List<IslamicSeasonDoc>,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (IslamicSeasonDoc) -> Unit,
    onPublishNow: ((IslamicSeasonDoc) -> Unit)? = null
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    var localBannerPreviewUri by remember(initial) { mutableStateOf<Uri?>(null) }
    val bannerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            localBannerPreviewUri = uri
        }
    }
    var priorityText by remember(initial) { mutableStateOf(initial.priority.toString()) }
    var hijriMonthText by remember(initial) { mutableStateOf(if (initial.hijriMonth > 0) initial.hijriMonth.toString() else "") }
    var hijriStartText by remember(initial) { mutableStateOf(if (initial.hijriStartDay > 0) initial.hijriStartDay.toString() else "") }
    var hijriEndText by remember(initial) { mutableStateOf(if (initial.hijriEndDay > 0) initial.hijriEndDay.toString() else "") }

    val contrastReport = remember(draft) { IslamicSeasonResolver.validateThemeReadability(draft) }
    val conflicts = remember(draft, allSeasons) { IslamicSeasonResolver.detectScheduleConflicts(draft, allSeasons) }

    val quickPalettes = listOf(
        Triple("أخضر وذهبي", listOf("#065F46", "#D4AF37", "#F7FBF8", "#051912", "#043927", "#0B6E4F", "#0C2119", "#EDF7F2"), "stars_geometric"),
        Triple("نهاري", listOf("#0F766E", "#C99A2E", "#FFFFFF", "#101B18", "#0D5C56", "#149085", "#142420", "#F0F7F5"), "olive_minimal"),
        Triple("رمضان", listOf("#1B3B6F", "#E5B94C", "#F4F6FB", "#081224", "#0B1D3A", "#1E4B7A", "#10203B", "#EDF3FC"), "crescent_lanterns"),
        Triple("ليلة القدر", listOf("#3B2B72", "#F4CE6A", "#F5F3FB", "#080614", "#120D2E", "#382673", "#1A1336", "#F3EFFF"), "crescent_lanterns"),
        Triple("الفطر", listOf("#0E7490", "#F0B429", "#F1FAFC", "#061C24", "#083A4B", "#12859E", "#0C2933", "#E9F8FB"), "crescent_lanterns"),
        Triple("الأضحى", listOf("#7A283B", "#DFB14B", "#FBF6F4", "#1C0B10", "#4B1422", "#8A3447", "#2B1017", "#FBF1F3"), "kaaba_rays"),
        Triple("الحج", listOf("#2A2A2E", "#D4AF37", "#F7F6F2", "#0D0D10", "#141418", "#342E22", "#1C1C20", "#F5F3EB"), "kaaba_rays"),
        Triple("الشتوي", listOf("#2C5E8A", "#A8C7E2", "#F2F7FB", "#0A1622", "#183754", "#346A99", "#14273A", "#EAF2FA"), "stars_geometric"),
        Triple("الصيفي", listOf("#B45309", "#F59E0B", "#FFFBF2", "#1C1306", "#78350F", "#C26D11", "#2B1B08", "#FEF3E2"), "olive_minimal"),
        Triple("الجمعة", listOf("#0F5E57", "#D4B15B", "#F3FAF8", "#061A18", "#083B37", "#14726A", "#102825", "#EBF7F5"), "olive_minimal"),
        Triple("قراءة هادئة", listOf("#4A6356", "#B69B66", "#FBF9F4", "#111613", "#2A3D33", "#4A6356", "#1D2420", "#EFECE5"), "none")
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isArabic) "تخصيص ومعاينة الثيم" else "Edit & Preview Theme",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            LiveThemePhonePreview(
                season = draft,
                isArabic = isArabic,
                localBannerPreviewUri = localBannerPreviewUri
            )

            ContrastAndConflictSummaryCard(
                contrastReport = contrastReport,
                conflicts = conflicts,
                isArabic = isArabic
            )

            Text(if (isArabic) "باليت ألوان جاهزة" else "Quick Palettes", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                quickPalettes.forEach { (label, hexes, motif) ->
                    FilterChip(
                        selected = draft.primaryHex.equals(hexes[0], ignoreCase = true),
                        onClick = {
                            draft = draft.copy(
                                primaryHex = hexes[0],
                                secondaryHex = hexes[1],
                                backgroundLightHex = hexes[2],
                                backgroundDarkHex = hexes[3],
                                heroStartHex = hexes[4],
                                heroEndHex = hexes[5],
                                textPrimaryLightHex = hexes[6],
                                textPrimaryDarkHex = hexes[7],
                                motifStyle = motif
                            )
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(value = draft.nameAr, onValueChange = { draft = draft.copy(nameAr = it) }, label = { Text("اسم الثيم / المناسبة (عربي)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = draft.nameEn, onValueChange = { draft = draft.copy(nameEn = it) }, label = { Text("Theme Name (English)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = draft.greetingAr, onValueChange = { draft = draft.copy(greetingAr = it) }, label = { Text("رسالة الترحيب (عربي)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = draft.greetingEn, onValueChange = { draft = draft.copy(greetingEn = it) }, label = { Text("Greeting (English)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = draft.cardTitleAr, onValueChange = { draft = draft.copy(cardTitleAr = it) }, label = { Text("عنوان بطاقة المناسبة (عربي)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = draft.cardBodyAr, onValueChange = { draft = draft.copy(cardBodyAr = it) }, label = { Text("محتوى بطاقة المناسبة (عربي)") }, modifier = Modifier.fillMaxWidth())

            HorizontalDivider()
            Text(if (isArabic) "الجدولة بالتاريخ الهجري/الميلادي والوقت" else "Gregorian / Hijri / Time Schedule", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "both" to (if (isArabic) "ميلادي + هجري" else "Both"),
                    "gregorian" to (if (isArabic) "ميلادي فقط" else "Gregorian"),
                    "hijri" to (if (isArabic) "هجري فقط" else "Hijri"),
                    "friday" to (if (isArabic) "كل جمعة" else "Friday"),
                    "season" to (if (isArabic) "فصل" else "Season"),
                    "manual" to (if (isArabic) "يدوي فقط" else "Manual")
                ).forEach { (k, label) ->
                    FilterChip(
                        selected = draft.seasonDateType == k,
                        onClick = {
                            draft = draft.copy(
                                seasonDateType = k,
                                isWeeklyFriday = (k == "friday")
                            )
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = draft.startDate, onValueChange = { draft = draft.copy(startDate = it.trim()) }, label = { Text("بداية YYYY-MM-DD") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = draft.endDate, onValueChange = { draft = draft.copy(endDate = it.trim()) }, label = { Text("نهاية YYYY-MM-DD") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = draft.startTime, onValueChange = { draft = draft.copy(startTime = it.trim()) }, label = { Text("وقت البدء HH:mm") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = draft.endTime, onValueChange = { draft = draft.copy(endTime = it.trim()) }, label = { Text("وقت الانتهاء HH:mm") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = hijriMonthText,
                    onValueChange = { txt ->
                        hijriMonthText = txt.filter(Char::isDigit).take(2)
                        draft = draft.copy(hijriMonth = (hijriMonthText.toLongOrNull() ?: 0L).coerceIn(0L, 12L))
                    },
                    label = { Text(if (isArabic) "الشهر الهجري 1-12" else "Hijri Month") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = hijriStartText,
                    onValueChange = { txt ->
                        hijriStartText = txt.filter(Char::isDigit).take(2)
                        draft = draft.copy(hijriStartDay = (hijriStartText.toLongOrNull() ?: 0L).coerceIn(0L, 30L))
                    },
                    label = { Text(if (isArabic) "من يوم 1-30" else "Start Day") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = hijriEndText,
                    onValueChange = { txt ->
                        hijriEndText = txt.filter(Char::isDigit).take(2)
                        draft = draft.copy(hijriEndDay = (hijriEndText.toLongOrNull() ?: 0L).coerceIn(0L, 30L))
                    },
                    label = { Text(if (isArabic) "إلى يوم 1-30" else "End Day") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = priorityText,
                    onValueChange = { txt ->
                        priorityText = txt.filter(Char::isDigit).take(4)
                        priorityText.toLongOrNull()?.let { draft = draft.copy(priority = it.coerceIn(0L, 1000L)) }
                    },
                    label = { Text(if (isArabic) "الأولوية (0-1000)" else "Priority (0-1000)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(if (isArabic) "كل جمعة" else "Fridays", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(6.dp))
                    Switch(checked = draft.isWeeklyFriday, onCheckedChange = { draft = draft.copy(isWeeklyFriday = it) })
                }
            }

            HorizontalDivider()
            Text(if (isArabic) "الألوان الكاملة والصور" else "Colors & Verified Media URLs", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = draft.primaryHex, onValueChange = { draft = draft.copy(primaryHex = it) }, label = { Text("Primary #HEX") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = draft.secondaryHex, onValueChange = { draft = draft.copy(secondaryHex = it) }, label = { Text("Accent #HEX") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = draft.backgroundLightHex, onValueChange = { draft = draft.copy(backgroundLightHex = it) }, label = { Text("Bg Light #HEX") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = draft.backgroundDarkHex, onValueChange = { draft = draft.copy(backgroundDarkHex = it) }, label = { Text("Bg Dark #HEX") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = draft.textPrimaryLightHex, onValueChange = { draft = draft.copy(textPrimaryLightHex = it) }, label = { Text("Text Light #HEX") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = draft.textPrimaryDarkHex, onValueChange = { draft = draft.copy(textPrimaryDarkHex = it) }, label = { Text("Text Dark #HEX") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = draft.heroStartHex, onValueChange = { draft = draft.copy(heroStartHex = it) }, label = { Text("Hero Start") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = draft.heroEndHex, onValueChange = { draft = draft.copy(heroEndHex = it) }, label = { Text("Hero End") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft.bannerImageUrl,
                    onValueChange = { draft = draft.copy(bannerImageUrl = it.trim()) },
                    label = { Text(if (isArabic) "رابط صورة خلفية HTTPS (اختياري)" else "Banner HTTPS URL (optional)") },
                    isError = !IslamicSeasonResolver.isValidHttpsUrlOrEmpty(draft.bannerImageUrl),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedButton(
                    onClick = {
                        bannerPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("admin_pick_local_banner_btn")
                ) {
                    Text(if (isArabic) "معاينة صورة" else "Preview")
                }
            }
            Text(
                text = if (localBannerPreviewUri != null) {
                    if (isArabic) "تم اختيار صورة محلية للمعاينة داخل الهاتف أعلاه فقط. لنشر الصورة لكل المستخدمين سحابياً يلزم إدخال رابط HTTPS مباشر أعلاه."
                    else "Local image loaded for preview only above. Cloud distribution requires a direct HTTPS URL above."
                } else {
                    if (isArabic) "اختيار صورة من الجهاز متاح للمعاينة الفورية فقط بدون أذونات تخزين؛ أما التوزيع السحابي لجميع المستخدمين فيعتمد على رابط HTTPS."
                    else "Local Photo Picker is for preview only (zero storage permission); cloud sync uses HTTPS URLs."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = draft.logoUrl,
                onValueChange = { draft = draft.copy(logoUrl = it.trim()) },
                label = { Text("رابط شعار الثيم HTTPS (اختياري)") },
                isError = !IslamicSeasonResolver.isValidHttpsUrlOrEmpty(draft.logoUrl),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Text(if (isArabic) "الزخارف الإسلامية" else "Motifs", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "crescent_lanterns" to (if (isArabic) "هلال وفوانيس" else "Crescent & Lanterns"),
                    "stars_geometric" to (if (isArabic) "نجوم إسلامية" else "Geometric Stars"),
                    "kaaba_rays" to (if (isArabic) "أشعة الكعبة" else "Sacred Rays"),
                    "mosque_arch" to (if (isArabic) "قبة ومسجد" else "Mosque Dome"),
                    "olive_minimal" to (if (isArabic) "هادئ" else "Minimal"),
                    "none" to (if (isArabic) "بدون" else "None")
                ).forEach { (k, label) ->
                    FilterChip(
                        selected = draft.motifStyle == k,
                        onClick = { draft = draft.copy(motifStyle = k) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text(if (isArabic) "شكل البطاقات والحركة والأيقونات" else "Cards, Animations & Polarity", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "rounded" to (if (isArabic) "بطاقات ناعمة" else "Rounded"),
                    "elevated" to (if (isArabic) "بطاقات بارزة" else "Elevated"),
                    "bordered" to (if (isArabic) "بحدود أنيقة" else "Bordered")
                ).forEach { (k, label) ->
                    FilterChip(selected = draft.cardStyle == k, onClick = { draft = draft.copy(cardStyle = k) }, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "gentle" to (if (isArabic) "نبض هادئ" else "Gentle"),
                    "crescent_glow" to (if (isArabic) "توهج هلال" else "Glow"),
                    "sparkles" to (if (isArabic) "نجوم خفيفة" else "Sparkles"),
                    "none" to (if (isArabic) "ثابت بدون حركة" else "Static")
                ).forEach { (k, label) ->
                    FilterChip(selected = draft.animationStyle == k, onClick = { draft = draft.copy(animationStyle = k) }, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "follow" to (if (isArabic) "يتبع المستخدم" else "Follow User"),
                    "light" to (if (isArabic) "تفضيل الفاتح" else "Prefer Light"),
                    "dark" to (if (isArabic) "تفضيل الداكن" else "Prefer Dark")
                ).forEach { (k, label) ->
                    FilterChip(selected = draft.preferredDarkMode == k, onClick = { draft = draft.copy(preferredDarkMode = k) }, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
                }
            }

            Text(if (isArabic) "تصميم شريط التنقل" else "Navigation Bar Style", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "classic" to (if (isArabic) "كلاسيكي" else "Classic"),
                    "floating_pill" to (if (isArabic) "عائم" else "Floating Pill"),
                    "accent_bar" to (if (isArabic) "ملوّن" else "Accent Bar")
                ).forEach { (k, label) ->
                    FilterChip(selected = draft.navStyle == k, onClick = { draft = draft.copy(navStyle = k) }, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
                }
            }

            Text(
                text = if (isArabic) "الخط وحجمه (${String.format(Locale.US, "%.2f", draft.fontScale)}x)" else "Font & Scale (${String.format(Locale.US, "%.2f", draft.fontScale)}x)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("cairo" to "Cairo", "amiri" to "Amiri", "scheherazade" to "Scheherazade").forEach { (k, label) ->
                    FilterChip(selected = draft.fontFamilyKey == k, onClick = { draft = draft.copy(fontFamilyKey = k) }, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
                }
            }
            Slider(
                value = draft.fontScale.toFloat().coerceIn(0.85f, 1.30f),
                onValueChange = { draft = draft.copy(fontScale = it.toDouble()) },
                valueRange = 0.85f..1.30f
            )

            Text(if (isArabic) "وزن الخط العربي" else "Arabic Font Weight", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "normal" to (if (isArabic) "عادي" else "Normal"),
                    "medium" to (if (isArabic) "متوسط" else "Medium"),
                    "bold" to (if (isArabic) "عريض" else "Bold")
                ).forEach { (k, label) ->
                    FilterChip(
                        selected = draft.fontWeightKey == k,
                        onClick = { draft = draft.copy(fontWeightKey = k) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text(
                text = if (isArabic) "استدارة الزوايا (${draft.cornerRadiusDp}dp) • الظلال (${draft.cardElevationDp}dp) • الشفافية (${(draft.cardOpacity * 100).toInt()}%)"
                else "Corners (${draft.cornerRadiusDp}dp) • Elevation (${draft.cardElevationDp}dp) • Opacity (${(draft.cardOpacity * 100).toInt()}%)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            Slider(
                value = draft.cornerRadiusDp.toFloat().coerceIn(8f, 32f),
                onValueChange = { draft = draft.copy(cornerRadiusDp = it.toLong()) },
                valueRange = 8f..32f
            )
            Slider(
                value = draft.cardElevationDp.toFloat().coerceIn(0f, 12f),
                onValueChange = { draft = draft.copy(cardElevationDp = it.toLong()) },
                valueRange = 0f..12f
            )
            Slider(
                value = draft.cardOpacity.toFloat().coerceIn(0.75f, 1f),
                onValueChange = { draft = draft.copy(cardOpacity = it.toDouble()) },
                valueRange = 0.75f..1f
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = draft.cardSurfaceLightHex,
                    onValueChange = { draft = draft.copy(cardSurfaceLightHex = it.trim()) },
                    label = { Text(if (isArabic) "لون البطاقة (نهاري)" else "Card Light Hex") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draft.cardSurfaceDarkHex,
                    onValueChange = { draft = draft.copy(cardSurfaceDarkHex = it.trim()) },
                    label = { Text(if (isArabic) "لون البطاقة (ليلي)" else "Card Dark Hex") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = draft.mushafBgHex,
                    onValueChange = { draft = draft.copy(mushafBgHex = it.trim()) },
                    label = { Text(if (isArabic) "خلفية المصحف" else "Mushaf BG Hex") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draft.prayerCardAccentHex,
                    onValueChange = { draft = draft.copy(prayerCardAccentHex = it.trim()) },
                    label = { Text(if (isArabic) "لون مواقيت الصلاة" else "Prayer Accent") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (isArabic) "تفعيل هذا الثيم" else "Enable Theme", fontWeight = FontWeight.SemiBold)
                Switch(checked = draft.enabled, onCheckedChange = { draft = draft.copy(enabled = it) })
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                val isValidDraft = draft.nameAr.isNotBlank() &&
                    IslamicSeasonResolver.isValidHttpsUrlOrEmpty(draft.bannerImageUrl) &&
                    IslamicSeasonResolver.isValidHttpsUrlOrEmpty(draft.logoUrl)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { if (isValidDraft) onSave(draft) },
                        enabled = isValidDraft,
                        modifier = Modifier.weight(1f).testTag("save_season_btn")
                    ) { Text(if (isArabic) "حفظ التعديلات" else "Save Changes") }
                    if (onPublishNow != null) {
                        Button(
                            onClick = { if (isValidDraft) onPublishNow(draft) },
                            enabled = isValidDraft,
                            modifier = Modifier.weight(1f).testTag("publish_season_editor_btn")
                        ) { Text(if (isArabic) "نشر للجميع" else "Publish All") }
                    }
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
