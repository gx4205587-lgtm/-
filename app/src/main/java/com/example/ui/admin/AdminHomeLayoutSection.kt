package com.example.ui.admin

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HomeLayoutController
import com.example.model.HomeBackgroundOption
import com.example.model.HomeColorPalettes
import com.example.model.HomeLayoutDefaults
import com.example.model.HomeLayoutJson
import com.example.model.HomeLayoutTemplateDoc
import com.example.model.HomeLayoutTemplateKey
import com.example.model.HomeTileKey
import com.example.ui.components.NoorCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminHomeLayoutSection(
    controller: HomeLayoutController?,
    isAr: Boolean,
    onToast: (String) -> Unit
) {
    if (controller == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(if (isAr) "متحكم تخصيص الواجهة غير متاح حالياً" else "Layout controller unavailable")
        }
        return
    }

    val remotePolicy by controller.policy.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var draftPolicy by remember(remotePolicy.policyVersion) { mutableStateOf(remotePolicy) }
    var isPublishing by remember { mutableStateOf(false) }
    var showAddTemplateDialog by remember { mutableStateOf(false) }
    var selectedDefaultVisitorTemplate by remember { mutableStateOf(HomeLayoutTemplateKey.LUXURY_ISLAMIC.id) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("admin_home_layout_section"),
        contentPadding = PaddingValues(18.dp, 14.dp, 18.dp, 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NoorCard(containerColor = MaterialTheme.colorScheme.primaryContainer, accentBorder = true) {
                Text(
                    text = if (isAr) "إدارة تخصيص الواجهات" else "Home Layout Manager",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = if (isAr) "تحكم بالقوالب المتاحة والخانات الإجبارية وصلاحيات التخصيص والتصميم الافتراضي للزوار الجدد (إصدار v${remotePolicy.policyVersion})."
                    else "Manage templates, mandatory tiles, customization permissions & default visitor layout (v${remotePolicy.policyVersion}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.86f)
                )
                Button(
                    onClick = {
                        isPublishing = true
                        scope.launch {
                            val res = controller.saveAdminPolicy(draftPolicy)
                            isPublishing = false
                            if (res.isSuccess) {
                                onToast(if (isAr) "تم نشر إعدادات تخصيص الواجهة بنجاح" else "Layout policy published")
                            } else {
                                onToast(if (isAr) "تعذّر النشر: تحقق من الصلاحيات" else "Publish failed")
                            }
                        }
                    },
                    enabled = !isPublishing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("admin_layout_publish_btn")
                ) {
                    if (isPublishing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(if (isAr) "نشر السياسة والتصميم فوراً" else "Publish Layout Policy", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 1. Customization Feature Toggles
        item {
            NoorCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                Text(if (isAr) "صلاحيات التخصيص للمستخدمين" else "User Customization Permissions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                PolicySwitchRow(if (isAr) "السماح للزوار بتخصيص الواجهة" else "Allow guest customization", draftPolicy.allowGuestCustomization) {
                    draftPolicy = draftPolicy.copy(allowGuestCustomization = it)
                }
                PolicySwitchRow(if (isAr) "تفعيل تغيير الألوان والثيمات" else "Allow color customization", draftPolicy.allowColorCustomization) {
                    draftPolicy = draftPolicy.copy(allowColorCustomization = it)
                }
                PolicySwitchRow(if (isAr) "تفعيل تغيير حجم الخطوط" else "Allow font customization", draftPolicy.allowFontCustomization) {
                    draftPolicy = draftPolicy.copy(allowFontCustomization = it)
                }
                PolicySwitchRow(if (isAr) "تفعيل إعادة ترتيب الخانات بالسحب" else "Allow tile reordering", draftPolicy.allowReorder) {
                    draftPolicy = draftPolicy.copy(allowReorder = it)
                }
                PolicySwitchRow(if (isAr) "تفعيل تغيير الخلفيات والزخارف" else "Allow background changes", draftPolicy.allowBackgroundCustomization) {
                    draftPolicy = draftPolicy.copy(allowBackgroundCustomization = it)
                }
            }
        }

        // 2. Default Template & Colors for New Visitors
        item {
            NoorCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                Text(if (isAr) "التصميم الافتراضي للزوار الجدد" else "Default Layout for New Visitors", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HomeLayoutTemplateKey.entries.filter { it != HomeLayoutTemplateKey.CUSTOM }.forEach { tpl ->
                        FilterChip(
                            selected = selectedDefaultVisitorTemplate == tpl.id,
                            onClick = {
                                selectedDefaultVisitorTemplate = tpl.id
                                val cfg = HomeLayoutDefaults.forTemplate(tpl).copy(
                                    customPrimaryHex = draftPolicy.defaultPrimaryHex,
                                    customSecondaryHex = draftPolicy.defaultSecondaryHex,
                                    backgroundStyle = draftPolicy.defaultBackgroundStyle
                                )
                                draftPolicy = draftPolicy.copy(defaultNewVisitorConfigJson = HomeLayoutJson.encodeConfig(cfg))
                            },
                            label = { Text(if (isAr) tpl.titleAr else tpl.titleEn, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(if (isAr) "الخلفية الافتراضية:" else "Default background:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeBackgroundOption.entries.forEach { bg ->
                        FilterChip(
                            selected = draftPolicy.defaultBackgroundStyle == bg.id,
                            onClick = { draftPolicy = draftPolicy.copy(defaultBackgroundStyle = bg.id) },
                            label = { Text(if (isAr) bg.titleAr else bg.titleEn, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draftPolicy.defaultPrimaryHex,
                        onValueChange = { draftPolicy = draftPolicy.copy(defaultPrimaryHex = it.take(7)) },
                        label = { Text(if (isAr) "الأساسي #HEX" else "Primary #HEX") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = draftPolicy.defaultSecondaryHex,
                        onValueChange = { draftPolicy = draftPolicy.copy(defaultSecondaryHex = it.take(7)) },
                        label = { Text(if (isAr) "الثانوي #HEX" else "Accent #HEX") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Enabled Built-in Templates
        item {
            NoorCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                Text(if (isAr) "القوالب المتاحة للمستخدمين" else "Available Built-In Templates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                HomeLayoutTemplateKey.entries.forEach { tpl ->
                    val enabled = tpl.id in draftPolicy.enabledTemplateKeys
                    PolicySwitchRow(if (isAr) tpl.titleAr else tpl.titleEn, enabled) { checked ->
                        val next = draftPolicy.enabledTemplateKeys.toMutableSet()
                        if (checked) next.add(tpl.id) else if (next.size > 1) next.remove(tpl.id)
                        draftPolicy = draftPolicy.copy(enabledTemplateKeys = next.toList())
                    }
                }
            }
        }

        // 4. Admin-Published Custom Templates (no app update needed!)
        item {
            NoorCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isAr) "قوالب مخصصة منشورة (${draftPolicy.customTemplates.size})" else "Published Custom Templates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = { showAddTemplateDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("admin_add_template_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "قالب جديد" else "New")
                    }
                }
                if (draftPolicy.customTemplates.isEmpty()) {
                    Text(
                        text = if (isAr) "لا توجد قوالب إضافية منشورة بعد. اضغط «قالب جديد» لنشر قالب دون تحديث التطبيق." else "No custom templates yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    draftPolicy.customTemplates.forEach { tpl ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(if (isAr) tpl.titleAr else tpl.titleEn.ifBlank { tpl.titleAr }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(if (isAr) tpl.descriptionAr else tpl.descriptionEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = tpl.enabled,
                                    onCheckedChange = { checked ->
                                        draftPolicy = draftPolicy.copy(
                                            customTemplates = draftPolicy.customTemplates.map {
                                                if (it.id == tpl.id) it.copy(enabled = checked) else it
                                            }
                                        )
                                    }
                                )
                                IconButton(onClick = {
                                    draftPolicy = draftPolicy.copy(
                                        customTemplates = draftPolicy.customTemplates.filterNot { it.id == tpl.id }
                                    )
                                }) {
                                    Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف" else "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Mandatory vs Customizable Tiles
        item {
            NoorCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(if (isAr) "الخانات المتاحة والإجبارية" else "Customizable & Mandatory Tiles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = if (isAr) "اختر لكل خانة: هل هي إجبارية (لا يمكن إخفاؤها) أو متاحة للتخصيص."
                    else "Mark each tile as mandatory (cannot be hidden) or customizable.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(HomeTileKey.entries, key = { it.id }) { tile ->
            val isMandatory = tile.id in draftPolicy.mandatoryTileKeys
            val isCustomizable = tile.id in draftPolicy.customizableTileKeys
            NoorCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isAr) tile.titleAr else tile.titleEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = isCustomizable,
                            onClick = {
                                val next = draftPolicy.customizableTileKeys.toMutableSet()
                                if (isCustomizable) next.remove(tile.id) else next.add(tile.id)
                                draftPolicy = draftPolicy.copy(customizableTileKeys = next.toList())
                            },
                            label = { Text(if (isAr) "متاحة" else "Custom", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = isMandatory,
                            onClick = {
                                val next = draftPolicy.mandatoryTileKeys.toMutableSet()
                                if (isMandatory) next.remove(tile.id) else next.add(tile.id)
                                draftPolicy = draftPolicy.copy(mandatoryTileKeys = next.toList())
                            },
                            label = { Text(if (isAr) "إجبارية" else "Required", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAddTemplateDialog) {
        var titleAr by remember { mutableStateOf("") }
        var titleEn by remember { mutableStateOf("") }
        var descAr by remember { mutableStateOf("") }
        var primaryHex by remember { mutableStateOf("#0B6E4F") }
        var secondaryHex by remember { mutableStateOf("#D4AF37") }
        var basePreset by remember { mutableStateOf(HomeLayoutTemplateKey.LUXURY_ISLAMIC) }

        AlertDialog(
            onDismissRequest = { showAddTemplateDialog = false },
            title = { Text(if (isAr) "نشر قالب واجهة جديد" else "Publish New Layout Template") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleAr, onValueChange = { titleAr = it }, label = { Text(if (isAr) "اسم القالب (عربي)" else "Name (AR)") }, singleLine = true)
                    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text(if (isAr) "اسم القالب (إنجليزي)" else "Name (EN)") }, singleLine = true)
                    OutlinedTextField(value = descAr, onValueChange = { descAr = it }, label = { Text(if (isAr) "وصف مختصر" else "Description") }, maxLines = 2)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = primaryHex, onValueChange = { primaryHex = it.take(7) }, label = { Text("Primary") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = secondaryHex, onValueChange = { secondaryHex = it.take(7) }, label = { Text("Accent") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            HomeLayoutTemplateKey.LUXURY_ISLAMIC,
                            HomeLayoutTemplateKey.MULTI_CARD_GRID,
                            HomeLayoutTemplateKey.LARGE_COMFORTABLE,
                            HomeLayoutTemplateKey.COMPACT_INFO
                        ).forEach { bp ->
                            FilterChip(
                                selected = basePreset == bp,
                                onClick = { basePreset = bp },
                                label = { Text(if (isAr) bp.titleAr else bp.titleEn, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = titleAr.isNotBlank(),
                    onClick = {
                        val id = "admin_tpl_${System.currentTimeMillis()}"
                        val cfg = HomeLayoutDefaults.forTemplate(basePreset).copy(
                            templateKey = id,
                            colorPaletteKey = HomeColorPalettes.KEY_CUSTOM,
                            customPrimaryHex = HomeColorPalettes.normalizeHex(primaryHex, "#0B6E4F"),
                            customSecondaryHex = HomeColorPalettes.normalizeHex(secondaryHex, "#D4AF37")
                        )
                        val newTpl = HomeLayoutTemplateDoc(
                            id = id,
                            titleAr = titleAr.trim(),
                            titleEn = titleEn.trim().ifBlank { titleAr.trim() },
                            descriptionAr = descAr.trim(),
                            descriptionEn = descAr.trim(),
                            enabled = true,
                            configJson = HomeLayoutJson.encodeConfig(cfg)
                        )
                        draftPolicy = draftPolicy.copy(customTemplates = draftPolicy.customTemplates + newTpl)
                        showAddTemplateDialog = false
                    }
                ) {
                    Text(if (isAr) "إضافة القالب" else "Add Template")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTemplateDialog = false }) {
                    Text(if (isAr) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun PolicySwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
