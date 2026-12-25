package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HadramawtRegionsDatabase
import com.example.data.LocalUse24Hour
import com.example.data.TimeDateFormatter
import com.example.model.WeatherAlertSeverity
import com.example.model.WeatherAlertType
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.appStrings
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminWeatherManagerSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val use24Hour = LocalUse24Hour.current

    val appConfigUi by viewModel.appConfigState.collectAsStateWithLifecycle()
    val appConfig = (appConfigUi as? UiState.Success)?.data
    val secretMeta by viewModel.weather.adminWeatherSecretMeta.collectAsStateWithLifecycle()
    val connStatus by viewModel.weather.connectionStatus.collectAsStateWithLifecycle()
    val testProbe by viewModel.weather.testProbeResult.collectAsStateWithLifecycle()
    val isTesting by viewModel.weather.isTestingConnection.collectAsStateWithLifecycle()
    val adminAlerts by viewModel.weather.adminWeatherAlerts.collectAsStateWithLifecycle()
    val cloudErrors by viewModel.weather.cloudWeatherErrorLogs.collectAsStateWithLifecycle()
    val localErrors by viewModel.weather.localErrorLogs.collectAsStateWithLifecycle()
    val activeWeatherCity by viewModel.weather.effectiveWeatherCity.collectAsStateWithLifecycle()

    var weatherEnabled by remember { mutableStateOf(true) }
    var provider by remember { mutableStateOf("open_meteo") }
    var refreshMinutes by remember { mutableIntStateOf(60) }
    var proxyUrl by remember { mutableStateOf("") }
    var serverKeyConfigured by remember { mutableStateOf(false) }
    var keyHintLabel by remember { mutableStateOf("") }
    var hydratedConfig by remember { mutableStateOf(false) }

    LaunchedEffect(appConfig, secretMeta) {
        if (!hydratedConfig && appConfig != null) {
            weatherEnabled = appConfig.weatherEnabled
            provider = appConfig.weatherProvider.ifBlank { "open_meteo" }
            refreshMinutes = appConfig.weatherRefreshMinutes.toInt().coerceIn(15, 360)
            proxyUrl = appConfig.weatherProxyUrl
            serverKeyConfigured = appConfig.weatherServerKeyConfigured || (secretMeta?.keyConfiguredOnServer == true)
            hydratedConfig = true
        }
        if (secretMeta != null && keyHintLabel.isBlank()) {
            keyHintLabel = secretMeta?.keyHintLabel.orEmpty()
        }
    }

    // Advisory creation state
    var alertTitleAr by remember { mutableStateOf("") }
    var alertTitleEn by remember { mutableStateOf("") }
    var alertMsgAr by remember { mutableStateOf("") }
    var alertMsgEn by remember { mutableStateOf("") }
    var alertType by remember { mutableStateOf(WeatherAlertType.ADMIN_ADVISORY) }
    var alertSeverity by remember { mutableStateOf(WeatherAlertSeverity.MODERATE) }
    var alertRegionId by remember { mutableStateOf("hadramawt") }
    var alertDurationHours by remember { mutableIntStateOf(24) }

    // Quick city creation state
    var cityNameAr by remember { mutableStateOf("") }
    var cityNameEn by remember { mutableStateOf("") }
    var cityZoneAr by remember { mutableStateOf(HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR) }
    var cityDistrictAr by remember { mutableStateOf("") }
    var cityLatText by remember { mutableStateOf("15.9400") }
    var cityLngText by remember { mutableStateOf("48.7900") }
    var cityElevText by remember { mutableStateOf("650") }
    var isSavingCity by remember { mutableStateOf(false) }
    var pendingDeleteWeatherAlert by remember { mutableStateOf<com.example.model.WeatherAlertDoc?>(null) }
    var pendingDeleteWeatherErrorId by remember { mutableStateOf<String?>(null) }

    val tz = remember { TimeZone.getDefault() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Weather Provider & Global Configuration
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isAr) "إعدادات مزود الطقس والمزامنة" else "Weather Provider & Sync Settings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) "تفعيل قسم الطقس في التطبيق" else "Enable Weather System",
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isAr) "عند الإيقاف تختفي بطاقة الطقس من الرئيسية والقوائم فوراً"
                                else "When off, Home weather card and Weather entry hide cleanly",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = weatherEnabled,
                            onCheckedChange = { weatherEnabled = it },
                            modifier = Modifier.testTag("admin_weather_enabled_switch")
                        )
                    }

                    Text(
                        text = if (isAr) "مزود بيانات الطقس:" else "Weather Data Provider:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = provider == "open_meteo",
                            onClick = { provider = "open_meteo" },
                            label = { Text(if (isAr) "Open-Meteo WMO (مباشر)" else "Open-Meteo WMO (Direct)") },
                            modifier = Modifier.testTag("admin_provider_open_meteo")
                        )
                        FilterChip(
                            selected = provider == "server_proxy",
                            onClick = { provider = "server_proxy" },
                            label = { Text(if (isAr) "وسيط خادمي آمن (Proxy)" else "Secure Server Proxy") },
                            modifier = Modifier.testTag("admin_provider_proxy")
                        )
                    }

                    Text(
                        text = if (isAr) "فترة التحديث التلقائي:" else "Cache & Refresh Interval:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(15, 30, 60, 120, 180, 360).forEach { mins ->
                            FilterChip(
                                selected = refreshMinutes == mins,
                                onClick = { refreshMinutes = mins },
                                label = { Text(if (isAr) "$mins د" else "${mins}m") }
                            )
                        }
                    }

                    if (provider == "server_proxy") {
                        OutlinedTextField(
                            value = proxyUrl,
                            onValueChange = { proxyUrl = it },
                            label = { Text(if (isAr) "رابط الوسيط الخادمي HTTPS Proxy URL" else "HTTPS Server Proxy URL") },
                            placeholder = { Text("https://weather-proxy.example.com/v1/forecast") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = keyHintLabel,
                            onValueChange = { keyHintLabel = it },
                            label = { Text(if (isAr) "تلميح المفتاح الخادمي (غير سري)" else "Server Key Label (Non-Secret)") },
                            placeholder = { Text("OPENWEATHER_KEY_PROD_V1") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isAr) "المفتاح السري مهيأ على الخادم" else "Secret Key Configured on Server",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Switch(
                                checked = serverKeyConfigured,
                                onCheckedChange = { serverKeyConfigured = it }
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isAr) {
                                    "أمان المفاتيح: لا يتم تخزين أي مفتاح API سري داخل التطبيق أو المستندات العامة، ويُحفظ سجل التعريف الإداري في مجموعة محمية للمدراء فقط."
                                } else {
                                    "Key Security: Raw API keys are never embedded in the APK or public Firestore docs; secret metadata resides strictly in admin-only collection."
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.weather.saveWeatherAdminSettings(
                                enabled = weatherEnabled,
                                provider = provider,
                                refreshMinutes = refreshMinutes,
                                proxyUrl = proxyUrl,
                                serverKeyConfigured = serverKeyConfigured,
                                keyHintLabel = keyHintLabel,
                                auditSuite = viewModel.adminSuiteRepo()
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_weather_save_settings_btn")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "حفظ ومزامنة إعدادات الطقس" else "Save & Sync Weather Settings")
                    }
                }
            }
        }

        // 2. Live API Connection Diagnostics & Error Logs
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.NetworkCheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isAr) "تشخيص اتصال الطقس وسجل الأخطاء" else "Weather Connection Diagnostics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = if (isAr) {
                            "الحالة: ${if (connStatus.isConnected) "متصل" else "غير متصل"} • المزود: ${connStatus.activeProvider} • آخر نجاح: ${TimeDateFormatter.formatEpochDateTime(connStatus.lastSuccessAtMs, tz, use24Hour, isAr)}"
                        } else {
                            "Status: ${if (connStatus.isConnected) "Connected" else "Offline"} • Provider: ${connStatus.activeProvider} • Last OK: ${TimeDateFormatter.formatEpochDateTime(connStatus.lastSuccessAtMs, tz, use24Hour, isAr)}"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (connStatus.lastErrorSummary.isNotBlank()) {
                        Text(
                            text = connStatus.lastErrorSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.weather.testConnectionAdmin() },
                        enabled = !isTesting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_weather_test_conn_btn")
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (isAr) "اختبار الاتصال الحي الآن" else "Test Live API Connection")
                    }

                    testProbe?.let { probe ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (probe.success) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (probe.success) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "${probe.provider} • HTTP ${probe.httpCode} • ${probe.latencyMs}ms",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(probe.message, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    if (cloudErrors.isNotEmpty() || localErrors.isNotEmpty()) {
                        HorizontalDivider()
                        Text(
                            text = if (isAr) "أحدث أخطاء الاتصال المرصودة:" else "Recent Weather Error Logs:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        cloudErrors.take(5).forEach { err ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${err.provider} • ${err.cityId} (HTTP ${err.httpCode})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = err.errorMessage,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDeleteWeatherErrorId = err.id },
                                    modifier = Modifier.testTag("admin_delete_weather_err_${err.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = if (isAr) "حذف السجل" else "Delete log"
                                    )
                                }
                            }
                        }
                        if (cloudErrors.isEmpty()) {
                            localErrors.take(4).forEach { err ->
                                Text(
                                    text = "${err.provider} (${err.cityId}) • HTTP ${err.httpCode}: ${err.errorMessage}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Publish Admin Weather Advisory (Non-Official)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text(
                            text = if (isAr) "إصدار تنبيه طقس إداري للمناطق" else "Publish Admin Weather Advisory",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = if (isAr) {
                                "ملاحظة: أي تنبيه إداري يُنشر بشارة واضحة «تنبيه من إدارة التطبيق — وليس تحذيراً رسمياً» ولا ينتحل صفة أرصاد رسمية."
                            } else {
                                "Note: Admin advisories always carry the clear badge «App Admin Advisory — Not an official meteorological warning»."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    val targetPresets = remember(activeWeatherCity) {
                        listOf(
                            Triple("all", "كل المناطق", "All Regions"),
                            Triple("hadramawt", "عموم حضرموت", "All Hadramawt"),
                            Triple("mukalla", "المكلا", "Al Mukalla"),
                            Triple("ye_hadramawt_seiyun", "سيئون", "Seiyun"),
                            Triple("ye_hadramawt_tarim", "تريم", "Tarim"),
                            Triple("ye_hadramawt_nahulah", "نحولة", "Nahulah"),
                            Triple(activeWeatherCity.id, activeWeatherCity.nameAr, activeWeatherCity.nameEn)
                        ).distinctBy { it.first }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        targetPresets.forEach { (id, nameAr, nameEn) ->
                            FilterChip(
                                selected = alertRegionId == id,
                                onClick = { alertRegionId = id },
                                label = { Text(if (isAr) nameAr else nameEn) }
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        WeatherAlertSeverity.entries.forEach { sev ->
                            FilterChip(
                                selected = alertSeverity == sev,
                                onClick = { alertSeverity = sev },
                                label = { Text(if (isAr) sev.labelAr else sev.labelEn) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            WeatherAlertType.ADMIN_ADVISORY,
                            WeatherAlertType.HEAVY_RAIN,
                            WeatherAlertType.THUNDERSTORM,
                            WeatherAlertType.STRONG_WIND,
                            WeatherAlertType.HEATWAVE,
                            WeatherAlertType.DUST_FOG
                        ).forEach { type ->
                            FilterChip(
                                selected = alertType == type,
                                onClick = { alertType = type },
                                label = { Text(if (isAr) type.labelAr else type.labelEn) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(6, 12, 24, 48, 72).forEach { hrs ->
                            FilterChip(
                                selected = alertDurationHours == hrs,
                                onClick = { alertDurationHours = hrs },
                                label = { Text(if (isAr) "مدة $hrs س" else "${hrs}h") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = alertTitleAr,
                        onValueChange = { alertTitleAr = it },
                        label = { Text(if (isAr) "عنوان التنبيه (عربي)" else "Alert Title (Arabic)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_weather_alert_title_ar")
                    )
                    OutlinedTextField(
                        value = alertTitleEn,
                        onValueChange = { alertTitleEn = it },
                        label = { Text(if (isAr) "عنوان التنبيه (إنجليزي - اختياري)" else "Alert Title (English)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = alertMsgAr,
                        onValueChange = { alertMsgAr = it },
                        label = { Text(if (isAr) "نص التنبيه والإرشاد (عربي)" else "Advisory Message (Arabic)") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_weather_alert_msg_ar")
                    )
                    OutlinedTextField(
                        value = alertMsgEn,
                        onValueChange = { alertMsgEn = it },
                        label = { Text(if (isAr) "نص التنبيه (إنجليزي - اختياري)" else "Advisory Message (English)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val selectedTarget = targetPresets.firstOrNull { it.first == alertRegionId }
                    Button(
                        onClick = {
                            if (alertTitleAr.isNotBlank() && alertMsgAr.isNotBlank()) {
                                viewModel.weather.saveWeatherAlertAdmin(
                                    alertId = null,
                                    titleAr = alertTitleAr.trim(),
                                    titleEn = alertTitleEn.trim(),
                                    messageAr = alertMsgAr.trim(),
                                    messageEn = alertMsgEn.trim(),
                                    alertType = alertType,
                                    severity = alertSeverity,
                                    regionCityId = alertRegionId,
                                    regionNameAr = selectedTarget?.second ?: "حضرموت واليمن",
                                    regionNameEn = selectedTarget?.third ?: "Hadramawt & Yemen",
                                    durationHours = alertDurationHours,
                                    active = true
                                )
                                alertTitleAr = ""
                                alertTitleEn = ""
                                alertMsgAr = ""
                                alertMsgEn = ""
                            } else {
                                viewModel.showToast(
                                    if (isAr) "أدخل عنوان ونص التنبيه بالعربية" else "Enter Arabic title and message"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_weather_publish_alert_btn")
                    ) {
                        Text(if (isAr) "نشر تنبيه الطقس الإداري" else "Publish Advisory")
                    }
                }
            }
        }

        // Published Admin Weather Alerts list
        if (adminAlerts.isNotEmpty()) {
            item {
                Text(
                    text = if (isAr) "التنبيهات الإدارية المنشورة (${adminAlerts.size})" else "Published Admin Advisories (${adminAlerts.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(adminAlerts, key = { it.id }) { doc ->
                val item = doc.toWeatherAlertItem()
                val activeNow = doc.active && item.isActiveAt()
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = if (isAr) doc.titleAr else doc.titleEn.ifBlank { doc.titleAr },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${if (isAr) doc.regionNameAr else doc.regionNameEn} • ${if (activeNow) (if (isAr) "نشط" else "Active") else (if (isAr) "منتهي/موقوف" else "Expired/Off")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isAr) doc.messageAr else doc.messageEn.ifBlank { doc.messageAr },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(
                            onClick = { pendingDeleteWeatherAlert = doc },
                            modifier = Modifier.testTag("admin_delete_weather_alert_${doc.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = if (isAr) "حذف التنبيه" else "Delete alert"
                            )
                        }
                    }
                }
            }
        }

        // 4. Quick Add Custom Weather/Prayer Locality (Hadramawt & Yemen)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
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
                        Icon(Icons.Filled.AddLocationAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isAr) "إضافة مدينة أو منطقة (حضرموت واليمن)" else "Add City / Locality (Hadramawt & Yemen)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = cityZoneAr == HadramawtRegionsDatabase.ZONE_COAST_AR,
                            onClick = { cityZoneAr = HadramawtRegionsDatabase.ZONE_COAST_AR },
                            label = { Text(if (isAr) "ساحل حضرموت" else "Coast") }
                        )
                        FilterChip(
                            selected = cityZoneAr == HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR,
                            onClick = { cityZoneAr = HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_AR },
                            label = { Text(if (isAr) "وادي وصحراء حضرموت" else "Valley & Desert") }
                        )
                    }
                    OutlinedTextField(
                        value = cityNameAr,
                        onValueChange = { cityNameAr = it },
                        label = { Text(if (isAr) "اسم المنطقة بالعربية" else "Locality Name (Arabic)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cityNameEn,
                        onValueChange = { cityNameEn = it },
                        label = { Text(if (isAr) "الاسم بالإنجليزية" else "Locality Name (English)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cityDistrictAr,
                        onValueChange = { cityDistrictAr = it },
                        label = { Text(if (isAr) "المديرية (مثلاً: تريم، القطن، دوعن)" else "District") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cityLatText,
                            onValueChange = { cityLatText = it },
                            label = { Text("Lat") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = cityLngText,
                            onValueChange = { cityLngText = it },
                            label = { Text("Lng") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = cityElevText,
                            onValueChange = { cityElevText = it },
                            label = { Text(if (isAr) "الارتفاع م" else "Elev m") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val lat = cityLatText.toDoubleOrNull()
                            val lng = cityLngText.toDoubleOrNull()
                            val elev = cityElevText.toDoubleOrNull() ?: 0.0
                            if (cityNameAr.isNotBlank() && cityNameEn.isNotBlank() && lat != null && lng != null) {
                                val zoneEn = if (cityZoneAr == HadramawtRegionsDatabase.ZONE_COAST_AR) {
                                    HadramawtRegionsDatabase.ZONE_COAST_EN
                                } else {
                                    HadramawtRegionsDatabase.ZONE_VALLEY_DESERT_EN
                                }
                                if (isSavingCity) return@OutlinedButton
                                isSavingCity = true
                                viewModel.saveCityAdmin(
                                    cityId = null,
                                    nameAr = cityNameAr.trim(),
                                    nameEn = cityNameEn.trim(),
                                    countryAr = "اليمن",
                                    countryEn = "Yemen",
                                    countryCode = "YE",
                                    regionAr = "حضرموت",
                                    regionEn = "Hadramawt",
                                    latitude = lat,
                                    longitude = lng,
                                    timeZoneId = "Asia/Aden",
                                    defaultMethodId = "makkah",
                                    elevationMeters = elev,
                                    zoneAr = cityZoneAr,
                                    zoneEn = zoneEn,
                                    districtAr = cityDistrictAr.trim().ifBlank { cityNameAr.trim() },
                                    districtEn = cityNameEn.trim()
                                ) { ok ->
                                    isSavingCity = false
                                    if (ok) {
                                        cityNameAr = ""
                                        cityNameEn = ""
                                        cityDistrictAr = ""
                                    }
                                }
                            } else {
                                viewModel.showToast(
                                    if (isAr) "أدخل الاسم العربي والإنجليزي وإحداثيات صحيحة"
                                    else "Enter valid Arabic/English name and coordinates"
                                )
                            }
                        },
                        enabled = !isSavingCity,
                        modifier = Modifier.fillMaxWidth().testTag("admin_weather_save_city_btn")
                    ) {
                        if (isSavingCity) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (isAr) "حفظ المدينة وإتاحتها للطقس والمواقيت" else "Save City for Weather & Prayer")
                    }
                }
            }
        }
    }

    pendingDeleteWeatherAlert?.let { doc ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) doc.titleAr else doc.titleEn.ifBlank { doc.titleAr },
            onConfirm = {
                viewModel.weather.deleteWeatherAlertAdmin(doc.id)
                pendingDeleteWeatherAlert = null
            },
            onDismiss = { pendingDeleteWeatherAlert = null }
        )
    }

    pendingDeleteWeatherErrorId?.let { errId ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = if (isAr) "سجل خطأ الطقس" else "Weather Error Log",
            onConfirm = {
                viewModel.weather.deleteWeatherErrorLogAdmin(errId)
                pendingDeleteWeatherErrorId = null
            },
            onDismiss = { pendingDeleteWeatherErrorId = null }
        )
    }
}
