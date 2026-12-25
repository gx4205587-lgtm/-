package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.HomeTickerBundle
import com.example.model.HomeTickerConfig
import com.example.model.HomeTickerItem
import com.example.model.TickerDirection
import com.example.model.TickerDisplayMode
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Maps ticker iconKey strings to Material vector icons.
 */
fun tickerIconForKey(key: String): ImageVector = when (key.trim().lowercase(Locale.US)) {
    "menu_book" -> Icons.Filled.MenuBook
    "auto_stories" -> Icons.Filled.AutoStories
    "schedule" -> Icons.Filled.Schedule
    "volunteer_activism" -> Icons.Filled.VolunteerActivism
    "nights_stay" -> Icons.Filled.NightsStay
    "system_update" -> Icons.Filled.SystemUpdate
    "admin" -> Icons.Filled.AdminPanelSettings
    "new_releases" -> Icons.Filled.NewReleases
    "notifications" -> Icons.Filled.NotificationsActive
    else -> Icons.Filled.Campaign
}

fun parseTickerColor(hex: String, fallback: Color): Color {
    val clean = hex.trim()
    if (clean.isBlank()) return fallback
    return runCatching { Color(android.graphics.Color.parseColor(clean)) }.getOrDefault(fallback)
}

/**
 * Standalone, lifecycle-aware, RTL-friendly Smart Home Ticker component.
 *
 * - Smooth continuous horizontal scrolling (RTL or LTR) OR sequential single-message fade mode.
 * - Long-press pauses/resumes motion cleanly with a visual indicator.
 * - Automatically pauses animations when app goes to background (`ON_PAUSE` / `ON_STOP`).
 * - Supports custom background/text/icon hex colors defaulting to luxury Emerald & Gold.
 * - Displays optional last-updated timestamp badge and link indicator.
 * - Renders nothing if disabled or when [activeItems] is empty.
 */
@Composable
fun HomeTicker(
    config: HomeTickerConfig,
    activeItems: List<HomeTickerItem>,
    isArabic: Boolean,
    modifier: Modifier = Modifier,
    forceRunningForPreview: Boolean = false,
    onItemClick: (HomeTickerItem) -> Unit = {}
) {
    if (!config.enabled || activeItems.isEmpty()) return

    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppResumed by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner, forceRunningForPreview) {
        if (forceRunningForPreview) {
            isAppResumed = true
            return@DisposableEffect onDispose {}
        }
        val observer = LifecycleEventObserver { _, event ->
            isAppResumed = when (event) {
                Lifecycle.Event.ON_RESUME, Lifecycle.Event.ON_START -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> isAppResumed
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var isUserPaused by remember { mutableStateOf(false) }
    var currentIndex by remember(activeItems.size) { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, (activeItems.size - 1).coerceAtLeast(0))
    val currentItem = activeItems[safeIndex]

    val isMotionActive = isAppResumed && !isUserPaused

    // Advance sequentially between active items using each message's configured displayDurationSec
    LaunchedEffect(activeItems, safeIndex, isMotionActive, config.displayModeKey) {
        if (!isMotionActive || activeItems.size <= 1) return@LaunchedEffect
        val waitMs = (currentItem.displayDurationSec.coerceIn(4, 60) * 1000L)
        delay(waitMs)
        currentIndex = (safeIndex + 1) % activeItems.size
    }

    val themeSpec = com.example.ui.theme.LocalSeasonalThemeSpec.current
    val onHeroFallback = MaterialTheme.colorScheme.onPrimary
    val defaultBg = remember(config.defaultBackgroundHex, themeSpec.heroStartColor) {
        parseTickerColor(config.defaultBackgroundHex, themeSpec.heroStartColor)
    }
    val defaultText = remember(config.defaultTextHex, onHeroFallback) {
        parseTickerColor(config.defaultTextHex, onHeroFallback)
    }
    val defaultIcon = remember(config.defaultIconHex, themeSpec.accentColor) {
        parseTickerColor(config.defaultIconHex, themeSpec.accentColor)
    }

    val bgColor = remember(currentItem.backgroundHex, defaultBg) {
        parseTickerColor(currentItem.backgroundHex, defaultBg)
    }
    val textColor = remember(currentItem.textHex, defaultText) {
        parseTickerColor(currentItem.textHex, defaultText)
    }
    val iconColor = remember(currentItem.iconHex, defaultIcon) {
        parseTickerColor(currentItem.iconHex, defaultIcon)
    }

    val displayMessage = currentItem.displayText(isArabic)
    val hasLink = currentItem.linkTarget != com.example.model.TickerLinkTarget.NONE
    val lastUpdatedLabel = remember(config.lastUpdatedAtMs, isArabic) {
        if (config.lastUpdatedAtMs <= 0L) ""
        else {
            val fmt = SimpleDateFormat("HH:mm", Locale.US)
            val t = fmt.format(Date(config.lastUpdatedAtMs))
            if (isArabic) "آخر تحديث $t" else "Updated $t"
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 3.dp,
        border = BorderStroke(1.2.dp, iconColor.copy(alpha = 0.55f)),
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        bgColor,
                        bgColor.copy(alpha = 0.92f),
                        bgColor
                    )
                )
            )
            .pointerInput(currentItem, hasLink) {
                detectTapGestures(
                    onTap = {
                        if (isUserPaused) isUserPaused = false
                        else if (hasLink) onItemClick(currentItem)
                    },
                    onLongPress = {
                        isUserPaused = !isUserPaused
                    }
                )
            }
            .semantics {
                contentDescription = buildString {
                    append(if (isArabic) "شريط إعلانات نور الهجرين: " else "Announcement ticker: ")
                    append(displayMessage)
                    if (isUserPaused) append(if (isArabic) " (متوقف مؤقتاً)" else " (paused)")
                }
                liveRegion = LiveRegionMode.Polite
            }
            .testTag("home_ticker_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Gold circular icon badge
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(iconColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isUserPaused) Icons.Filled.Pause else tickerIconForKey(currentItem.resolvedIconKey()),
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Scrolling marquee or gentle single-message fade
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clipToBounds(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    when (config.displayMode) {
                        TickerDisplayMode.SINGLE_FADE -> {
                            AnimatedContent(
                                targetState = currentItem,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "ticker_single_fade"
                            ) { item ->
                                Text(
                                    text = item.displayText(isArabic),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TickerDisplayMode.MARQUEE_SEQUENCE -> {
                            SmoothTickerMarquee(
                                text = displayMessage,
                                color = textColor,
                                speedDpPerSec = config.speed.dpPerSecond,
                                direction = config.direction,
                                isRunning = isMotionActive
                            )
                        }
                    }
                }

                if (hasLink) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = if (isArabic) "فتح الرابط" else "Open link",
                        tint = iconColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Subtle meta footer: multi-item dots + pause hint + last updated timestamp
            val showFooter = activeItems.size > 1 || isUserPaused || (config.showLastUpdated && lastUpdatedLabel.isNotBlank())
            if (showFooter) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (activeItems.size > 1) {
                            repeat(activeItems.size.coerceAtMost(7)) { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(width = if (idx == safeIndex) 12.dp else 5.dp, height = 4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (idx == safeIndex) iconColor else textColor.copy(alpha = 0.28f))
                                )
                            }
                        }
                        if (isUserPaused) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isArabic) "متوقف مؤقتاً — اضغط للاستمرار" else "Paused — tap to resume",
                                style = MaterialTheme.typography.labelSmall,
                                color = iconColor,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.testTag("home_ticker_paused_badge")
                            )
                        }
                    }

                    if (config.showLastUpdated && lastUpdatedLabel.isNotBlank()) {
                        Text(
                            text = lastUpdatedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.68f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmoothTickerMarquee(
    text: String,
    color: Color,
    speedDpPerSec: Float,
    direction: TickerDirection,
    isRunning: Boolean
) {
    val density = LocalDensity.current
    var containerWidthPx by remember { mutableFloatStateOf(0f) }
    var textWidthPx by remember { mutableFloatStateOf(0f) }
    var offsetPx by remember(text, direction) { mutableFloatStateOf(0f) }
    val speedPxPerSec = remember(speedDpPerSec, density) { with(density) { speedDpPerSec.dp.toPx() } }

    LaunchedEffect(text, direction, isRunning, containerWidthPx, textWidthPx, speedPxPerSec) {
        if (!isRunning || containerWidthPx <= 0f || textWidthPx <= 0f) return@LaunchedEffect
        val isRtl = direction == TickerDirection.RTL
        val startX = if (isRtl) containerWidthPx else -textWidthPx
        val endX = if (isRtl) -textWidthPx else containerWidthPx
        // Start from the entering edge when freshly mounted
        if (offsetPx == 0f || (isRtl && offsetPx < endX) || (!isRtl && offsetPx > endX)) {
            offsetPx = startX
        }
        var lastFrameNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (lastFrameNs != 0L) {
                    val dtSec = ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    offsetPx += if (isRtl) -speedPxPerSec * dtSec else speedPxPerSec * dtSec
                    if (isRtl && offsetPx <= endX) offsetPx = startX
                    if (!isRtl && offsetPx >= endX) offsetPx = startX
                }
                lastFrameNs = frameNs
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { containerWidthPx = it.width.toFloat() }
            .clipToBounds()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .wrapContentWidth(unbounded = true, align = Alignment.Start)
                .onSizeChanged { textWidthPx = it.width.toFloat() }
                .graphicsLayer {
                    translationX = if (containerWidthPx > 0f && textWidthPx > 0f) offsetPx else 0f
                }
                .testTag("home_ticker_marquee_text")
        )
    }
}

/** Convenience overload that reads from [HomeTickerBundle] and resolves active items cleanly. */
@Composable
fun HomeTickerFromBundle(
    bundle: HomeTickerBundle,
    isGuest: Boolean,
    activeCityNameAr: String,
    activeCityNameEn: String,
    activeSeasonKey: String,
    timeZoneId: String?,
    isArabic: Boolean,
    nowMillis: Long = System.currentTimeMillis(),
    modifier: Modifier = Modifier,
    onItemClick: (HomeTickerItem) -> Unit = {}
) {
    val activeItems = remember(bundle, isGuest, activeCityNameAr, activeCityNameEn, activeSeasonKey, nowMillis / 60_000L, timeZoneId) {
        com.example.model.HomeTickerFilter.resolveVisibleItems(
            bundle = bundle,
            isGuest = isGuest,
            activeCityNameAr = activeCityNameAr,
            activeCityNameEn = activeCityNameEn,
            activeSeasonKey = activeSeasonKey,
            nowMillis = nowMillis,
            timeZoneId = timeZoneId
        )
    }
    HomeTicker(
        config = bundle.config,
        activeItems = activeItems,
        isArabic = isArabic,
        modifier = modifier,
        onItemClick = onItemClick
    )
}
