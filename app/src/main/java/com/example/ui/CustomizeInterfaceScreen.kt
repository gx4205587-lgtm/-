package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HomeLayoutController
import com.example.model.AdminHomeLayoutPolicy
import com.example.model.HomeBackgroundOption
import com.example.model.HomeColorPalettes
import com.example.model.HomeIconStyle
import com.example.model.HomeLayoutConfig
import com.example.model.HomeLayoutTemplateDoc
import com.example.model.HomeLayoutTemplateKey
import com.example.model.HomeSpacingOption
import com.example.model.HomeTileKey
import com.example.model.HomeTileSize
import com.example.ui.components.NoorCard
import com.example.ui.components.NoorDesign
import com.example.ui.components.NoorIconBadge
import com.example.ui.components.NoorIslamicBackground
import com.example.ui.theme.parseSeasonColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomizeInterfaceScreen(
    controller: HomeLayoutController,
    isGuest: Boolean,
    isArabic: Boolean,
    onBack: () -> Unit
) {
    val activeConfig by controller.activeConfig.collectAsStateWithLifecycle()
    val policy by controller.policy.collectAsStateWithLifecycle()
    val previousConfig by controller.previousConfig.collectAsStateWithLifecycle()
    val cloudSyncEnabled by controller.cloudSyncEnabled.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Presets, 1=Tiles, 2=Colors, 3=Style
    var savedAndClosing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        controller.beginEditing()
    }
    DisposableEffect(Unit) {
        onDispose {
            if (!savedAndClosing) {
                controller.cancelDraft()
            }
        }
    }

    val handleCancel = {
        controller.cancelDraft()
        onBack()
    }

    BackHandler { handleCancel() }

    NoorIslamicBackground(
        modifier = Modifier.fillMaxSize(),
        backgroundStyle = activeConfig.backgroundStyle
    ) {
        Scaffold(
            modifier = Modifier.safeDrawingPadding(),
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = if (isArabic) "تخصيص واجهتي" else "Customize My Interface",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic) "معاينة مباشرة • تُطبَّق التعديلات فوراً" else "Live preview • Instant apply",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = handleCancel, modifier = Modifier.testTag("customize_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isArabic) "رجوع" else "Back")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = { controller.resetToDefault(isArabic) },
                            modifier = Modifier.testTag("customize_reset_top_btn")
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isArabic) "الافتراضي" else "Reset", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            },
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    savedAndClosing = true
                                    controller.saveDraft(isArabic)
                                    onBack()
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("customize_save_btn")
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (isArabic) "حفظ التخصيص" else "Save Layout", fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = handleCancel,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.heightIn(min = 52.dp).testTag("customize_cancel_btn")
                            ) {
                                Text(if (isArabic) "إلغاء" else "Cancel", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (previousConfig != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                TextButton(
                                    onClick = { controller.restorePrevious(isArabic) },
                                    modifier = Modifier.testTag("customize_restore_prev_btn")
                                ) {
                                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isArabic) "استعادة التصميم السابق" else "Restore previous layout", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = NoorDesign.MaxContentWidth)
                ) {
                    // Compact Live Mini-Preview
                    LiveHomeMiniPreview(
                        config = activeConfig,
                        isArabic = isArabic,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )

                    PrimaryTabRow(selectedTabIndex = selectedTab) {
                        val tabs = if (isArabic) {
                            listOf("القوالب", "الخانات", "الألوان", "الخط والشكل")
                        } else {
                            listOf("Presets", "Tiles", "Colors", "Style")
                        }
                        val icons = listOf(
                            Icons.Filled.DashboardCustomize,
                            Icons.Filled.GridView,
                            Icons.Filled.Palette,
                            Icons.Filled.FormatSize
                        )
                        tabs.forEachIndexed { idx, label ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(icons[idx], contentDescription = null, modifier = Modifier.size(20.dp)) },
                                text = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag("customize_tab_$idx")
                            )
                        }
                    }

                    when (selectedTab) {
                        0 -> PresetsTabContent(
                            activeConfig = activeConfig,
                            policy = policy,
                            isArabic = isArabic,
                            onSelectPreset = { controller.applyTemplateToDraft(it) },
                            onSelectCustom = { controller.applyCustomTemplateToDraft(it) }
                        )
                        1 -> TilesTabContent(
                            activeConfig = activeConfig,
                            policy = policy,
                            isArabic = isArabic,
                            onToggleVisible = { controller.toggleDraftTileVisibility(it) },
                            onSetSize = { k, s -> controller.setDraftTileSize(k, s) },
                            onMove = { k, d -> controller.moveDraftTile(k, d) },
                            onToggleTwoCol = { enabled ->
                                controller.updateDraft { it.copy(twoColumnGridEnabled = enabled) }
                            },
                            onResetOrder = { controller.resetDraftTileOrderToDefault() }
                        )
                        2 -> ColorsTabContent(
                            activeConfig = activeConfig,
                            policy = policy,
                            isArabic = isArabic,
                            onSelectPalette = { key ->
                                val preset = HomeColorPalettes.byKey(key)
                                controller.updateDraft {
                                    it.copy(
                                        colorPaletteKey = key,
                                        themeModeOverride = if (preset.preferredMode != "follow") preset.preferredMode else it.themeModeOverride
                                    )
                                }
                            },
                            onUpdateCustomColors = { p, s, bL, bD ->
                                controller.updateDraft {
                                    it.copy(
                                        colorPaletteKey = HomeColorPalettes.KEY_CUSTOM,
                                        customPrimaryHex = p,
                                        customSecondaryHex = s,
                                        customBgLightHex = bL,
                                        customBgDarkHex = bD
                                    )
                                }
                            },
                            onSelectMode = { mode ->
                                controller.updateDraft { it.copy(themeModeOverride = mode) }
                            },
                            onSelectBackground = { bg ->
                                controller.updateDraft { it.copy(backgroundStyle = bg.id) }
                            }
                        )
                        3 -> StyleTabContent(
                            activeConfig = activeConfig,
                            policy = policy,
                            isGuest = isGuest,
                            cloudSyncEnabled = cloudSyncEnabled,
                            isArabic = isArabic,
                            onSetCardScale = { sc -> controller.updateDraft { it.copy(cardScale = sc) } },
                            onSetFontScale = { sc -> controller.updateDraft { it.copy(fontScale = sc) } },
                            onSetIconStyle = { st -> controller.updateDraft { it.copy(iconStyle = st.id) } },
                            onSetSpacing = { sp -> controller.updateDraft { it.copy(spacingOption = sp.id) } },
                            onSetCloudSync = { controller.setCloudSyncEnabled(it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveHomeMiniPreview(
    config: HomeLayoutConfig,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val visibleTiles = remember(config.tiles) { config.tiles.filter { it.visible }.sortedBy { it.order }.take(6) }
    val rows = remember(visibleTiles, config.twoColumnGridEnabled) {
        buildHomeLayoutRows(visibleTiles, config.twoColumnGridEnabled)
    }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f),
        border = BorderStroke(1.4.dp, secondary.copy(alpha = 0.6f)),
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth().testTag("customize_live_preview")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "معاينة مصغّرة للصفحة الرئيسية" else "Live Home Preview",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = primary
                )
                Text(
                    text = if (isArabic) {
                        "${config.tiles.count { it.visible }} خانة • ${config.spacingEnum().titleAr}"
                    } else {
                        "${config.tiles.count { it.visible }} tiles • ${config.spacingEnum().titleEn}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val gap = when (config.spacingEnum()) {
                HomeSpacingOption.COMPACT -> 4.dp
                HomeSpacingOption.NORMAL -> 6.dp
                HomeSpacingOption.SPACIOUS -> 8.dp
            }
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                rows.take(3).forEach { row ->
                    when (row) {
                        is HomeLayoutRow.Single -> {
                            val t = row.tile.tileKeyOrNull()
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((24 * config.cardScale).coerceIn(20f, 34f).dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (t == HomeTileKey.PRAYER_TIMES || t == HomeTileKey.SMART_MUSHAF) {
                                            Brush.horizontalGradient(listOf(primary, primary.copy(alpha = 0.78f)))
                                        } else {
                                            Brush.horizontalGradient(
                                                listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surfaceContainer)
                                            )
                                        }
                                    )
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = t?.let { if (isArabic) it.titleAr else it.titleEn }.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (t == HomeTileKey.PRAYER_TIMES || t == HomeTileKey.SMART_MUSHAF) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                        is HomeLayoutRow.Pair -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                                listOf(row.first, row.second).forEach { item ->
                                    val t = item.tileKeyOrNull()
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height((24 * config.cardScale).coerceIn(20f, 32f).dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f))
                                            .padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = t?.let { if (isArabic) it.titleAr else it.titleEn }.orEmpty(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetsTabContent(
    activeConfig: HomeLayoutConfig,
    policy: AdminHomeLayoutPolicy,
    isArabic: Boolean,
    onSelectPreset: (HomeLayoutTemplateKey) -> Unit,
    onSelectCustom: (HomeLayoutTemplateDoc) -> Unit
) {
    val enabledBuiltIns = HomeLayoutTemplateKey.entries.filter { it.id in policy.enabledTemplateKeys }
    val enabledAdmin = policy.customTemplates.filter { it.enabled }

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = if (isArabic) "اختر قالباً جاهزاً للصفحة الرئيسية:" else "Choose a ready Home layout preset:",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        itemsIndexed(enabledBuiltIns, key = { _, p -> p.id }) { _, preset ->
            val selected = activeConfig.templateKey == preset.id
            NoorCard(
                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                accentBorder = selected,
                modifier = Modifier.testTag("preset_card_${preset.id}"),
                onClick = { onSelectPreset(preset) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        NoorIconBadge(
                            icon = if (selected) Icons.Filled.Check else Icons.Filled.DashboardCustomize,
                            size = 46.dp,
                            iconSize = 22.dp,
                            containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isArabic) preset.titleAr else preset.titleEn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isArabic) preset.descriptionAr else preset.descriptionEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (selected) {
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary) {
                            Text(
                                text = if (isArabic) "مفعّل" else "Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
        if (enabledAdmin.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isArabic) "قوالب منشورة من الإدارة" else "Published by Admin",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            itemsIndexed(enabledAdmin, key = { _, t -> "admin_${t.id}" }) { _, tpl ->
                val selected = activeConfig.templateKey == tpl.id
                NoorCard(
                    containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                    accentBorder = true,
                    onClick = { onSelectCustom(tpl) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (isArabic) tpl.titleAr else tpl.titleEn.ifBlank { tpl.titleAr }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        if (tpl.descriptionAr.isNotBlank() || tpl.descriptionEn.isNotBlank()) {
                            Text(if (isArabic) tpl.descriptionAr else tpl.descriptionEn.ifBlank { tpl.descriptionAr }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TilesTabContent(
    activeConfig: HomeLayoutConfig,
    policy: AdminHomeLayoutPolicy,
    isArabic: Boolean,
    onToggleVisible: (HomeTileKey) -> Unit,
    onSetSize: (HomeTileKey, HomeTileSize) -> Unit,
    onMove: (HomeTileKey, Int) -> Unit,
    onToggleTwoCol: (Boolean) -> Unit,
    onResetOrder: () -> Unit
) {
    val sorted = remember(activeConfig.tiles) { activeConfig.tiles.sortedBy { it.order } }

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            NoorCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "عرض بطاقتين بجانب بعضهما" else "Two-column grid",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) "للبطاقات الصغيرة والمتوسطة على الشاشات المناسبة" else "For small & medium tiles on wide screens",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = activeConfig.twoColumnGridEnabled,
                        onCheckedChange = onToggleTwoCol,
                        modifier = Modifier.testTag("customize_two_col_switch")
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "رتّب الخانات وأظهر/أخفِ واختر الحجم:" else "Reorder, toggle visibility & pick sizes:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = onResetOrder,
                        enabled = policy.allowReorder,
                        modifier = Modifier.testTag("customize_reset_order_btn")
                    ) {
                        Text(if (isArabic) "إعادة الترتيب" else "Reset order", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        itemsIndexed(sorted, key = { _, t -> t.key }) { idx, tileCfg ->
            val key = tileCfg.tileKeyOrNull() ?: return@itemsIndexed
            val isMandatory = key.id in policy.mandatoryTileKeys
            val isCustomizable = key.id in policy.customizableTileKeys

            NoorCard(
                containerColor = if (tileCfg.visible) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f),
                accentBorder = isMandatory,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${idx + 1}. ${if (isArabic) key.titleAr else key.titleEn}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (isMandatory) {
                                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        Text(
                            text = if (isMandatory) (if (isArabic) "خانة أساسية (إجبارية من الإدارة)" else "Mandatory tile")
                            else (if (isArabic) key.descriptionAr else key.descriptionEn),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (policy.allowReorder) {
                            IconButton(
                                onClick = { onMove(key, -1) },
                                enabled = idx > 0,
                                modifier = Modifier.testTag("tile_up_${key.id}")
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = if (isArabic) "أعلى" else "Up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onMove(key, 1) },
                                enabled = idx < sorted.lastIndex,
                                modifier = Modifier.testTag("tile_down_${key.id}")
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = if (isArabic) "أسفل" else "Down", modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(
                            onClick = { onToggleVisible(key) },
                            enabled = !isMandatory && isCustomizable,
                            modifier = Modifier.testTag("tile_toggle_${key.id}")
                        ) {
                            Icon(
                                imageVector = if (tileCfg.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = if (tileCfg.visible) (if (isArabic) "إخفاء" else "Hide") else (if (isArabic) "إظهار" else "Show"),
                                tint = if (tileCfg.visible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (isCustomizable && tileCfg.visible) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HomeTileSize.entries.forEach { sz ->
                            val isSelected = tileCfg.size == sz.id
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSetSize(key, sz) },
                                label = {
                                    Text(
                                        text = if (isArabic) sz.titleAr else sz.titleEn,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorsTabContent(
    activeConfig: HomeLayoutConfig,
    policy: AdminHomeLayoutPolicy,
    isArabic: Boolean,
    onSelectPalette: (String) -> Unit,
    onUpdateCustomColors: (String, String, String, String) -> Unit,
    onSelectMode: (String) -> Unit,
    onSelectBackground: (HomeBackgroundOption) -> Unit
) {
    var primaryInput by remember(activeConfig.customPrimaryHex) { mutableStateOf(activeConfig.customPrimaryHex) }
    var secondaryInput by remember(activeConfig.customSecondaryHex) { mutableStateOf(activeConfig.customSecondaryHex) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!policy.allowColorCustomization) {
            item {
                NoorCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.Lock, contentDescription = null)
                        Text(if (isArabic) "تخصيص الألوان مقيّد مؤقتاً من لوحة الإدارة." else "Color customization is restricted by Admin.")
                    }
                }
            }
        } else {
            item {
                Text(
                    text = if (isArabic) "لوحات الألوان والثيمات" else "Color Palettes & Themes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeColorPalettes.all.forEach { pal ->
                        val selected = activeConfig.colorPaletteKey == pal.key
                        val pColor = parseSeasonColor(pal.primaryHex, MaterialTheme.colorScheme.primary)
                        val sColor = parseSeasonColor(pal.secondaryHex, MaterialTheme.colorScheme.secondary)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .heightIn(min = 58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(role = Role.Button) { onSelectPalette(pal.key) }
                                .testTag("palette_chip_${pal.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row {
                                    Box(Modifier.size(20.dp).clip(CircleShape).background(pColor).border(1.dp, Color.White, CircleShape))
                                    Box(Modifier.size(20.dp).clip(CircleShape).background(sColor).border(1.dp, Color.White, CircleShape))
                                }
                                Text(
                                    text = if (isArabic) pal.titleAr else pal.titleEn,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                                if (selected) Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            if (activeConfig.colorPaletteKey == HomeColorPalettes.KEY_CUSTOM) {
                item {
                    NoorCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Text(if (isArabic) "اختر ألوانك المخصصة" else "Pick custom colors", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(if (isArabic) "اللون الأساسي:" else "Primary color:", style = MaterialTheme.typography.labelSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HomeColorPalettes.swatchChoices.forEach { hex ->
                                val c = parseSeasonColor(hex, MaterialTheme.colorScheme.primary)
                                val isCur = activeConfig.customPrimaryHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(if (isCur) 3.dp else 1.dp, if (isCur) Color.White else Color.Black.copy(alpha = 0.2f), CircleShape)
                                        .clickable {
                                            primaryInput = hex
                                            onUpdateCustomColors(hex, activeConfig.customSecondaryHex, activeConfig.customBgLightHex, activeConfig.customBgDarkHex)
                                        }
                                )
                            }
                        }
                        Text(if (isArabic) "اللون الثانوي (الذهبي/المميز):" else "Accent color:", style = MaterialTheme.typography.labelSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HomeColorPalettes.swatchChoices.forEach { hex ->
                                val c = parseSeasonColor(hex, MaterialTheme.colorScheme.secondary)
                                val isCur = activeConfig.customSecondaryHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(if (isCur) 3.dp else 1.dp, if (isCur) Color.White else Color.Black.copy(alpha = 0.2f), CircleShape)
                                        .clickable {
                                            secondaryInput = hex
                                            onUpdateCustomColors(activeConfig.customPrimaryHex, hex, activeConfig.customBgLightHex, activeConfig.customBgDarkHex)
                                        }
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = primaryInput,
                                onValueChange = {
                                    primaryInput = it
                                    if (HomeColorPalettes.isValidHex(it)) {
                                        onUpdateCustomColors(it.uppercase(), activeConfig.customSecondaryHex, activeConfig.customBgLightHex, activeConfig.customBgDarkHex)
                                    }
                                },
                                label = { Text("Primary #HEX") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = secondaryInput,
                                onValueChange = {
                                    secondaryInput = it
                                    if (HomeColorPalettes.isValidHex(it)) {
                                        onUpdateCustomColors(activeConfig.customPrimaryHex, it.uppercase(), activeConfig.customBgLightHex, activeConfig.customBgDarkHex)
                                    }
                                },
                                label = { Text("Accent #HEX") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(if (isArabic) "الوضع النهاري / الليلي" else "Light / Dark Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "follow" to (if (isArabic) "حسب النظام" else "System"),
                    "light" to (if (isArabic) "فاتح" else "Light"),
                    "dark" to (if (isArabic) "داكن" else "Dark")
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = activeConfig.themeModeOverride == id,
                        onClick = { onSelectMode(id) },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        if (policy.allowBackgroundCustomization) {
            item {
                Text(if (isArabic) "شكل الخلفية والزخارف" else "Background & Motif", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeBackgroundOption.entries.forEach { bg ->
                        FilterChip(
                            selected = activeConfig.backgroundStyle == bg.id,
                            onClick = { onSelectBackground(bg) },
                            label = { Text(if (isArabic) bg.titleAr else bg.titleEn) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StyleTabContent(
    activeConfig: HomeLayoutConfig,
    policy: AdminHomeLayoutPolicy,
    isGuest: Boolean,
    cloudSyncEnabled: Boolean,
    isArabic: Boolean,
    onSetCardScale: (Float) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetIconStyle: (HomeIconStyle) -> Unit,
    onSetSpacing: (HomeSpacingOption) -> Unit,
    onSetCloudSync: (Boolean) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NoorCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                Text(
                    text = if (isArabic) "حجم البطاقات: ${(activeConfig.cardScale * 100).roundToInt()}%" else "Card Scale: ${(activeConfig.cardScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Slider(
                    value = activeConfig.cardScale,
                    onValueChange = onSetCardScale,
                    valueRange = 0.85f..1.30f,
                    modifier = Modifier.testTag("customize_card_scale_slider")
                )
                if (policy.allowFontCustomization) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Text(
                        text = if (isArabic) "حجم الخطوط: ${(activeConfig.fontScale * 100).roundToInt()}%" else "Font Scale: ${(activeConfig.fontScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Slider(
                        value = activeConfig.fontScale,
                        onValueChange = onSetFontScale,
                        valueRange = 0.88f..1.35f,
                        modifier = Modifier.testTag("customize_font_scale_slider")
                    )
                } else {
                    Text(
                        text = if (isArabic) "تغيير حجم الخط مقيّد حالياً من لوحة الإدارة." else "Font scaling is restricted by Admin.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            NoorCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                Text(if (isArabic) "شكل الأيقونات" else "Icon Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeIconStyle.entries.forEach { st ->
                        FilterChip(
                            selected = activeConfig.iconStyle == st.id,
                            onClick = { onSetIconStyle(st) },
                            label = { Text(if (isArabic) st.titleAr else st.titleEn) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(if (isArabic) "المسافات بين العناصر" else "Spacing Between Elements", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeSpacingOption.entries.forEach { sp ->
                        FilterChip(
                            selected = activeConfig.spacingOption == sp.id,
                            onClick = { onSetSpacing(sp) },
                            label = { Text(if (isArabic) sp.titleAr else sp.titleEn) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        item {
            NoorCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                text = if (isArabic) {
                                    if (isGuest) "الحفظ المحلي (وضع الزائر)" else "مزامنة التخصيص مع حسابي"
                                } else {
                                    if (isGuest) "Local storage (Guest)" else "Sync layout with my account"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic) {
                                    if (isGuest) "تُحفظ إعداداتك على هذا الهاتف ويمكن نقلها عند تسجيل الدخول."
                                    else "إعداداتك مستقلة ولا تؤثر على واجهة أي مستخدم آخر."
                                } else {
                                    if (isGuest) "Saved locally and transferable when you sign in."
                                    else "Private to your account only."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!isGuest) {
                        Switch(checked = cloudSyncEnabled, onCheckedChange = onSetCloudSync)
                    }
                }
            }
        }
    }
}
