package com.example.ui

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TravelExplore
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AsrMadhab
import com.example.data.HadramawtRegionsDatabase
import com.example.data.OfflinePrayerCalculator
import com.example.data.PrayerAlarmScheduler
import com.example.data.PrayerCalcMethod
import com.example.data.WorldCityDatabase
import com.example.model.CityPrayerSettings
import com.example.model.HighLatitudeRule
import com.example.model.PrayerSoundOption
import com.example.model.WorldCity
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityPickerSheet(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onSelectCity: (WorldCity) -> Unit,
    onRequestGps: () -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val allCities by viewModel.worldCities.collectAsStateWithLifecycle()
    val countries by viewModel.countries.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteCities.collectAsStateWithLifecycle()
    val recentCities by viewModel.recentCities.collectAsStateWithLifecycle()
    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val remoteResults by viewModel.remoteCityResults.collectAsStateWithLifecycle()
    val isSearchingRemote by viewModel.isSearchingRemoteCities.collectAsStateWithLifecycle()
    val remoteError by viewModel.remoteCitySearchError.collectAsStateWithLifecycle()

    var tabIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCountryCode by remember { mutableStateOf<String?>(null) }
    var selectedHadramawtZone by remember { mutableStateOf<String?>(null) }

    // Live debounced autocomplete against Open-Meteo Geocoding while typing
    LaunchedEffect(searchQuery, isAr) {
        val trimmed = searchQuery.trim()
        if (trimmed.length >= 2) {
            delay(350L)
            viewModel.searchRemoteCities(trimmed, isAr)
        } else if (trimmed.isEmpty()) {
            viewModel.clearRemoteCitySearch()
        }
    }

    val filteredCities = remember(allCities, searchQuery, selectedCountryCode) {
        WorldCityDatabase.searchCities(allCities, searchQuery, selectedCountryCode)
    }
    val hadramawtCities = remember(allCities, searchQuery, selectedHadramawtZone) {
        HadramawtRegionsDatabase.searchHadramawt(allCities, searchQuery, selectedHadramawtZone)
    }
    val autocompleteSuggestions = remember(filteredCities, remoteResults, searchQuery) {
        if (searchQuery.trim().length < 2) emptyList()
        else WorldCityDatabase.buildSuggestions(filteredCities, remoteResults, limit = 8)
    }
    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAr) "اختيار المدينة والموقع" else "Select City & Location",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, strings.closeBtn) }
            }

            // GPS auto-detect button
            Button(
                onClick = {
                    onDismiss()
                    onRequestGps()
                },
                modifier = Modifier.fillMaxWidth().testTag("city_sheet_gps_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.MyLocation, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isAr) "تحديد موقعي تلقائياً (GPS)" else "Auto-Detect My Location (GPS)")
            }

            // Search box (AR & EN) + Online small-town search trigger
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    if (it.isBlank()) viewModel.clearRemoteCitySearch()
                },
                label = { Text(if (isAr) "ابحث بالعربية أو الإنجليزية (مدينة/محافظة/دولة)" else "Search city, region, or country (AR/EN)") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            viewModel.clearRemoteCitySearch()
                        }) { Icon(Icons.Filled.Close, null) }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("city_search_input")
            )

            // Instant live autocomplete suggestion chips while typing
            if (autocompleteSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("city_autocomplete_row"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSearchingRemote) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    }
                    autocompleteSuggestions.forEach { sug ->
                        FilterChip(
                            selected = sug.id == activeCity.id,
                            onClick = { onSelectCity(sug) },
                            label = {
                                Text(
                                    text = "${if (isAr) sug.nameAr else sug.nameEn} (${sug.countryCode})",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            // Tabs: Search/All | Hadramawt | Countries | Favorites
            PrimaryTabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0; selectedCountryCode = null },
                    text = { Text(if (isAr) "المدن" else "Cities", maxLines = 1) })
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    modifier = Modifier.testTag("city_tab_hadramawt"),
                    text = { Text(if (isAr) "حضرموت" else "Hadramawt", maxLines = 1) }
                )
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 },
                    text = { Text(if (isAr) "الدول" else "Countries", maxLines = 1) })
                Tab(selected = tabIndex == 3, onClick = { tabIndex = 3 },
                    text = { Text(if (isAr) "المفضلة" else "Favs", maxLines = 1) })
            }

            when (tabIndex) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        if (searchQuery.trim().length >= 2) {
                            item {
                                OutlinedButton(
                                    onClick = { viewModel.searchRemoteCities(searchQuery, isAr) },
                                    modifier = Modifier.fillMaxWidth().testTag("search_small_town_online_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (isSearchingRemote) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Filled.TravelExplore, null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isAr) "البحث عن «${searchQuery.trim()}» في المدن والقرى حول العالم"
                                        else "Search \"${searchQuery.trim()}\" in towns worldwide (online)",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (remoteResults.isNotEmpty()) {
                            item {
                                Text(
                                    if (isAr) "نتائج البحث العالمي عبر الإنترنت" else "Global Online Results",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(remoteResults, key = { it.id }) { city ->
                                CityListRow(
                                    city = city,
                                    isAr = isAr,
                                    isSelected = city.id == activeCity.id,
                                    isFavorite = city.id in favoriteIds,
                                    onSelect = { onSelectCity(city) },
                                    onToggleFav = { viewModel.toggleFavoriteCity(city) }
                                )
                            }
                            item { HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp)) }
                        } else if (!remoteError.isNullOrBlank()) {
                            item {
                                Text(remoteError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        if (searchQuery.isBlank() && recentCities.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.History, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text(
                                            if (isAr) "آخر المدن المستخدمة" else "Recently Used Cities",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    TextButton(onClick = { viewModel.clearRecentCities() }, modifier = Modifier.testTag("clear_recent_cities_btn")) {
                                        Text(if (isAr) "مسح" else "Clear", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            items(recentCities.take(5), key = { "recent_${it.id}" }) { city ->
                                CityListRow(
                                    city = city,
                                    isAr = isAr,
                                    isSelected = city.id == activeCity.id,
                                    isFavorite = city.id in favoriteIds,
                                    onSelect = { onSelectCity(city) },
                                    onToggleFav = { viewModel.toggleFavoriteCity(city) }
                                )
                            }
                            item { HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp)) }
                        }

                        item {
                            Text(
                                if (isAr) "قاعدة البيانات المدمجة والسحابية: ${filteredCities.size} مدينة"
                                else "Offline & Cloud Database: ${filteredCities.size} cities",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        items(filteredCities, key = { it.id }) { city ->
                            CityListRow(
                                city = city,
                                isAr = isAr,
                                isSelected = city.id == activeCity.id,
                                isFavorite = city.id in favoriteIds,
                                onSelect = { onSelectCity(city) },
                                onToggleFav = { viewModel.toggleFavoriteCity(city) }
                            )
                        }
                    }
                }
                1 -> {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedHadramawtZone == null,
                                onClick = { selectedHadramawtZone = null },
                                modifier = Modifier.testTag("hadramawt_zone_all_chip"),
                                label = { Text(if (isAr) "الكل (${HadramawtRegionsDatabase.searchHadramawt(allCities, searchQuery, null).size})" else "All", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = selectedHadramawtZone == HadramawtRegionsDatabase.ZONE_COAST_AR,
                                onClick = { selectedHadramawtZone = HadramawtRegionsDatabase.ZONE_COAST_AR },
                                modifier = Modifier.testTag("hadramawt_zone_coast_chip"),
                                label = { Text(if (isAr) HadramawtRegionsDatabase.ZONE_COAST_AR else HadramawtRegionsDatabase.ZONE_COAST_EN, style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = selectedHadramawtZone == HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR,
                                onClick = { selectedHadramawtZone = HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR },
                                modifier = Modifier.testTag("hadramawt_zone_valley_chip"),
                                label = { Text(if (isAr) HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR else HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_EN, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        Text(
                            text = if (isAr) "حضرموت (اليمن) • ${hadramawtCities.size} مديرية ومنطقة • حساب محلي حسب الإحداثيات والارتفاع"
                            else "Hadramawt (Yemen) • ${hadramawtCities.size} districts & areas • Offline per-coordinate calculation",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(hadramawtCities, key = { "hd_${it.id}" }) { city ->
                                CityListRow(
                                    city = city,
                                    isAr = isAr,
                                    isSelected = city.id == activeCity.id,
                                    isFavorite = city.id in favoriteIds,
                                    onSelect = { onSelectCity(city) },
                                    onToggleFav = { viewModel.toggleFavoriteCity(city) }
                                )
                            }
                        }
                    }
                }
                2 -> {
                    if (selectedCountryCode == null) {
                        val filteredCountries = remember(countries, searchQuery) {
                            val q = WorldCityDatabase.normalizeForSearch(searchQuery)
                            if (q.isEmpty()) countries else countries.filter {
                                WorldCityDatabase.normalizeForSearch(it.nameAr).contains(q) ||
                                    WorldCityDatabase.normalizeForSearch(it.nameEn).contains(q) ||
                                    it.code.lowercase(Locale.US).contains(q)
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(filteredCountries, key = { it.code }) { country ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedCountryCode = country.code }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(Icons.Filled.Public, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                            Column {
                                                Text(if (isAr) country.nameAr else country.nameEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(if (isAr) country.nameEn else country.nameAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Text(
                                            if (isAr) "${country.cityCount} مدينة" else "${country.cityCount} cities",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val countryObj = countries.firstOrNull { it.code == selectedCountryCode }
                        val baseCountryCities = allCities.filter { it.countryCode == selectedCountryCode }
                        val countryCities = remember(baseCountryCities, selectedCountryCode, selectedHadramawtZone) {
                            if (selectedCountryCode == HadramawtRegionsDatabase.COUNTRY_CODE_YE && !selectedHadramawtZone.isNullOrBlank()) {
                                baseCountryCities.filter { it.zoneAr == selectedHadramawtZone }
                            } else baseCountryCities
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            TextButton(onClick = { selectedCountryCode = null; selectedHadramawtZone = null }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "كل الدول • ${countryObj?.nameAr.orEmpty()}" else "All Countries • ${countryObj?.nameEn.orEmpty()}")
                            }
                            if (selectedCountryCode == HadramawtRegionsDatabase.COUNTRY_CODE_YE) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedHadramawtZone == null,
                                        onClick = { selectedHadramawtZone = null },
                                        label = { Text(if (isAr) "كل اليمن" else "All Yemen", style = MaterialTheme.typography.labelSmall) }
                                    )
                                    FilterChip(
                                        selected = selectedHadramawtZone == HadramawtRegionsDatabase.ZONE_COAST_AR,
                                        onClick = { selectedHadramawtZone = HadramawtRegionsDatabase.ZONE_COAST_AR },
                                        label = { Text(if (isAr) HadramawtRegionsDatabase.ZONE_COAST_AR else HadramawtRegionsDatabase.ZONE_COAST_EN, style = MaterialTheme.typography.labelSmall) }
                                    )
                                    FilterChip(
                                        selected = selectedHadramawtZone == HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR,
                                        onClick = { selectedHadramawtZone = HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR },
                                        label = { Text(if (isAr) HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR else HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_EN, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                items(countryCities, key = { it.id }) { city ->
                                    CityListRow(
                                        city = city,
                                        isAr = isAr,
                                        isSelected = city.id == activeCity.id,
                                        isFavorite = city.id in favoriteIds,
                                        onSelect = { onSelectCity(city) },
                                        onToggleFav = { viewModel.toggleFavoriteCity(city) }
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (favorites.isEmpty() && recentCities.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                if (isAr) "اضغط على النجمة بجانب أي مدينة لحفظها في المفضلة للوصول السريع."
                                else "Tap the star next to any city to save it here for quick access.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            if (favorites.isNotEmpty()) {
                                item {
                                    Text(
                                        if (isAr) "المدن المفضلة" else "Favorite Cities",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                items(favorites, key = { "fav_${it.id}" }) { city ->
                                    CityListRow(
                                        city = city,
                                        isAr = isAr,
                                        isSelected = city.id == activeCity.id,
                                        isFavorite = true,
                                        onSelect = { onSelectCity(city) },
                                        onToggleFav = { viewModel.toggleFavoriteCity(city) }
                                    )
                                }
                            }
                            if (recentCities.isNotEmpty()) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            if (isAr) "آخر المدن المستخدمة" else "Recently Used",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        TextButton(onClick = { viewModel.clearRecentCities() }) {
                                            Text(if (isAr) "مسح" else "Clear", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                items(recentCities, key = { "fav_recent_${it.id}" }) { city ->
                                    CityListRow(
                                        city = city,
                                        isAr = isAr,
                                        isSelected = city.id == activeCity.id,
                                        isFavorite = city.id in favoriteIds,
                                        onSelect = { onSelectCity(city) },
                                        onToggleFav = { viewModel.toggleFavoriteCity(city) }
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

@Composable
private fun CityListRow(
    city: WorldCity,
    isAr: Boolean,
    isSelected: Boolean,
    isFavorite: Boolean,
    onSelect: () -> Unit,
    onToggleFav: () -> Unit
) {
    val bg = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest
    val border = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isAr) city.nameAr else city.nameEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (isSelected) {
                        Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }
                val zone = if (isAr) city.zoneAr else city.zoneEn
                val district = if (isAr) city.districtAr else city.districtEn
                val region = if (isAr) city.regionAr else city.regionEn
                val country = if (isAr) city.countryAr else city.countryEn
                val subtitle = if (zone.isNotBlank()) {
                    val distPart = if (district.isNotBlank() && district != (if (isAr) city.nameAr else city.nameEn)) {
                        if (isAr) "مديرية $district" else district
                    } else ""
                    listOf(zone, distPart, region).filter { it.isNotBlank() }.joinToString(" • ")
                } else {
                    listOf(region, country).filter { it.isNotBlank() }.joinToString(" • ")
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val elevSuffix = if (city.elevationMeters > 0.0) {
                    if (isAr) " • ${city.elevationMeters.toInt()} م" else " • ${city.elevationMeters.toInt()}m"
                } else ""
                Text(
                    text = "${city.timeZoneId} • ${"%.3f".format(Locale.US, city.latitude)}, ${"%.3f".format(Locale.US, city.longitude)}$elevSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    fontSize = 10.sp
                )
            }
            IconButton(onClick = onToggleFav) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = if (isAr) "حفظ في المفضلة" else "Favorite",
                    tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerSettingsSheet(
    city: WorldCity,
    initialSettings: CityPrayerSettings,
    globalUse24Hour: Boolean = initialSettings.use24Hour,
    onToggleGlobal24Hour: ((Boolean) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (CityPrayerSettings) -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    var draft by remember(initialSettings) { mutableStateOf(initialSettings) }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (uri != null) {
                draft = draft.copy(
                    soundOptionId = PrayerSoundOption.CUSTOM.id,
                    customSoundUri = uri.toString()
                )
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isAr) "إعدادات الصلاة للمدينة" else "City Prayer Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    val elevPart = if (city.elevationMeters > 0.0) {
                        if (isAr) " • ${city.elevationMeters.toInt()} م" else " • ${city.elevationMeters.toInt()}m"
                    } else ""
                    val zonePart = if (city.zoneAr.isNotBlank()) " • ${if (isAr) city.zoneAr else city.zoneEn}" else ""
                    Text(
                        "${if (isAr) city.nameAr else city.nameEn}$zonePart • ${city.timeZoneId}$elevPart",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { draft = CityPrayerSettings.forCity(city) }) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = "Reset")
                }
            }

            // 1. Calculation Method (16 official methods)
            Text(if (isAr) "طريقة الحساب المعتمدة" else "Calculation Method", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PrayerCalcMethod.entries.forEach { method ->
                    val selected = draft.calcMethodId == method.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .clickable { draft = draft.copy(calcMethodId = method.id) }
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (isAr) method.nameAr else method.nameEn, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(method.summaryEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            HorizontalDivider()

            // 2. Asr Madhab
            Text(if (isAr) "مذهب حساب صلاة العصر" else "Asr Juristic Method (Madhab)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AsrMadhab.entries.forEach { madhab ->
                    FilterChip(
                        selected = draft.asrMadhabId == madhab.id,
                        onClick = { draft = draft.copy(asrMadhabId = madhab.id) },
                        label = { Text(if (isAr) madhab.nameAr else madhab.nameEn, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            // 3. High-Latitude Rule
            Text(if (isAr) "معالجة خطوط العرض المرتفعة (أوروبا/كندا/الشمال)" else "High-Latitude Adjustment", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HighLatitudeRule.entries.forEach { rule ->
                    FilterChip(
                        selected = draft.highLatRuleId == rule.id,
                        onClick = { draft = draft.copy(highLatRuleId = rule.id) },
                        label = { Text(if (isAr) rule.nameAr else rule.nameEn, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            // 3b. Elevation horizon dip (off by default for inland valley accuracy)
            if (city.elevationMeters >= 50.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isAr) "احتساب انخفاض الأفق للارتفاع (${city.elevationMeters.toInt()} م)" else "Apply Elevation Horizon Dip (${city.elevationMeters.toInt()} m)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            if (isAr) "معطّل افتراضياً للمدن الجبلية والوديان لمطابقة تقويم أم القرى" else "Off by default so valley towns match Umm al-Qura",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = draft.useElevationAdjustment,
                        onCheckedChange = { draft = draft.copy(useElevationAdjustment = it) },
                        modifier = Modifier.testTag("toggle_elevation_dip_switch")
                    )
                }
            }

            // 3c. Optional custom approved Fajr/Isha twilight angles
            val selectedMethod = PrayerCalcMethod.fromId(draft.calcMethodId)
            val customFajrActive = draft.customFajrAngle != null
            val customIshaActive = draft.customIshaAngle != null
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isAr) "زاوية فجر مخصصة (الافتراضي ${selectedMethod.fajrAngle}°)" else "Custom Fajr Angle (default ${selectedMethod.fajrAngle}°)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = customFajrActive,
                        onCheckedChange = { enabled ->
                            draft = draft.copy(customFajrAngle = if (enabled) selectedMethod.fajrAngle else null)
                        },
                        modifier = Modifier.testTag("toggle_custom_fajr_angle")
                    )
                }
                if (customFajrActive) {
                    val curAngle = draft.customFajrAngle ?: selectedMethod.fajrAngle
                    StepperSettingRow(
                        label = if (isAr) "زاوية الفجر المعتمدة" else "Approved Fajr Angle",
                        valueLabel = "${"%.1f".format(Locale.US, curAngle)}°",
                        onMinus = { draft = draft.copy(customFajrAngle = (curAngle - 0.5).coerceIn(10.0, 25.0)) },
                        onPlus = { draft = draft.copy(customFajrAngle = (curAngle + 0.5).coerceIn(10.0, 25.0)) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isAr) "زاوية عشاء مخصصة (تلغي الفارق الثابت)" else "Custom Isha Angle (overrides fixed min)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = customIshaActive,
                        onCheckedChange = { enabled ->
                            draft = draft.copy(customIshaAngle = if (enabled) (selectedMethod.ishaAngle ?: 17.5) else null)
                        },
                        modifier = Modifier.testTag("toggle_custom_isha_angle")
                    )
                }
                if (customIshaActive) {
                    val curIshaAngle = draft.customIshaAngle ?: (selectedMethod.ishaAngle ?: 17.5)
                    StepperSettingRow(
                        label = if (isAr) "زاوية العشاء المعتمدة" else "Approved Isha Angle",
                        valueLabel = "${"%.1f".format(Locale.US, curIshaAngle)}°",
                        onMinus = { draft = draft.copy(customIshaAngle = (curIshaAngle - 0.5).coerceIn(10.0, 25.0)) },
                        onPlus = { draft = draft.copy(customIshaAngle = (curIshaAngle + 0.5).coerceIn(10.0, 25.0)) }
                    )
                }
            }

            // 4. Time format toggle (synced to global app preference)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (isAr) "تنسيق الوقت (24 ساعة)" else "Time Format (24-Hour)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        com.example.data.TimeDateFormatter.sampleTime(globalUse24Hour, isAr),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Switch(
                    checked = if (onToggleGlobal24Hour != null) globalUse24Hour else draft.use24Hour,
                    onCheckedChange = { is24 ->
                        if (onToggleGlobal24Hour != null) onToggleGlobal24Hour(is24)
                        else draft = draft.copy(use24Hour = is24)
                    }
                )
            }

            HorizontalDivider()

            // 5. Pre-prayer alert
            Text(if (isAr) "تنبيه قبل موعد الصلاة (بالدقائق)" else "Pre-Prayer Alert (minutes before)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0, 5, 10, 15, 20, 30).forEach { min ->
                    FilterChip(
                        selected = draft.preAlertMinutes == min,
                        onClick = { draft = draft.copy(preAlertMinutes = min) },
                        label = {
                            Text(
                                if (min == 0) (if (isAr) "إيقاف" else "Off")
                                else (if (isAr) "$min د" else "$min m")
                            )
                        }
                    )
                }
            }

            // 6. Iqama alerts
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (isAr) "تنبيهات الإقامة" else "Iqama Alerts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(if (isAr) "تذكير بعد الأذان بمدة محددة لكل صلاة" else "Alert after Adhan per prayer", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = draft.iqamaEnabled, onCheckedChange = { draft = draft.copy(iqamaEnabled = it) })
            }
            if (draft.iqamaEnabled) {
                listOf("fajr" to strings.fajr, "dhuhr" to strings.dhuhr, "asr" to strings.asr, "maghrib" to strings.maghrib, "isha" to strings.isha).forEach { (key, label) ->
                    val mins = draft.iqamaMinutesFor(key)
                    StepperSettingRow(
                        label = "$label (${if (isAr) "إقامة" else "Iqama"})",
                        valueLabel = if (isAr) "+$mins د" else "+$mins min",
                        onMinus = { draft = draft.withIqamaMinutes(key, mins - 1) },
                        onPlus = { draft = draft.withIqamaMinutes(key, mins + 1) }
                    )
                }
            }

            HorizontalDivider()

            // 7. Alert Sound customization
            Text(if (isAr) "صوت تنبيه الأذان والإقامة" else "Alert Sound", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PrayerSoundOption.entries.forEach { opt ->
                    FilterChip(
                        selected = draft.soundOptionId == opt.id,
                        onClick = {
                            if (opt == PrayerSoundOption.CUSTOM) {
                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION or RingtoneManager.TYPE_ALARM)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                                    if (draft.customSoundUri.isNotBlank()) {
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(draft.customSoundUri))
                                    }
                                }
                                ringtoneLauncher.launch(intent)
                            } else {
                                draft = draft.copy(soundOptionId = opt.id)
                            }
                        },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.NotificationsActive, null, modifier = Modifier.size(16.dp))
                                Text(if (isAr) opt.nameAr else opt.nameEn)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedButton(
                    onClick = {
                        PrayerAlarmScheduler.previewSound(
                            context,
                            PrayerSoundOption.fromId(draft.soundOptionId),
                            draft.customSoundUri
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "تجربة صوت التنبيه" else "Preview Alert Sound")
                }
            }

            HorizontalDivider()

            // 8. Manual minute offsets for official local mosque calibration
            Text(
                if (isAr) "تعديل الدقائق يدوياً (مطابقة تقويم المسجد المحلي)" else "Manual Minute Adjustments (Local Mosque Match)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            listOf(
                "fajr" to strings.fajr, "sunrise" to strings.sunrise, "dhuhr" to strings.dhuhr,
                "asr" to strings.asr, "maghrib" to strings.maghrib, "isha" to strings.isha
            ).forEach { (key, label) ->
                val curOff = draft.offsetFor(key)
                val signText = if (curOff > 0) "+$curOff" else "$curOff"
                StepperSettingRow(
                    label = label,
                    valueLabel = if (isAr) "$signText د" else "$signText min",
                    onMinus = { draft = draft.withOffset(key, curOff - 1) },
                    onPlus = { draft = draft.withOffset(key, curOff + 1) }
                )
            }

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = { onSave(draft) },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_prayer_settings_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(strings.saveBtn, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StepperSettingRow(
    label: String,
    valueLabel: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            IconButton(onClick = onMinus) { Icon(Icons.Filled.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(18.dp)) }
            Text(valueLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.width(62.dp), textAlign = TextAlign.Center)
            IconButton(onClick = onPlus) { Icon(Icons.Filled.Add, contentDescription = "Increase $label", modifier = Modifier.size(18.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyCalendarSheet(
    city: WorldCity,
    settings: CityPrayerSettings,
    hijriDayOffset: Int = 0,
    onDismiss: () -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val tz = remember(city.timeZoneId) { OfflinePrayerCalculator.resolveTimeZone(city.timeZoneId) }
    val initCal = remember(tz) { Calendar.getInstance(tz) }
    var year by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var month0 by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }

    val monthLabel = remember(year, month0, isAr, tz) {
        val c = Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month0)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", if (isAr) Locale("ar") else Locale.US).apply { timeZone = tz }.format(c.time)
    }

    val schedule = remember(city, settings, year, month0, hijriDayOffset) {
        OfflinePrayerCalculator.calculateMonth(city, year, month0, settings, hijriDayOffset)
    }
    val method = PrayerCalcMethod.fromId(settings.calcMethodId)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isAr) "التقويم الشهري لمواقيت الصلاة" else "Monthly Prayer Calendar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${if (isAr) city.nameAr else city.nameEn} • ${if (isAr) method.nameAr else method.nameEn} • ${city.timeZoneId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, strings.closeBtn) }
            }

            // Month navigator
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (month0 == 0) { month0 = 11; year -= 1 } else month0 -= 1
                    }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(monthLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val dstNote = schedule.any { it.isDstActive }
                        if (dstNote) {
                            Text(
                                if (isAr) "يتضمن توقيتاً صيفياً (DST)" else "Includes Daylight Saving Time (DST)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 10.sp
                            )
                        }
                    }

                    IconButton(onClick = {
                        if (month0 == 11) { month0 = 0; year += 1 } else month0 += 1
                    }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, null) }
                }
            }

            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isAr) "اليوم" else "Day", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.3f))
                Text(strings.fajr, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text(strings.sunrise, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text(strings.dhuhr, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text(strings.asr, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text(strings.maghrib, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text(strings.isha, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(schedule, key = { it.dayOfMonth }) { row ->
                    val bg = if (row.isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    else if (row.dayOfMonth % 2 == 0) MaterialTheme.colorScheme.surfaceContainerLow
                    else MaterialTheme.colorScheme.surface
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bg, RoundedCornerShape(8.dp))
                            .then(
                                if (row.isToday) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                else Modifier
                            )
                            .padding(horizontal = 6.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.3f)) {
                            Text(
                                "${row.dayOfMonth} ${if (isAr) row.weekdayAr.take(4) else row.weekdayEn}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (row.isToday) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                "${row.hijriDay} ${if (isAr) row.hijriMonthAr.take(5) else row.hijriMonthEn.take(3)}${if (row.isDstActive) " • DST" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        val use24 = com.example.data.LocalUse24Hour.current
                        val fmt = { t: String ->
                            com.example.data.TimeDateFormatter.formatTime24String(t, use24, isAr)
                        }
                        listOf(row.fajr, row.sunrise, row.dhuhr, row.asr, row.maghrib, row.isha).forEach { t ->
                            Text(
                                text = fmt(t),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = if (use24) 11.sp else 8.5.sp,
                                lineHeight = if (use24) 13.sp else 10.sp,
                                fontWeight = if (row.isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (row.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                maxLines = if (use24) 1 else 2
                            )
                        }
                    }
                }
            }
        }
    }
}
