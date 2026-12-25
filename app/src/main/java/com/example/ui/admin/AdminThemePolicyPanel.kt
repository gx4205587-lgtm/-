package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.IslamicSeasonDoc
import com.example.model.IslamicSeasonPresets
import com.example.model.IslamicThemePolicy

/**
 * Collapsible admin policy card controlling theme priority, user override permissions,
 * forced admin override, guest/registered defaults, dedicated Mushaf theme, seasonal auto-switch,
 * and Hijri moon-sighting offset.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminThemePolicyPanel(
    currentPolicy: IslamicThemePolicy,
    allThemes: List<IslamicSeasonDoc>,
    isAr: Boolean,
    onSavePolicy: (IslamicThemePolicy, (Boolean) -> Unit) -> Unit,
    onRestorePrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(currentPolicy) }
    var isSaving by remember { mutableStateOf(false) }
    var lastSaveFailed by remember { mutableStateOf(false) }
    var lastSaveSucceeded by remember { mutableStateOf(false) }

    LaunchedEffect(currentPolicy.policyVersion) {
        if (!isSaving) draft = currentPolicy
    }

    val quickThemes = remember(allThemes) {
        val base = listOf(IslamicSeasonPresets.defaultSeason) + allThemes
        base.distinctBy { it.seasonKey }.take(16)
    }

    val hasChanges = draft != currentPolicy

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_theme_policy_panel")
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = if (isAr) "سياسة ظهور الثيمات والأولوية" else "Theme Visibility & Priority Policy",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isAr) "1. إجبار/قرار المدير ← 2. اختيار المستخدم ← 3. المناسبات ← 4. الافتراضي"
                            else "1. Admin Force → 2. User Pick → 3. Seasonal → 4. Default",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(48.dp).testTag("admin_theme_policy_expand_btn")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand"
                    )
                }
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PolicySwitchRow(
                    title = if (isAr) "السماح للمستخدم باختيار ثيمه بنفسه" else "Allow User Theme Selection",
                    subtitle = if (isAr) "عند الإيقاف يُطبَّق ثيم الإدارة أو المناسبات للجميع" else "Disabling applies admin or seasonal theme to all",
                    checked = draft.allowUserThemeSelection,
                    onCheckedChange = { draft = draft.copy(allowUserThemeSelection = it) },
                    testTag = "policy_allow_user_switch"
                )

                PolicySwitchRow(
                    title = if (isAr) "تفعيل التغيير التلقائي حسب المناسبات الإسلامية" else "Auto Seasonal Islamic Themes",
                    subtitle = if (isAr) "رمضان، العشر الأواخر، ليلة القدر، الأعياد، الحج، عرفة والجمعة" else "Ramadan, Eids, Hajj, Arafah & Friday",
                    checked = draft.autoSeasonalEnabled,
                    onCheckedChange = { draft = draft.copy(autoSeasonalEnabled = it) },
                    testTag = "policy_auto_seasonal_switch"
                )

                PolicySwitchRow(
                    title = if (isAr) "إجبار جميع المستخدمين على ثيم محدد" else "Force Theme for Everyone",
                    subtitle = if (isAr) "يتجاوز اختيار المستخدم والمناسبات عند الضرورة القصوى" else "Overrides user pick & seasons when needed",
                    checked = draft.forceAdminTheme,
                    onCheckedChange = {
                        val fallbackKey = draft.forcedThemeKey.ifBlank { IslamicSeasonPresets.KEY_DEFAULT }
                        draft = draft.copy(forceAdminTheme = it, forcedThemeKey = fallbackKey)
                    },
                    testTag = "policy_force_admin_switch"
                )

                if (draft.forceAdminTheme) {
                    ThemeChoiceStrip(
                        label = if (isAr) "الثيم الإجباري الحالي:" else "Forced Theme:",
                        selectedKey = draft.forcedThemeKey,
                        themes = quickThemes,
                        isAr = isAr,
                        onSelect = { draft = draft.copy(forcedThemeKey = it) }
                    )
                }

                ThemeChoiceStrip(
                    label = if (isAr) "الثيم الافتراضي للزوار:" else "Default Guest Theme:",
                    selectedKey = draft.defaultGuestThemeKey,
                    themes = quickThemes,
                    isAr = isAr,
                    onSelect = { draft = draft.copy(defaultGuestThemeKey = it) }
                )

                ThemeChoiceStrip(
                    label = if (isAr) "الثيم الافتراضي للمسجلين:" else "Default Registered Theme:",
                    selectedKey = draft.defaultRegisteredThemeKey,
                    themes = quickThemes,
                    isAr = isAr,
                    onSelect = { draft = draft.copy(defaultRegisteredThemeKey = it) }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PolicySwitchRow(
                    title = if (isAr) "ثيم مستقل للمصحف عن بقية التطبيق" else "Dedicated Mushaf Reading Theme",
                    subtitle = if (isAr) "يحافظ على وضوح نص القرآن وعلامات التجويد" else "Preserves Quran script & Tajweed legibility",
                    checked = draft.separateMushafThemeEnabled,
                    onCheckedChange = { draft = draft.copy(separateMushafThemeEnabled = it) },
                    testTag = "policy_separate_mushaf_switch",
                    leadingIcon = { Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary) }
                )

                if (draft.separateMushafThemeEnabled) {
                    ThemeChoiceStrip(
                        label = if (isAr) "ثيم المصحف:" else "Mushaf Theme:",
                        selectedKey = draft.mushafThemeKey,
                        themes = quickThemes,
                        isAr = isAr,
                        onSelect = { draft = draft.copy(mushafThemeKey = it) }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isAr) "تعديل رؤية الهلال اليدوي (إزاحة التاريخ الهجري بالأيام):" else "Manual Moon-Sighting Hijri Offset (days):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(-2, -1, 0, 1, 2).forEach { d ->
                            val lbl = if (d > 0) "+$d" else "$d"
                            FilterChip(
                                selected = draft.globalHijriOffsetDays == d,
                                onClick = { draft = draft.copy(globalHijriOffsetDays = d) },
                                label = { Text(lbl) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onRestorePrevious,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("policy_restore_previous_btn")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "استعادة السابق" else "Restore Prev", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            if (isSaving) return@Button
                            isSaving = true
                            lastSaveFailed = false
                            lastSaveSucceeded = false
                            onSavePolicy(draft) { ok ->
                                isSaving = false
                                lastSaveFailed = !ok
                                lastSaveSucceeded = ok
                            }
                        },
                        enabled = !isSaving && (hasChanges || lastSaveFailed),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("policy_save_btn")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            when {
                                isSaving -> if (isAr) "جارٍ النشر..." else "Publishing..."
                                lastSaveFailed -> if (isAr) "إعادة المحاولة" else "Retry Publish"
                                else -> if (isAr) "حفظ ونشر السياسة" else "Save & Publish"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }

                if (lastSaveFailed || lastSaveSucceeded) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (lastSaveFailed) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth().testTag("policy_save_status_chip")
                    ) {
                        Text(
                            text = if (lastSaveFailed) {
                                if (isAr) "فشل النشر في السحابة — لم يتم اعتماد التغيير على الأجهزة الأخرى. تحقق من الاتصال وأعد المحاولة."
                                else "Cloud publish failed — retry when online."
                            } else {
                                if (isAr) "تم النشر بنجاح على السحابة وتحديث الأجهزة المتصلة."
                                else "Published successfully to connected devices."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lastSaveFailed) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = if (isAr) "إصدار السياسة: v${currentPolicy.policyVersion} • يتم حفظ آخر ثيم محلياً للعمل دون إنترنت ولا تُحذف تفضيلات المستخدم عند التحديث."
                        else "Policy v${currentPolicy.policyVersion} • Cached offline; user preferences are preserved.",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (leadingIcon != null) leadingIcon()
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun ThemeChoiceStrip(
    label: String,
    selectedKey: String,
    themes: List<IslamicSeasonDoc>,
    isAr: Boolean,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            themes.forEach { t ->
                FilterChip(
                    selected = selectedKey == t.seasonKey,
                    onClick = { onSelect(t.seasonKey) },
                    label = {
                        Text(
                            text = if (isAr) t.nameAr else t.nameEn,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
    }
}
