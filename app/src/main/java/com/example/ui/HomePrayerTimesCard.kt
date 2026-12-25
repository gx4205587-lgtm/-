package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Brightness5
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.TimeDateFormatter
import com.example.model.PrayerTimesData
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Emerald950
import com.example.ui.theme.LocalActiveSeason
import com.example.ui.theme.parseSeasonColor

private data class HomePrayerSlot(
    val key: String,
    val label: String,
    val timeFormatted: String,
    val icon: ImageVector
)

/**
 * Prominent luxury Emerald & Gold Prayer Times hero card placed first on Home.
 * Displays active city, current local time indicator, next prayer + live countdown,
 * all 5 obligatory prayers (next highlighted in gold), sunrise separately,
 * "View All Prayers" button, and real "Refresh Location" action.
 */
@Composable
fun HomePrayerTimesCard(
    cityLabel: String,
    prayerData: PrayerTimesData?,
    nextPrayerKey: String?,
    nextPrayerTimeFormatted: String?,
    remainingCountdown: String?,
    currentTimeFormatted: String,
    hijriDateLabel: String,
    isRefreshingLocation: Boolean,
    isArabic: Boolean,
    use24Hour: Boolean,
    onViewAllPrayers: () -> Unit,
    onRefreshLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = appStrings()
    val activeSeason = LocalActiveSeason.current
    val seasonSpec = com.example.ui.theme.LocalSeasonalThemeSpec.current
    val heroStart = seasonSpec.heroStartColor
    val heroEnd = seasonSpec.heroEndColor
    val goldAccent = seasonSpec.accentColor

    val nextPrayerName = when (nextPrayerKey) {
        "fajr" -> strings.fajr
        "dhuhr" -> strings.dhuhr
        "asr" -> strings.asr
        "maghrib" -> strings.maghrib
        "isha" -> strings.isha
        else -> strings.loading
    }

    val slots = remember(prayerData, use24Hour, isArabic, strings) {
        if (prayerData == null) emptyList()
        else listOf(
            HomePrayerSlot(
                "fajr",
                strings.fajr,
                TimeDateFormatter.formatTime24String(prayerData.fajr, use24Hour, isArabic),
                Icons.Filled.NightsStay
            ),
            HomePrayerSlot(
                "dhuhr",
                strings.dhuhr,
                TimeDateFormatter.formatTime24String(prayerData.dhuhr, use24Hour, isArabic),
                Icons.Filled.WbSunny
            ),
            HomePrayerSlot(
                "asr",
                strings.asr,
                TimeDateFormatter.formatTime24String(prayerData.asr, use24Hour, isArabic),
                Icons.Filled.Brightness5
            ),
            HomePrayerSlot(
                "maghrib",
                strings.maghrib,
                TimeDateFormatter.formatTime24String(prayerData.maghrib, use24Hour, isArabic),
                Icons.Filled.WbTwilight
            ),
            HomePrayerSlot(
                "isha",
                strings.isha,
                TimeDateFormatter.formatTime24String(prayerData.isha, use24Hour, isArabic),
                Icons.Filled.DarkMode
            )
        )
    }

    val sunriseFormatted = remember(prayerData?.sunrise, use24Hour, isArabic) {
        val raw = prayerData?.sunrise.orEmpty()
        if (raw.isBlank()) "--:--" else TimeDateFormatter.formatTime24String(raw, use24Hour, isArabic)
    }

    val shape = RoundedCornerShape(28.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = heroStart),
        border = BorderStroke(1.5.dp, goldAccent.copy(alpha = 0.72f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(role = Role.Button, onClick = onViewAllPrayers)
            .testTag("home_next_prayer_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_emerald),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.30f,
                modifier = Modifier.matchParentSize()
            )
            if (activeSeason.bannerImageUrl.startsWith("https://", ignoreCase = true)) {
                AsyncImage(
                    model = activeSeason.bannerImageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.25f,
                    modifier = Modifier.matchParentSize()
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                heroStart.copy(alpha = 0.80f),
                                heroEnd.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            SeasonMotifOverlay(
                motifStyle = activeSeason.motifStyle,
                accentColor = goldAccent,
                animationStyle = activeSeason.animationStyle,
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Row 1: Current City + Current Time Indicator + Refresh Location Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = goldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = cityLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false).testTag("home_prayer_city_text")
                            )
                            if (prayerData?.usesFallbackLocation == true) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = goldAccent.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = if (isArabic) "افتراضي" else "Default",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = goldAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccessTime,
                                contentDescription = null,
                                tint = goldAccent.copy(alpha = 0.92f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isArabic) "الوقت الحالي: $currentTimeFormatted" else "Now: $currentTimeFormatted",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.90f),
                                maxLines = 1,
                                modifier = Modifier.testTag("home_prayer_current_time")
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, goldAccent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !isRefreshingLocation, role = Role.Button, onClick = onRefreshLocation)
                            .testTag("home_refresh_location_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isRefreshingLocation) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.2.dp,
                                    color = goldAccent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = if (isArabic) "تحديث الموقع" else "Refresh location",
                                    tint = goldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = if (isArabic) "تحديث الموقع" else "Location",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Row 2: Next Prayer Spotlight + Live Countdown
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.2.dp, goldAccent.copy(alpha = 0.62f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = goldAccent.copy(alpha = 0.24f),
                                border = BorderStroke(1.4.dp, goldAccent.copy(alpha = 0.78f)),
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Mosque,
                                        contentDescription = null,
                                        tint = goldAccent,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = strings.nextPrayer,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = goldAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (nextPrayerTimeFormatted != null) {
                                        "$nextPrayerName • $nextPrayerTimeFormatted"
                                    } else {
                                        strings.loading
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = strings.remainingTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = remainingCountdown ?: "--:--:--",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = goldAccent,
                                maxLines = 1,
                                modifier = Modifier.testTag("home_prayer_countdown")
                            )
                        }
                    }
                }

                // Row 3: All 5 Daily Prayers (Next highlighted in radiant Gold)
                if (slots.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_five_prayers_row"),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        slots.forEach { slot ->
                            val isNext = slot.key == nextPrayerKey
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isNext) goldAccent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.09f),
                                border = BorderStroke(
                                    width = if (isNext) 1.8.dp else 1.dp,
                                    color = if (isNext) goldAccent else Color.White.copy(alpha = 0.20f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_prayer_slot_${slot.key}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 13.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = slot.icon,
                                        contentDescription = slot.label,
                                        tint = if (isNext) goldAccent else Color.White.copy(alpha = 0.88f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = slot.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isNext) goldAccent else Color.White.copy(alpha = 0.94f),
                                        maxLines = 1,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = slot.timeFormatted,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isNext) Color.White else Color.White.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                // Row 4: Separate Sunrise Strip + Large View All Prayers Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.13f),
                        border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.50f)),
                        modifier = Modifier.testTag("home_sunrise_strip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WbTwilight,
                                contentDescription = null,
                                tint = goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isArabic) "الشروق: $sunriseFormatted" else "Sunrise: $sunriseFormatted",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = onViewAllPrayers,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = goldAccent,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("home_all_prayers_btn")
                    ) {
                        Text(
                            text = if (isArabic) "جميع المواقيت" else "All Times",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (hijriDateLabel.isNotBlank()) {
                    Text(
                        text = hijriDateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
