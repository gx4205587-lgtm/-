package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TimeDateFormatter
import com.example.model.WeatherAlertItem
import com.example.model.WeatherCodeInterpreter
import com.example.model.WeatherConditionKind
import com.example.model.WeatherForecastBundle
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Emerald950
import com.example.ui.theme.LocalActiveSeason
import com.example.ui.theme.parseSeasonColor
import java.util.TimeZone
import kotlin.math.roundToInt

fun weatherConditionIcon(kind: WeatherConditionKind, isDay: Boolean = true): ImageVector = when (kind) {
    WeatherConditionKind.CLEAR -> if (isDay) Icons.Filled.WbSunny else Icons.Filled.NightsStay
    WeatherConditionKind.PARTLY_CLOUDY -> Icons.Filled.WbTwilight
    WeatherConditionKind.CLOUDY -> Icons.Filled.Cloud
    WeatherConditionKind.FOG -> Icons.Filled.Cloud
    WeatherConditionKind.DRIZZLE -> Icons.Filled.Grain
    WeatherConditionKind.RAIN -> Icons.Filled.Umbrella
    WeatherConditionKind.HEAVY_RAIN -> Icons.Filled.Thunderstorm
    WeatherConditionKind.THUNDERSTORM -> Icons.Filled.Thunderstorm
    WeatherConditionKind.SNOW -> Icons.Filled.AcUnit
    WeatherConditionKind.WINDY -> Icons.Filled.Air
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeatherHomeCard(
    weatherUiState: UiState<WeatherForecastBundle>,
    activeAlerts: List<WeatherAlertItem>,
    weatherEnabled: Boolean,
    isArabic: Boolean,
    use24Hour: Boolean,
    onOpenWeather: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!weatherEnabled) return

    val activeSeason = LocalActiveSeason.current
    val seasonSpec = com.example.ui.theme.LocalSeasonalThemeSpec.current
    val heroStart = seasonSpec.heroStartColor
    val heroEnd = seasonSpec.heroEndColor
    val goldAccent = seasonSpec.accentColor

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.3.dp, goldAccent.copy(alpha = 0.56f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenWeather)
            .testTag("home_weather_card")
    ) {
        when (weatherUiState) {
            is UiState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.4.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "جاري جلب بيانات الطقس..." else "Fetching live weather...",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) "يتم التحقق من الرصد الجوي أو البيانات المحفوظة" else "Checking live forecast or saved cache",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CloudOff,
                                    contentDescription = if (isArabic) "تعذر الاتصال بالطقس" else "Weather unavailable",
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "تعذر تحميل بيانات الطقس" else "Weather Data Unavailable",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = weatherUiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("home_weather_retry_btn")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isArabic) "إعادة المحاولة" else "Retry")
                        }
                        OutlinedButton(
                            onClick = onOpenWeather,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(if (isArabic) "فتح صفحة الطقس" else "Open Weather")
                        }
                    }
                }
            }

            is UiState.Success -> {
                val bundle = weatherUiState.data
                val cityTitle = if (isArabic) bundle.cityNameAr else bundle.cityNameEn
                val regionTitle = if (isArabic) bundle.regionAr else bundle.regionEn
                val unitDeg = if (isArabic) "°م" else "°C"
                val tz = remember(bundle.timeZoneId) {
                    runCatching { TimeZone.getTimeZone(bundle.timeZoneId) }.getOrElse { TimeZone.getDefault() }
                }
                val sunriseStr = remember(bundle.sunriseIso, use24Hour, isArabic) {
                    val hhmm = WeatherCodeInterpreter.extractHHmm(bundle.sunriseIso)
                    if (hhmm.isBlank()) "--:--" else TimeDateFormatter.formatTime24String(hhmm, use24Hour, isArabic)
                }
                val sunsetStr = remember(bundle.sunsetIso, use24Hour, isArabic) {
                    val hhmm = WeatherCodeInterpreter.extractHHmm(bundle.sunsetIso)
                    if (hhmm.isBlank()) "--:--" else TimeDateFormatter.formatTime24String(hhmm, use24Hour, isArabic)
                }
                val updatedStr = remember(bundle.updatedAtMs, bundle.timeZoneId, use24Hour, isArabic) {
                    TimeDateFormatter.formatEpochTime(bundle.updatedAtMs, tz, use24Hour, isArabic)
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    // Spacious Luxury Emerald & Gold Weather Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(heroStart, heroEnd)))
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = goldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (regionTitle.isNotBlank()) "$cityTitle • $regionTitle" else cityTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = goldAccent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = bundle.conditionDescription(isArabic),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isArabic) {
                                        "العظمى ${bundle.tempMaxC.roundToInt()}$unitDeg • الصغرى ${bundle.tempMinC.roundToInt()}$unitDeg"
                                    } else {
                                        "H: ${bundle.tempMaxC.roundToInt()}$unitDeg • L: ${bundle.tempMinC.roundToInt()}$unitDeg"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = weatherConditionIcon(bundle.conditionKind(), bundle.isDay),
                                    contentDescription = bundle.conditionDescription(isArabic),
                                    tint = goldAccent,
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    text = "${bundle.tempC.roundToInt()}°",
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                IconButton(
                                    onClick = onRefresh,
                                    modifier = Modifier.testTag("home_weather_refresh_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = if (isArabic) "تحديث الطقس" else "Refresh weather",
                                        tint = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (bundle.isFromCache) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_weather_cache_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isArabic) "بيانات محفوظة — قد لا تكون محدثة" else "Cached data — may not be up to date",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (activeAlerts.isNotEmpty()) {
                            val topAlert = activeAlerts.first()
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_weather_alert_strip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isArabic) topAlert.titleAr else topAlert.titleEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            WeatherMiniStat(
                                icon = Icons.Filled.WaterDrop,
                                label = if (isArabic) "الرطوبة" else "Humidity",
                                value = "${bundle.humidityPct}%",
                                modifier = Modifier.weight(1f)
                            )
                            WeatherMiniStat(
                                icon = Icons.Filled.Air,
                                label = if (isArabic) "الرياح" else "Wind",
                                value = if (isArabic) "${bundle.windSpeedKmh.roundToInt()} كم/س" else "${bundle.windSpeedKmh.roundToInt()} km/h",
                                modifier = Modifier.weight(1f)
                            )
                            WeatherMiniStat(
                                icon = Icons.Filled.Umbrella,
                                label = if (isArabic) "احتمال المطر" else "Rain",
                                value = "${bundle.precipProbPct}%",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "آخر تحديث: $updatedStr" else "Updated: $updatedStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.testTag("home_weather_details_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "التوقعات التفصيلية" else "Detailed Forecast",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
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
private fun WeatherMiniStat(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
