package com.example.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HadramawtRegionsDatabase
import com.example.data.PrayerCalcMethod
import com.example.data.WorldCityDatabase
import com.example.model.CityDoc
import com.example.model.CityValidator
import com.example.model.WorldCity
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitiesManagerSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val remoteCitiesUi by viewModel.remoteCitiesState.collectAsStateWithLifecycle()
    val remoteCities = (remoteCitiesUi as? UiState.Success)?.data.orEmpty()
    val allCities by viewModel.worldCities.collectAsStateWithLifecycle()

    // Filter mode: 0 = All Cloud Cities, 1 = Hadramawt Cloud, 2 = Coast, 3 = Valley & Desert
    var scopeMode by remember { mutableIntStateOf(0) }
    var filterQuery by remember { mutableStateOf("") }
    var editingCity by remember { mutableStateOf<CityDoc?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var prefillHadramawt by remember { mutableStateOf(false) }
    var pendingDeleteCity by remember { mutableStateOf<CityDoc?>(null) }
    var showExportJsonDialog by remember { mutableStateOf(false) }
    var showImportJsonDialog by remember { mutableStateOf(false) }
    var exportedJsonText by remember { mutableStateOf("") }
    var importJsonText by remember { mutableStateOf("") }
    var importStatusMessage by remember { mutableStateOf<String?>(null) }
    var isImportingJson by remember { mutableStateOf(false) }
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    val hadramawtTotalCount = remember(allCities) {
        allCities.count { HadramawtRegionsDatabase.isHadramawt(it) }
    }

    val filteredRemote = remember(remoteCities, filterQuery, scopeMode) {
        val scoped = when (scopeMode) {
            1 -> remoteCities.filter { HadramawtRegionsDatabase.isHadramawt(it.toWorldCity()) }
            2 -> remoteCities.filter { it.zoneAr == HadramawtRegionsDatabase.ZONE_COAST_AR }
            3 -> remoteCities.filter { it.zoneAr == HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR }
            else -> remoteCities
        }
        val q = WorldCityDatabase.normalizeForSearch(filterQuery)
        if (q.isEmpty()) scoped
        else scoped.filter {
            WorldCityDatabase.normalizeForSearch(it.nameAr).contains(q) ||
                WorldCityDatabase.normalizeForSearch(it.nameEn).contains(q) ||
                WorldCityDatabase.normalizeForSearch(it.districtAr).contains(q) ||
                WorldCityDatabase.normalizeForSearch(it.districtEn).contains(q) ||
                WorldCityDatabase.normalizeForSearch(it.zoneAr).contains(q) ||
                WorldCityDatabase.normalizeForSearch(it.countryAr).contains(q) ||
                WorldCityDatabase.normalizeForSearch(it.countryEn).contains(q) ||
                it.countryCode.lowercase(Locale.US).contains(q)
        }
    }

    // Built-in Hadramawt regions preview (when filtered to Hadramawt so Admin can override/edit any district)
    val builtInHadramawt = remember(allCities, filterQuery, scopeMode) {
        if (scopeMode == 0) emptyList()
        else {
            val zFilter = when (scopeMode) {
                2 -> HadramawtRegionsDatabase.ZONE_COAST_AR
                3 -> HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR
                else -> null
            }
            val remoteIds = remoteCities.map { it.id }.toSet()
            HadramawtRegionsDatabase.searchHadramawt(allCities, filterQuery, zFilter)
                .filterNot { it.id in remoteIds }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.LocationCity, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isAr) "إدارة المدن ومناطق حضرموت" else "Cities & Hadramawt Manager",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isAr) "إضافة وتعديل وتعطيل المناطق والإحداثيات والارتفاع والفروقات دون تحديث التطبيق"
                                    else "Add, edit, toggle regions, elevation & minute offsets without app updates",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(
                                    text = "$hadramawtTotalCount",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isAr) "مناطق حضرموت (28 مديرية)" else "Hadramawt Areas (28 dist.)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(
                                    text = "${remoteCities.size}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = if (isAr) "مناطق مضافة سحابياً" else "Cloud Managed",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                prefillHadramawt = true
                                editingCity = null
                                showCreateSheet = true
                            },
                            modifier = Modifier.weight(1f).testTag("admin_add_hadramawt_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "إضافة منطقة حضرموت" else "Add Hadramawt", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                prefillHadramawt = false
                                editingCity = null
                                showCreateSheet = true
                            },
                            modifier = Modifier.weight(1f).testTag("admin_add_city_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.TravelExplore, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "مدينة عالمية" else "Global City", maxLines = 1)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val arr = org.json.JSONArray()
                                val exportList = WorldCityDatabase.mergeCities(
                                    bundled = HadramawtRegionsDatabase.allRegions,
                                    remote = remoteCities.filter { HadramawtRegionsDatabase.isHadramawt(it.toWorldCity()) }.map { it.toWorldCity() },
                                    includeDisabled = true
                                )
                                exportList.forEach { c ->
                                    arr.put(
                                        org.json.JSONObject().apply {
                                            put("id", c.id)
                                            put("countryCode", c.countryCode)
                                            put("countryAr", c.countryAr)
                                            put("countryEn", c.countryEn)
                                            put("regionAr", c.regionAr)
                                            put("regionEn", c.regionEn)
                                            put("zoneAr", c.zoneAr)
                                            put("zoneEn", c.zoneEn)
                                            put("districtAr", c.districtAr)
                                            put("districtEn", c.districtEn)
                                            put("nameAr", c.nameAr)
                                            put("nameEn", c.nameEn)
                                            put("latitude", c.latitude)
                                            put("longitude", c.longitude)
                                            put("elevationMeters", c.elevationMeters)
                                            put("timeZoneId", c.timeZoneId)
                                            put("defaultMethodId", c.defaultMethodId)
                                            put("enabled", c.enabled)
                                            put("defaultFajrOffset", c.defaultFajrOffset)
                                            put("defaultSunriseOffset", c.defaultSunriseOffset)
                                            put("defaultDhuhrOffset", c.defaultDhuhrOffset)
                                            put("defaultAsrOffset", c.defaultAsrOffset)
                                            put("defaultMaghribOffset", c.defaultMaghribOffset)
                                            put("defaultIshaOffset", c.defaultIshaOffset)
                                        }
                                    )
                                }
                                exportedJsonText = arr.toString(2)
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(exportedJsonText))
                                showExportJsonDialog = true
                            },
                            modifier = Modifier.weight(1f).testTag("admin_export_regions_json_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (isAr) "تصدير المناطق JSON" else "Export JSON", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                importStatusMessage = null
                                showImportJsonDialog = true
                            },
                            modifier = Modifier.weight(1f).testTag("admin_import_regions_json_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (isAr) "استيراد مناطق JSON" else "Import JSON", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = scopeMode == 0,
                    onClick = { scopeMode = 0 },
                    label = { Text(if (isAr) "كل السحابية" else "All Cloud", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = scopeMode == 1,
                    onClick = { scopeMode = 1 },
                    modifier = Modifier.testTag("admin_filter_hadramawt_chip"),
                    label = { Text(if (isAr) "مناطق حضرموت" else "Hadramawt", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = scopeMode == 2,
                    onClick = { scopeMode = 2 },
                    label = { Text(if (isAr) HadramawtRegionsDatabase.ZONE_COAST_AR else HadramawtRegionsDatabase.ZONE_COAST_EN, style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = scopeMode == 3,
                    onClick = { scopeMode = 3 },
                    label = { Text(if (isAr) HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR else HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_EN, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        item {
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                label = { Text(if (isAr) "بحث بالاسم أو المديرية أو القطاع" else "Filter by name, district, or zone") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (filterQuery.isNotBlank()) {
                        IconButton(onClick = { filterQuery = "" }) { Icon(Icons.Filled.Close, contentDescription = strings.closeBtn) }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_city_filter_input")
            )
        }

        if (filteredRemote.isNotEmpty()) {
            item {
                Text(
                    text = if (isAr) "المناطق المدارة سحابياً (${filteredRemote.size})" else "Cloud-Managed Regions (${filteredRemote.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(filteredRemote, key = { it.id }) { city ->
                AdminCloudCityCard(
                    city = city,
                    isAr = isAr,
                    onEdit = {
                        prefillHadramawt = HadramawtRegionsDatabase.isHadramawt(city.toWorldCity())
                        editingCity = city
                    },
                    onDelete = { pendingDeleteCity = city },
                    onToggleEnabled = { newState -> viewModel.setCityEnabledAdmin(city, newState) },
                    onPreview = {
                        viewModel.selectWorldCity(city.toWorldCity(), usesFallback = false, context = context)
                        viewModel.showToast(if (isAr) "تم تطبيق ${city.nameAr} لحساب مواقيت الصلاة" else "${city.nameEn} selected")
                    }
                )
            }
        } else if (scopeMode == 0) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isAr) "لا توجد مناطق مضافة سحابياً بعد. اختر «مناطق حضرموت» لتعديل أي مديرية مدمجة أو اضغط «إضافة منطقة حضرموت» لإضافة قرية أو منطقة جديدة."
                        else "No cloud cities yet. Switch to \"Hadramawt\" to customize any built-in district or tap \"Add Hadramawt\" to add a new village/area.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        if (builtInHadramawt.isNotEmpty()) {
            item {
                Text(
                    text = if (isAr) "مناطق حضرموت المدمجة (${builtInHadramawt.size}) — اضغط تعديل لتخصيصها سحابياً"
                    else "Built-in Hadramawt Regions (${builtInHadramawt.size}) — Tap Edit to override in cloud",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(builtInHadramawt, key = { "bi_${it.id}" }) { city ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isAr) "${city.nameAr} (${city.nameEn})" else "${city.nameEn} (${city.nameAr})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = listOf(city.zoneAr, if (city.districtAr != city.nameAr) "مديرية ${city.districtAr}" else "").filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${"%.4f".format(Locale.US, city.latitude)}, ${"%.4f".format(Locale.US, city.longitude)} • ${city.elevationMeters.toInt()} م",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 11.sp
                            )
                        }
                        IconButton(onClick = {
                            prefillHadramawt = true
                            editingCity = CityDoc(
                                id = city.id,
                                nameAr = city.nameAr,
                                nameEn = city.nameEn,
                                countryAr = city.countryAr,
                                countryEn = city.countryEn,
                                countryCode = city.countryCode,
                                regionAr = city.regionAr,
                                regionEn = city.regionEn,
                                latitude = city.latitude,
                                longitude = city.longitude,
                                timeZoneId = city.timeZoneId,
                                defaultMethodId = city.defaultMethodId,
                                source = "Hadramawt Built-in Override",
                                verified = true,
                                elevationMeters = city.elevationMeters,
                                zoneAr = city.zoneAr,
                                zoneEn = city.zoneEn,
                                districtAr = city.districtAr,
                                districtEn = city.districtEn,
                                enabled = true
                            )
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = if (isAr) "تعديل ${city.nameAr}" else "Edit ${city.nameEn}", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet || editingCity != null) {
        CityEditorSheet(
            viewModel = viewModel,
            existingCity = editingCity,
            prefillHadramawt = prefillHadramawt,
            onDismiss = {
                showCreateSheet = false
                editingCity = null
                viewModel.clearRemoteCitySearch()
            }
        )
    }

    pendingDeleteCity?.let { city ->
        com.example.ui.admin.AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) city.nameAr else city.nameEn.ifBlank { city.nameAr },
            onConfirm = {
                viewModel.deleteCityAdmin(city.id)
                pendingDeleteCity = null
            },
            onDismiss = { pendingDeleteCity = null }
        )
    }

    if (showExportJsonDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showExportJsonDialog = false },
            title = { Text(if (isAr) "تصدير مناطق حضرموت (JSON)" else "Export Hadhramaut Regions (JSON)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isAr) "تم نسخ ملف JSON إلى الحافظة تلقائياً. يمكنك حفظه كنسخة احتياطية."
                        else "JSON copied to clipboard automatically for backup.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = exportedJsonText.take(2500),
                        onValueChange = {},
                        readOnly = true,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showExportJsonDialog = false }) { Text(strings.closeBtn) }
            }
        )
    }

    if (showImportJsonDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { if (!isImportingJson) showImportJsonDialog = false },
            title = { Text(if (isAr) "استيراد مناطق بصيغة JSON" else "Import Regions from JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isAr) "الصق مصفوفة JSON للمناطق. يتم التحقق من صحة الإحداثيات والمنطقة الزمنية لكل عنصر قبل الحفظ."
                        else "Paste a JSON array of regions. Coordinates and timezones are validated before saving.",
                        style = MaterialTheme.typography.labelSmall
                    )
                    OutlinedTextField(
                        value = importJsonText,
                        onValueChange = { importJsonText = it },
                        label = { Text("JSON Array") },
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("admin_import_regions_json_input")
                    )
                    importStatusMessage?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isImportingJson && importJsonText.isNotBlank(),
                    onClick = {
                        val parsed = runCatching {
                            val arr = org.json.JSONArray(importJsonText.trim())
                            buildList {
                                for (i in 0 until arr.length()) {
                                    val o = arr.getJSONObject(i)
                                    val candidate = WorldCity(
                                        id = o.optString("id", ""),
                                        countryCode = o.optString("countryCode", "YE").uppercase(Locale.US),
                                        countryAr = o.optString("countryAr", HadramawtRegionsDatabase.COUNTRY_AR),
                                        countryEn = o.optString("countryEn", HadramawtRegionsDatabase.COUNTRY_EN),
                                        regionAr = o.optString("regionAr", HadramawtRegionsDatabase.GOVERNORATE_AR),
                                        regionEn = o.optString("regionEn", HadramawtRegionsDatabase.GOVERNORATE_EN),
                                        zoneAr = o.optString("zoneAr", ""),
                                        zoneEn = o.optString("zoneEn", ""),
                                        districtAr = o.optString("districtAr", ""),
                                        districtEn = o.optString("districtEn", ""),
                                        nameAr = o.getString("nameAr"),
                                        nameEn = o.getString("nameEn"),
                                        latitude = o.getDouble("latitude"),
                                        longitude = o.getDouble("longitude"),
                                        elevationMeters = o.optDouble("elevationMeters", 0.0).coerceIn(0.0, 9000.0),
                                        timeZoneId = o.optString("timeZoneId", HadramawtRegionsDatabase.TIME_ZONE_ID),
                                        defaultMethodId = o.optString("defaultMethodId", HadramawtRegionsDatabase.DEFAULT_METHOD_ID),
                                        enabled = o.optBoolean("enabled", true),
                                        defaultFajrOffset = o.optInt("defaultFajrOffset", 0).coerceIn(-30, 30),
                                        defaultSunriseOffset = o.optInt("defaultSunriseOffset", 0).coerceIn(-30, 30),
                                        defaultDhuhrOffset = o.optInt("defaultDhuhrOffset", 0).coerceIn(-30, 30),
                                        defaultAsrOffset = o.optInt("defaultAsrOffset", 0).coerceIn(-30, 30),
                                        defaultMaghribOffset = o.optInt("defaultMaghribOffset", 0).coerceIn(-30, 30),
                                        defaultIshaOffset = o.optInt("defaultIshaOffset", 0).coerceIn(-30, 30)
                                    )
                                    val err = CityValidator.validate(candidate)
                                    require(err == null) { "${candidate.nameAr}: $err" }
                                    add(candidate)
                                }
                            }
                        }
                        parsed.onFailure { err ->
                            importStatusMessage = if (isAr) "خطأ في صيغة JSON: ${err.message}" else "Invalid JSON: ${err.message}"
                        }.onSuccess { list ->
                            if (list.isEmpty()) {
                                importStatusMessage = if (isAr) "المصفوفة فارغة" else "JSON array is empty"
                            } else {
                                isImportingJson = true
                                var done = 0
                                var failed = 0
                                list.forEach { c ->
                                    viewModel.saveCityAdmin(
                                        cityId = c.id.ifBlank { null },
                                        nameAr = c.nameAr,
                                        nameEn = c.nameEn,
                                        countryAr = c.countryAr,
                                        countryEn = c.countryEn,
                                        countryCode = c.countryCode,
                                        regionAr = c.regionAr,
                                        regionEn = c.regionEn,
                                        latitude = c.latitude,
                                        longitude = c.longitude,
                                        timeZoneId = c.timeZoneId,
                                        defaultMethodId = c.defaultMethodId,
                                        source = "Admin JSON Import",
                                        verified = true,
                                        elevationMeters = c.elevationMeters,
                                        zoneAr = c.zoneAr,
                                        zoneEn = c.zoneEn,
                                        districtAr = c.districtAr,
                                        districtEn = c.districtEn,
                                        defaultFajrOffset = c.defaultFajrOffset,
                                        defaultSunriseOffset = c.defaultSunriseOffset,
                                        defaultDhuhrOffset = c.defaultDhuhrOffset,
                                        defaultAsrOffset = c.defaultAsrOffset,
                                        defaultMaghribOffset = c.defaultMaghribOffset,
                                        defaultIshaOffset = c.defaultIshaOffset,
                                        enabled = c.enabled
                                    ) { ok ->
                                        if (ok) done++ else failed++
                                        if (done + failed == list.size) {
                                            isImportingJson = false
                                            importStatusMessage = if (isAr) "تم استيراد $done منطقة (فشل: $failed)" else "Imported $done regions (failed: $failed)"
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { Text(if (isAr) "استيراد وحفظ" else "Import & Save") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    enabled = !isImportingJson,
                    onClick = { showImportJsonDialog = false }
                ) { Text(strings.closeBtn) }
            }
        )
    }
}

@Composable
private fun AdminCloudCityCard(
    city: CityDoc,
    isAr: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onPreview: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (city.enabled) MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                RoundedCornerShape(16.dp)
            )
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${city.nameAr} (${city.nameEn})", fontWeight = FontWeight.Bold)
                        if (city.verified) {
                            Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = listOf(city.zoneAr, if (city.districtAr.isNotBlank()) "مديرية ${city.districtAr}" else "", city.regionAr.ifBlank { city.regionEn })
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${"%.4f".format(Locale.US, city.latitude)}, ${"%.4f".format(Locale.US, city.longitude)} • ${city.elevationMeters.toInt()} م • ${city.timeZoneId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp
                    )
                    val offsetSummary = listOf(
                        "فجر" to city.defaultFajrOffset,
                        "شروق" to city.defaultSunriseOffset,
                        "ظهر" to city.defaultDhuhrOffset,
                        "عصر" to city.defaultAsrOffset,
                        "مغرب" to city.defaultMaghribOffset,
                        "عشاء" to city.defaultIshaOffset
                    ).filter { it.second != 0L }
                        .joinToString("، ") { "${it.first} ${if (it.second > 0) "+${it.second}" else it.second}د" }
                    if (offsetSummary.isNotBlank()) {
                        Text(
                            text = if (isAr) "فروقات: $offsetSummary" else "Offsets: $offsetSummary",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 10.sp
                        )
                    }
                    val method = PrayerCalcMethod.fromId(city.defaultMethodId)
                    Text(
                        text = "${if (isAr) method.nameAr else method.nameEn} • ${city.source}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Switch(checked = city.enabled, onCheckedChange = onToggleEnabled)
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = onPreview,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Filled.MyLocation, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isAr) "معاينة وتطبيق مواقيت الصلاة" else "Apply & Preview Prayer Times", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CityEditorSheet(
    viewModel: MainViewModel,
    existingCity: CityDoc?,
    prefillHadramawt: Boolean,
    onDismiss: () -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val remoteResults by viewModel.remoteCityResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearchingRemoteCities.collectAsStateWithLifecycle()
    val searchError by viewModel.remoteCitySearchError.collectAsStateWithLifecycle()

    val isHdDefault = prefillHadramawt && existingCity == null

    var lookupQuery by remember { mutableStateOf("") }
    var nameAr by remember(existingCity) { mutableStateOf(existingCity?.nameAr.orEmpty()) }
    var nameEn by remember(existingCity) { mutableStateOf(existingCity?.nameEn.orEmpty()) }
    var countryAr by remember(existingCity, isHdDefault) { mutableStateOf(existingCity?.countryAr ?: if (isHdDefault) HadramawtRegionsDatabase.COUNTRY_AR else "") }
    var countryEn by remember(existingCity, isHdDefault) { mutableStateOf(existingCity?.countryEn ?: if (isHdDefault) HadramawtRegionsDatabase.COUNTRY_EN else "") }
    var regionAr by remember(existingCity, isHdDefault) { mutableStateOf(existingCity?.regionAr ?: if (isHdDefault) HadramawtRegionsDatabase.GOVERNORATE_AR else "") }
    var regionEn by remember(existingCity, isHdDefault) { mutableStateOf(existingCity?.regionEn ?: if (isHdDefault) HadramawtRegionsDatabase.GOVERNORATE_EN else "") }
    var countryCode by remember(existingCity, isHdDefault) { mutableStateOf(existingCity?.countryCode ?: if (isHdDefault) HadramawtRegionsDatabase.COUNTRY_CODE_YE else "") }
    var zoneAr by remember(existingCity, isHdDefault) { mutableStateOf(existingCity?.zoneAr ?: if (isHdDefault) HadramawtRegionsDatabase.ZONE_COAST_AR else "") }
    var zoneEn by remember(existingCity, isHdDefault) { mutableStateOf(existingCity?.zoneEn ?: if (isHdDefault) HadramawtRegionsDatabase.ZONE_COAST_EN else "") }
    var districtAr by remember(existingCity) { mutableStateOf(existingCity?.districtAr.orEmpty()) }
    var districtEn by remember(existingCity) { mutableStateOf(existingCity?.districtEn.orEmpty()) }
    var latText by remember(existingCity) { mutableStateOf(existingCity?.latitude?.let { "%.4f".format(Locale.US, it) }.orEmpty()) }
    var lngText by remember(existingCity) { mutableStateOf(existingCity?.longitude?.let { "%.4f".format(Locale.US, it) }.orEmpty()) }
    var elevText by remember(existingCity) { mutableStateOf(existingCity?.elevationMeters?.let { it.toInt().toString() } ?: "0") }
    var timeZoneId by remember(existingCity, isHdDefault) { mutableStateOf(existingCity?.timeZoneId ?: if (isHdDefault) HadramawtRegionsDatabase.TIME_ZONE_ID else "") }
    var defaultMethodId by remember(existingCity, isHdDefault) { mutableStateOf(existingCity?.defaultMethodId ?: if (isHdDefault) HadramawtRegionsDatabase.DEFAULT_METHOD_ID else "mwl") }
    var sourceLabel by remember(existingCity, isHdDefault) { mutableStateOf(existingCity?.source ?: if (isHdDefault) "Admin Manual Entry (Hadramawt)" else "Open-Meteo Geocoding") }
    var enabled by remember(existingCity) { mutableStateOf(existingCity?.enabled ?: true) }

    var fajrOff by remember(existingCity) { mutableIntStateOf(existingCity?.defaultFajrOffset?.toInt() ?: 0) }
    var sunriseOff by remember(existingCity) { mutableIntStateOf(existingCity?.defaultSunriseOffset?.toInt() ?: 0) }
    var dhuhrOff by remember(existingCity) { mutableIntStateOf(existingCity?.defaultDhuhrOffset?.toInt() ?: 0) }
    var asrOff by remember(existingCity) { mutableIntStateOf(existingCity?.defaultAsrOffset?.toInt() ?: 0) }
    var maghribOff by remember(existingCity) { mutableIntStateOf(existingCity?.defaultMaghribOffset?.toInt() ?: 0) }
    var ishaOff by remember(existingCity) { mutableIntStateOf(existingCity?.defaultIshaOffset?.toInt() ?: 0) }

    var isSaving by remember { mutableStateOf(false) }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(lookupQuery) {
        val trimmed = lookupQuery.trim()
        if (trimmed.length >= 2) {
            delay(400L)
            viewModel.searchRemoteCities(trimmed, isAr)
        } else if (trimmed.isEmpty()) {
            viewModel.clearRemoteCitySearch()
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        existingCity != null -> if (isAr) "تعديل منطقة / مدينة" else "Edit Region / City"
                        prefillHadramawt -> if (isAr) "إضافة منطقة في حضرموت" else "Add Hadramawt Region"
                        else -> if (isAr) "إضافة مدينة موثقة" else "Add Verified City"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, strings.closeBtn) }
            }

            // Optional verified lookup
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.TravelExplore, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isAr) "البحث السريع عن الإحداثيات (اختياري)" else "Quick Coordinate Lookup (Optional)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedTextField(
                        value = lookupQuery,
                        onValueChange = { lookupQuery = it },
                        label = { Text(if (isAr) "ابحث باسم المدينة أو القرية" else "Search city or village name") },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        trailingIcon = {
                            if (isSearching) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_city_lookup_input")
                    )

                    if (remoteResults.isNotEmpty()) {
                        remoteResults.take(4).forEach { result ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (nameAr.isBlank()) nameAr = result.nameAr
                                        if (nameEn.isBlank()) nameEn = result.nameEn
                                        if (countryAr.isBlank()) countryAr = result.countryAr
                                        if (countryEn.isBlank()) countryEn = result.countryEn
                                        if (regionAr.isBlank()) regionAr = result.regionAr
                                        if (regionEn.isBlank()) regionEn = result.regionEn
                                        countryCode = result.countryCode.uppercase(Locale.US)
                                        latText = "%.4f".format(Locale.US, result.latitude)
                                        lngText = "%.4f".format(Locale.US, result.longitude)
                                        timeZoneId = result.timeZoneId
                                        defaultMethodId = WorldCityDatabase.defaultMethodForCountry(countryCode)
                                        sourceLabel = "Open-Meteo Geocoding"
                                        validationMessage = null
                                        lookupQuery = ""
                                        viewModel.clearRemoteCitySearch()
                                    }
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("${result.nameEn} • ${result.regionEn.ifBlank { result.countryEn }} (${result.countryCode})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text("${"%.4f".format(Locale.US, result.latitude)}, ${"%.4f".format(Locale.US, result.longitude)} • ${result.timeZoneId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    } else if (!searchError.isNullOrBlank() && lookupQuery.trim().length >= 2) {
                        Text(searchError.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Sector / Zone selection for Hadramawt
            Text(if (isAr) "القطاع الجغرافي (لحضرموت)" else "Hadramawt Sector / Zone", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = zoneAr.isBlank(),
                    onClick = { zoneAr = ""; zoneEn = "" },
                    label = { Text(if (isAr) "غير محدد" else "None", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = zoneAr == HadramawtRegionsDatabase.ZONE_COAST_AR,
                    onClick = {
                        zoneAr = HadramawtRegionsDatabase.ZONE_COAST_AR
                        zoneEn = HadramawtRegionsDatabase.ZONE_COAST_EN
                    },
                    label = { Text(if (isAr) HadramawtRegionsDatabase.ZONE_COAST_AR else HadramawtRegionsDatabase.ZONE_COAST_EN, style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = zoneAr == HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR,
                    onClick = {
                        zoneAr = HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR
                        zoneEn = HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_EN
                    },
                    label = { Text(if (isAr) HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR else HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_EN, style = MaterialTheme.typography.labelSmall) }
                )
            }

            HorizontalDivider()

            Text(if (isAr) "البيانات الأساسية" else "Basic Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("اسم المنطقة / القرية بالعربية *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("admin_city_name_ar"))
            OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Region Name (English) *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("admin_city_name_en"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = districtAr, onValueChange = { districtAr = it }, label = { Text("المديرية (عربي)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = districtEn, onValueChange = { districtEn = it }, label = { Text("District (EN)") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = countryAr, onValueChange = { countryAr = it }, label = { Text("الدولة (عربي) *") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = countryEn, onValueChange = { countryEn = it }, label = { Text("Country (EN) *") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = countryCode, onValueChange = { countryCode = it.uppercase(Locale.US).take(2) }, label = { Text("رمز ISO *") }, singleLine = true, modifier = Modifier.weight(0.6f))
                OutlinedTextField(value = regionAr, onValueChange = { regionAr = it }, label = { Text("المحافظة (عربي)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = regionEn, onValueChange = { regionEn = it }, label = { Text("Gov. (EN)") }, singleLine = true, modifier = Modifier.weight(1f))
            }

            HorizontalDivider()

            Text(if (isAr) "الإحداثيات والارتفاع والمنطقة الزمنية" else "Coordinates, Elevation & Timezone", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = latText,
                    onValueChange = { latText = it },
                    label = { Text("خط العرض Lat *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("admin_city_lat_input")
                )
                OutlinedTextField(
                    value = lngText,
                    onValueChange = { lngText = it },
                    label = { Text("خط الطول Lng *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("admin_city_lng_input")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = elevText,
                    onValueChange = { elevText = it },
                    label = { Text("الارتفاع (متر)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("admin_city_elev_input")
                )
                OutlinedTextField(
                    value = timeZoneId,
                    onValueChange = { timeZoneId = it },
                    label = { Text("المنطقة الزمنية *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // Enable/Disable toggle
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (isAr) "تفعيل المنطقة للمستخدمين" else "Enable region for users", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(if (isAr) "إخفاء المنطقة مؤقتاً عند التعطيل" else "Hide region from picker when disabled", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = enabled, onCheckedChange = { enabled = it }, modifier = Modifier.testTag("admin_city_enabled_switch"))
            }

            HorizontalDivider()

            // Default Calculation Method
            Text(if (isAr) "طريقة الحساب الافتراضية" else "Default Calculation Method", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PrayerCalcMethod.entries.forEach { method ->
                    FilterChip(
                        selected = defaultMethodId == method.id,
                        onClick = { defaultMethodId = method.id },
                        label = { Text(if (isAr) method.nameAr else method.nameEn, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            // Per-prayer manual minute offset calibration (-30..+30)
            Text(if (isAr) "فروقات الدقائق الافتراضية للمنطقة (-30..+30)" else "Default Minute Offsets (-30..+30)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OffsetStepper(strings.fajr, fajrOff) { fajrOff = it.coerceIn(-30, 30) }
            OffsetStepper(strings.sunrise, sunriseOff) { sunriseOff = it.coerceIn(-30, 30) }
            OffsetStepper(strings.dhuhr, dhuhrOff) { dhuhrOff = it.coerceIn(-30, 30) }
            OffsetStepper(strings.asr, asrOff) { asrOff = it.coerceIn(-30, 30) }
            OffsetStepper(strings.maghrib, maghribOff) { maghribOff = it.coerceIn(-30, 30) }
            OffsetStepper(strings.isha, ishaOff) { ishaOff = it.coerceIn(-30, 30) }

            validationMessage?.let { msg ->
                Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val lat = latText.trim().replace(',', '.').toDoubleOrNull()
                    val lng = lngText.trim().replace(',', '.').toDoubleOrNull()
                    val elev = elevText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
                    if (lat == null || lng == null || !CityValidator.isValidCoordinates(lat, lng)) {
                        validationMessage = if (isAr) "يرجى إدخال خط عرض وطول صحيحين."
                        else "Please enter valid latitude and longitude."
                        return@Button
                    }
                    val resolvedDistrictAr = districtAr.trim().ifBlank { nameAr.trim() }
                    val resolvedDistrictEn = districtEn.trim().ifBlank { nameEn.trim() }
                    val candidate = WorldCity(
                        id = existingCity?.id ?: CityValidator.sanitizeCityId(countryCode, nameEn.ifBlank { nameAr }),
                        countryCode = countryCode.uppercase(Locale.US),
                        countryAr = countryAr.trim(),
                        countryEn = countryEn.trim(),
                        regionAr = regionAr.trim(),
                        regionEn = regionEn.trim(),
                        nameAr = nameAr.trim(),
                        nameEn = nameEn.trim(),
                        latitude = lat,
                        longitude = lng,
                        timeZoneId = timeZoneId.trim(),
                        defaultMethodId = defaultMethodId,
                        elevationMeters = elev.coerceIn(0.0, 9000.0),
                        zoneAr = zoneAr.trim(),
                        zoneEn = zoneEn.trim(),
                        districtAr = resolvedDistrictAr,
                        districtEn = resolvedDistrictEn,
                        defaultFajrOffset = fajrOff,
                        defaultSunriseOffset = sunriseOff,
                        defaultDhuhrOffset = dhuhrOff,
                        defaultAsrOffset = asrOff,
                        defaultMaghribOffset = maghribOff,
                        defaultIshaOffset = ishaOff,
                        enabled = enabled
                    )
                    val err = CityValidator.validate(candidate)
                    if (err != null) {
                        validationMessage = err
                        return@Button
                    }
                    isSaving = true
                    viewModel.saveCityAdmin(
                        cityId = existingCity?.id,
                        nameAr = candidate.nameAr,
                        nameEn = candidate.nameEn,
                        countryAr = candidate.countryAr,
                        countryEn = candidate.countryEn,
                        countryCode = candidate.countryCode,
                        regionAr = candidate.regionAr,
                        regionEn = candidate.regionEn,
                        latitude = candidate.latitude,
                        longitude = candidate.longitude,
                        timeZoneId = candidate.timeZoneId,
                        defaultMethodId = candidate.defaultMethodId,
                        source = sourceLabel,
                        verified = true,
                        elevationMeters = candidate.elevationMeters,
                        zoneAr = candidate.zoneAr,
                        zoneEn = candidate.zoneEn,
                        districtAr = candidate.districtAr,
                        districtEn = candidate.districtEn,
                        defaultFajrOffset = candidate.defaultFajrOffset,
                        defaultSunriseOffset = candidate.defaultSunriseOffset,
                        defaultDhuhrOffset = candidate.defaultDhuhrOffset,
                        defaultAsrOffset = candidate.defaultAsrOffset,
                        defaultMaghribOffset = candidate.defaultMaghribOffset,
                        defaultIshaOffset = candidate.defaultIshaOffset,
                        enabled = candidate.enabled
                    ) { ok ->
                        isSaving = false
                        if (ok) onDismiss()
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_city_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isSaving) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text(strings.saveBtn, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun OffsetStepper(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            IconButton(onClick = { onChange(value - 1) }) {
                Icon(Icons.Filled.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(18.dp))
            }
            Text(
                text = if (value > 0) "+$value د" else "$value د",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(56.dp),
                textAlign = TextAlign.Center
            )
            IconButton(onClick = { onChange(value + 1) }) {
                Icon(Icons.Filled.Add, contentDescription = "Increase $label", modifier = Modifier.size(18.dp))
            }
        }
    }
}
