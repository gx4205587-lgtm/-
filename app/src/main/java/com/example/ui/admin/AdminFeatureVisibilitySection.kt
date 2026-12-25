package com.example.ui.admin

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppFeatureKey
import com.example.model.FeatureFlagDoc
import com.example.model.FeatureVisibility
import com.example.ui.MainViewModel
import com.example.ui.appStrings

/**
 * Admin panel section for live control over visibility, enabled state, and custom lock messages
 * for all 19 Noor Al-Hijrain features without releasing a new app update.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminFeatureVisibilitySection(
    viewModel: MainViewModel
) {
    val isAr = appStrings().isArabic
    val flagsMap by viewModel.featureFlagsMap.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var filterVisibility by remember { mutableStateOf<FeatureVisibility?>(null) }
    var savingKey by remember { mutableStateOf<String?>(null) }
    var isSeeding by remember { mutableStateOf(false) }
    var editingFeature by remember { mutableStateOf<AppFeatureKey?>(null) }

    val filteredFeatures = remember(searchQuery, filterVisibility, flagsMap) {
        val q = searchQuery.trim().lowercase()
        AppFeatureKey.entries.filter { feature ->
            val doc = flagsMap[feature.key] ?: FeatureFlagDoc.defaultFor(feature)
            val matchesVis = filterVisibility == null || doc.visibilityEnum == filterVisibility
            val matchesQuery = q.isEmpty() ||
                feature.titleAr.lowercase().contains(q) ||
                feature.titleEn.lowercase().contains(q) ||
                feature.key.lowercase().contains(q)
            matchesVis && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("admin_feature_visibility_list"),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isAr) "إدارة ظهور المميزات" else "Feature Visibility Manager",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (isAr) {
                            "تحكم في إظهار وإخفاء وصلاحيات جميع المميزات الـ 19 فورياً من Firestore دون إصدار تحديث جديد."
                        } else {
                            "Control visibility, access scope, and custom lock messages for all 19 features live via Firestore."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                    OutlinedButton(
                        onClick = {
                            if (isSeeding) return@OutlinedButton
                            isSeeding = true
                            viewModel.seedDefaultFeatureFlagsAdmin { ok, msg ->
                                isSeeding = false
                                viewModel.showToast(msg)
                            }
                        },
                        enabled = !isSeeding,
                        modifier = Modifier.testTag("feature_flags_seed_defaults_btn")
                    ) {
                        if (isSeeding) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "مزامنة القيم الافتراضية" else "Sync Default Flags")
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = { Text(if (isAr) "ابحث عن ميزة..." else "Search feature...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("feature_flags_search_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterVisibility == null,
                        onClick = { filterVisibility = null },
                        label = { Text(if (isAr) "الكل (${AppFeatureKey.entries.size})" else "All (${AppFeatureKey.entries.size})") },
                        modifier = Modifier.testTag("feature_filter_all")
                    )
                    FeatureVisibility.entries.forEach { vis ->
                        FilterChip(
                            selected = filterVisibility == vis,
                            onClick = { filterVisibility = vis },
                            label = { Text(if (isAr) vis.labelAr else vis.labelEn) },
                            modifier = Modifier.testTag("feature_filter_${vis.key}")
                        )
                    }
                }
            }
        }

        items(filteredFeatures, key = { it.key }) { feature ->
            val doc = flagsMap[feature.key] ?: FeatureFlagDoc.defaultFor(feature)
            val isRowSaving = savingKey == feature.key

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (doc.enabled) MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                        RoundedCornerShape(16.dp)
                    )
                    .testTag("feature_flag_card_${feature.key}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) feature.titleAr else feature.titleEn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isAr) feature.descriptionAr else feature.descriptionEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { editingFeature = feature },
                                modifier = Modifier.testTag("feature_edit_msg_${feature.key}")
                            ) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = if (isAr) "تعديل رسالة القفل" else "Edit locked message",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (isRowSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            } else {
                                Switch(
                                    checked = doc.enabled,
                                    onCheckedChange = { nextEnabled ->
                                        if (savingKey != null) return@Switch
                                        savingKey = feature.key
                                        viewModel.saveFeatureFlagAdmin(doc.copy(featureKey = feature.key, enabled = nextEnabled)) { _, msg ->
                                            savingKey = null
                                            viewModel.showToast(msg)
                                        }
                                    },
                                    modifier = Modifier.testTag("feature_switch_${feature.key}")
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FeatureVisibility.entries.forEach { vis ->
                            FilterChip(
                                selected = doc.visibilityEnum == vis,
                                enabled = savingKey == null,
                                onClick = {
                                    if (doc.visibilityEnum == vis || savingKey != null) return@FilterChip
                                    savingKey = feature.key
                                    viewModel.saveFeatureFlagAdmin(
                                        doc.copy(featureKey = feature.key, visibility = vis.key)
                                    ) { _, msg ->
                                        savingKey = null
                                        viewModel.showToast(msg)
                                    }
                                },
                                label = {
                                    Text(
                                        text = if (isAr) vis.labelAr else vis.labelEn,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("feature_vis_${feature.key}_${vis.key}")
                            )
                        }
                    }

                    if (doc.lockedMessageAr.isNotBlank() || doc.lockedMessageEn.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = (if (isAr) "رسالة القفل: " else "Locked message: ") +
                                    if (isAr) doc.lockedMessageAr.ifBlank { feature.defaultLockedMsgAr }
                                    else doc.lockedMessageEn.ifBlank { feature.defaultLockedMsgEn },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    editingFeature?.let { feature ->
        val currentDoc = flagsMap[feature.key] ?: FeatureFlagDoc.defaultFor(feature)
        var msgAr by remember(feature) { mutableStateOf(currentDoc.lockedMessageAr.ifBlank { feature.defaultLockedMsgAr }) }
        var msgEn by remember(feature) { mutableStateOf(currentDoc.lockedMessageEn.ifBlank { feature.defaultLockedMsgEn }) }
        var dialogSaving by remember(feature) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!dialogSaving) editingFeature = null },
            modifier = Modifier.testTag("feature_edit_dialog"),
            title = {
                Text(
                    if (isAr) "رسالة القفل — ${feature.titleAr}" else "Locked Message — ${feature.titleEn}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = msgAr,
                        onValueChange = { if (it.length <= 300) msgAr = it },
                        label = { Text(if (isAr) "الرسالة بالعربية" else "Arabic Message") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("feature_edit_msg_ar_input")
                    )
                    OutlinedTextField(
                        value = msgEn,
                        onValueChange = { if (it.length <= 300) msgEn = it },
                        label = { Text(if (isAr) "الرسالة بالإنجليزية" else "English Message") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("feature_edit_msg_en_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (dialogSaving) return@Button
                        dialogSaving = true
                        viewModel.saveFeatureFlagAdmin(
                            currentDoc.copy(
                                featureKey = feature.key,
                                lockedMessageAr = msgAr.trim(),
                                lockedMessageEn = msgEn.trim()
                            )
                        ) { ok, msg ->
                            dialogSaving = false
                            viewModel.showToast(msg)
                            if (ok) editingFeature = null
                        }
                    },
                    enabled = !dialogSaving,
                    modifier = Modifier.testTag("feature_edit_save_btn")
                ) {
                    if (dialogSaving) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Text(if (isAr) "حفظ" else "Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingFeature = null },
                    enabled = !dialogSaving
                ) {
                    Text(if (isAr) "إلغاء" else "Cancel")
                }
            }
        )
    }
}
