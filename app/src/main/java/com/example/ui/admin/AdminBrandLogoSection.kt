package com.example.ui.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.BrandLogoConfig
import com.example.model.BrandLogoStore
import com.example.model.LogoAnimationSpeed
import com.example.model.LogoAnimationStyle
import com.example.ui.MainViewModel
import com.example.ui.NoorAnimatedLogo
import com.example.ui.NoorBrandLoadingIndicator
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Gold300
import java.io.File
import kotlin.math.roundToInt

/**
 * Isolated Luxury Admin section: «إدارة الشعار المتحرك»
 * Complete control over animation enable/disable, style, speed, splash duration, glow intensity,
 * calm repeat, vector vs classic vs custom logo upload (zero-permission Photo Picker),
 * live preview with replay, default restore, and DB-confirmed Firestore save.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminBrandLogoSection(
    viewModel: MainViewModel,
    isAr: Boolean
) {
    val context = LocalContext.current
    val remoteConfig by viewModel.brandLogoConfigFlow.collectAsStateWithLifecycle()

    var draft by remember { mutableStateOf(remoteConfig) }
    var replayKey by remember { mutableIntStateOf(0) }
    var isSaving by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<AdminFeedbackMessage?>(null) }

    LaunchedEffect(remoteConfig.configVersion) {
        if (!isSaving) draft = remoteConfig
    }

    // Zero-permission Android Photo Picker for custom logo preview & local replacement
    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val dest = File(context.filesDir, "custom_brand_logo.png")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            if (dest.exists() && dest.length() > 0L) {
                draft = draft.copy(customLogoLocalPath = dest.absolutePath)
                replayKey++
                feedback = AdminFeedbackMessage(
                    text = if (isAr) "تم تحميل الشعار المخصص للمعاينة الفورية — اضغط «حفظ الإعدادات» أو ارفع رابط HTTPS لنشره لجميع الأجهزة."
                    else "Custom logo loaded for preview.",
                    type = AdminFeedbackType.INFO
                )
            }
        }.onFailure { err ->
            feedback = AdminFeedbackMessage(
                text = err.localizedMessage ?: if (isAr) "تعذّر قراءة صورة الشعار." else "Failed to load image.",
                type = AdminFeedbackType.ERROR
            )
        }
    }

    val hasUnsavedChanges = draft.animationEnabled != remoteConfig.animationEnabled ||
        draft.styleKey != remoteConfig.styleKey ||
        draft.speedKey != remoteConfig.speedKey ||
        draft.splashDurationMs != remoteConfig.splashDurationMs ||
        draft.glowIntensity != remoteConfig.glowIntensity ||
        draft.repeatCalmly != remoteConfig.repeatCalmly ||
        draft.useVectorEmblem != remoteConfig.useVectorEmblem ||
        draft.customLogoUrl != remoteConfig.customLogoUrl ||
        draft.customLogoLocalPath != remoteConfig.customLogoLocalPath

    fun saveConfig() {
        if (isSaving) return
        if (draft.customLogoUrl.isNotBlank() && draft.safeCustomLogoUrl() == null) {
            feedback = AdminFeedbackMessage(
                text = if (isAr) "رابط الشعار المخصص يجب أن يبدأ بـ https://" else "Custom logo URL must start with https://",
                type = AdminFeedbackType.WARNING
            )
            return
        }
        isSaving = true
        feedback = null
        // Save local file reference immediately on this device while confirming cloud config in Firestore
        BrandLogoStore.applyLocal(draft)
        viewModel.saveBrandLogoConfigAdmin(draft.normalized()) { ok, confirmed, err ->
            isSaving = false
            feedback = if (ok && confirmed != null) {
                draft = confirmed
                AdminFeedbackMessage(
                    text = if (isAr) "تم تأكيد حفظ إعدادات الشعار المتحرك (v${confirmed.configVersion}) في Firestore."
                    else "Logo settings saved (v${confirmed.configVersion}).",
                    type = AdminFeedbackType.SUCCESS
                )
            } else {
                AdminFeedbackMessage(
                    text = err ?: if (isAr) "تم الحفظ محلياً فقط — تعذّر التحديث في السحابة." else "Saved locally only.",
                    type = AdminFeedbackType.ERROR
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminColors.Canvas)
            .testTag("admin_brand_logo_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { AdminFeedbackBanner(message = feedback, onDismiss = { feedback = null }) }

        item {
            AdminSectionCard(goldBorder = true) {
                AdminToolbarHeader(
                    icon = Icons.Filled.AutoAwesome,
                    title = if (isAr) "إدارة الشعار المتحرك الفاخر" else "Animated Brand Logo Manager",
                    subtitle = if (isAr) "تحكم كامل بتصميم الشعار وحركته وشدة التوهج ومدة البداية مع معاينة فورية قبل الاعتماد"
                    else "Control emblem style, motion, glow, splash timing, and custom logo upload with live preview",
                    badgeText = "v${remoteConfig.configVersion}",
                    trailing = {
                        AdminOutlinedActionButton(
                            text = if (isAr) "استعادة" else "Restore",
                            icon = Icons.Filled.Restore,
                            onClick = { confirmReset = true },
                            modifier = Modifier.testTag("admin_logo_restore_btn")
                        )
                    }
                )
            }
        }

        // Dual Live Preview (Splash / Hero + Compact Loading Badge)
        item {
            AdminSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, tint = AdminColors.EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isAr) "معاينة حية قبل الاعتماد" else "Live Preview",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    AdminOutlinedActionButton(
                        text = if (isAr) "إعادة الحركة" else "Replay",
                        icon = Icons.Filled.Replay,
                        onClick = { replayKey++ },
                        modifier = Modifier.testTag("admin_logo_replay_btn")
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.verticalGradient(listOf(Emerald950, Emerald900, Emerald950)))
                        .padding(vertical = 26.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    NoorAnimatedLogo(
                        config = draft,
                        emblemSize = 140.dp,
                        showTitle = true,
                        showEnglishSubtitle = true,
                        titleFontFamily = AmiriFontFamily,
                        titleFontSize = 36.sp,
                        titleColor = Gold300,
                        subtitleColor = Color(0xFFD9EDE5),
                        replayKey = replayKey,
                        isArabic = isAr,
                        modifier = Modifier.testTag("admin_logo_live_preview")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NoorBrandLoadingIndicator(
                        label = if (isAr) "معاينة أيقونة التحميل" else "Loading indicator preview",
                        config = draft,
                        size = 56.dp
                    )
                }
            }
        }

        // Motion & Timing Controls
        item {
            AdminSectionCard {
                Text(
                    text = if (isAr) "إعدادات الحركة والتوقيت والإضاءة" else "Motion, Timing & Glow",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (isAr) "تشغيل حركة الشعار" else "Enable Logo Animation", fontWeight = FontWeight.SemiBold)
                        Text(
                            if (isAr) "عند التعطيل (أو تفعيل تقليل الحركة بالجهاز) يظهر الشعار ثابتاً بجودة عالية"
                            else "Displays crisp static emblem when disabled or reduced motion is active",
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminColors.InkSecondary
                        )
                    }
                    Switch(
                        checked = draft.animationEnabled,
                        onCheckedChange = { draft = draft.copy(animationEnabled = it); replayKey++ },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AdminColors.EmeraldPrimary),
                        modifier = Modifier.testTag("admin_logo_enabled_switch")
                    )
                }

                Text(if (isAr) "نمط الحركة" else "Animation Style", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LogoAnimationStyle.entries.forEach { st ->
                        FilterChip(
                            selected = draft.style == st,
                            onClick = { draft = draft.copy(styleKey = st.key); replayKey++ },
                            label = { Text(if (isAr) st.labelAr else st.labelEn) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.EmeraldPrimary, selectedLabelColor = Color.White),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text(if (isAr) "سرعة الحركة" else "Speed", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    LogoAnimationSpeed.entries.forEach { sp ->
                        FilterChip(
                            selected = draft.speed == sp,
                            onClick = { draft = draft.copy(speedKey = sp.key); replayKey++ },
                            label = { Text(if (isAr) sp.labelAr else sp.labelEn, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.EmeraldPrimary, selectedLabelColor = Color.White),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (isAr) "مدة ظهور شاشة البداية (Splash)" else "Splash Duration", fontWeight = FontWeight.SemiBold)
                        Text("${draft.splashDurationMs} ms", color = AdminColors.EmeraldPrimary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = draft.splashDurationMs.toFloat(),
                        onValueChange = { draft = draft.copy(splashDurationMs = (it / 50f).roundToInt() * 50) },
                        valueRange = 800f..4000f,
                        colors = SliderDefaults.colors(thumbColor = AdminColors.GoldPrimary, activeTrackColor = AdminColors.EmeraldPrimary)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (isAr) "شدة الإضاءة والتوهج الذهبي" else "Golden Glow Intensity", fontWeight = FontWeight.SemiBold)
                        Text("${(draft.glowIntensity * 100).roundToInt()}%", color = AdminColors.EmeraldPrimary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = draft.glowIntensity,
                        onValueChange = { draft = draft.copy(glowIntensity = it) },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = AdminColors.GoldPrimary, activeTrackColor = AdminColors.EmeraldPrimary)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isAr) "تكرار اللمعان والحركة بهدوء" else "Calm Ambient Repeat", fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = draft.repeatCalmly,
                        onCheckedChange = { draft = draft.copy(repeatCalmly = it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AdminColors.EmeraldPrimary)
                    )
                }
            }
        }

        // Emblem Source & Custom Upload
        item {
            AdminSectionCard {
                Text(
                    text = if (isAr) "مصدر الشعار واستبداله" else "Emblem Source & Replacement",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = draft.useVectorEmblem && draft.customLogoLocalPath.isBlank() && draft.customLogoUrl.isBlank(),
                        onClick = {
                            draft = draft.copy(useVectorEmblem = true, customLogoLocalPath = "", customLogoUrl = "")
                            replayKey++
                        },
                        label = { Text(if (isAr) "الشعار الإسلامي الفاخر (دقة فائقة)" else "Luxury Vector Emblem") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.EmeraldPrimary, selectedLabelColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = !draft.useVectorEmblem && draft.customLogoLocalPath.isBlank() && draft.customLogoUrl.isBlank(),
                        onClick = {
                            draft = draft.copy(useVectorEmblem = false, customLogoLocalPath = "", customLogoUrl = "")
                            replayKey++
                        },
                        label = { Text(if (isAr) "الشعار الكلاسيكي المدمج" else "Classic Bundled Logo") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AdminColors.EmeraldPrimary, selectedLabelColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminOutlinedActionButton(
                        text = if (isAr) "اختيار شعار جديد من الجهاز" else "Upload New Logo",
                        icon = Icons.Filled.Image,
                        onClick = {
                            logoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("admin_logo_pick_image_btn")
                    )
                    if (draft.customLogoLocalPath.isNotBlank()) {
                        TextButton(onClick = { draft = draft.copy(customLogoLocalPath = ""); replayKey++ }) {
                            Text(if (isAr) "إزالة الصورة" else "Clear")
                        }
                    }
                }

                OutlinedTextField(
                    value = draft.customLogoUrl,
                    onValueChange = { draft = draft.copy(customLogoUrl = it) },
                    label = { Text(if (isAr) "رابط شعار سحابي HTTPS (اختياري للنشر لكل الأجهزة)" else "HTTPS Logo URL (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasUnsavedChanges) {
                        TextButton(onClick = { draft = remoteConfig; replayKey++ }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (isAr) "تراجع" else "Discard")
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    AdminActionButton(
                        text = if (isSaving) (if (isAr) "جارٍ الحفظ..." else "Saving...") else (if (isAr) "حفظ واعتماد الشعار" else "Save & Publish"),
                        icon = Icons.Filled.Save,
                        enabled = !isSaving && hasUnsavedChanges,
                        onClick = { saveConfig() },
                        modifier = Modifier.testTag("admin_logo_save_btn")
                    )
                }
            }
        }
    }

    if (confirmReset) {
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) "التصميم الافتراضي للشعار" else "Default Logo Design",
            title = if (isAr) "استعادة التصميم الافتراضي" else "Restore Default Logo",
            message = if (isAr) "سيتم إرجاع الشعار الإسلامي الفاخر (الأخضر الزمردي والذهبي) وجميع إعدادات الحركة للوضع الافتراضي."
            else "Restores the default luxury Emerald & Gold emblem and animation timings.",
            confirmLabel = if (isAr) "استعادة الآن" else "Restore",
            onConfirm = {
                confirmReset = false
                draft = BrandLogoConfig.default()
                replayKey++
                feedback = AdminFeedbackMessage(
                    text = if (isAr) "تمت استعادة الإعدادات الافتراضية للمعاينة — اضغط «حفظ واعتماد الشعار» لتأكيد النشر."
                    else "Default settings restored for preview — tap Save to publish.",
                    type = AdminFeedbackType.INFO
                )
            },
            onDismiss = { confirmReset = false }
        )
    }
}
