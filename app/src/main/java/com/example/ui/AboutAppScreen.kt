package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import kotlinx.coroutines.delay

object AppIdentityConstants {
    const val APP_NAME_AR = "نور الهجرين"
    const val APP_NAME_EN = "Noor Al-Hijrain"
    const val DEVELOPER_NAME_AR = "سليم بن كليب"
    const val DEVELOPER_NAME_EN = "Saleem Bin Kulaib"
    const val CONTACT_PHONE_DISPLAY = "779908108"
    const val CONTACT_PHONE_E164 = "+967779908108"
    const val WHATSAPP_URL = "https://wa.me/967779908108"

    fun appVersionName(context: Context): String = runCatching {
        val pm = context.packageManager
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        pkgInfo.versionName ?: "1.0"
    }.getOrDefault("1.0")

    fun openPhoneDialer(context: Context, onError: (String) -> Unit, isArabic: Boolean) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$CONTACT_PHONE_DISPLAY")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            onError(if (isArabic) "تعذر فتح تطبيق الاتصال" else "Unable to open phone dialer")
        }
    }

    fun openWhatsApp(context: Context, onError: (String) -> Unit, isArabic: Boolean) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(WHATSAPP_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            onError(if (isArabic) "تعذر فتح واتساب على هذا الجهاز" else "Unable to open WhatsApp on this device")
        }
    }
}

/**
 * Refined Emerald & Gold Splash Screen shown briefly at app launch.
 */
@Composable
fun NoorSplashScreen(
    isArabic: Boolean = true,
    activeSeason: com.example.model.IslamicSeasonDoc = com.example.model.IslamicSeasonPresets.defaultSeason,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(context) { com.example.model.BrandLogoStore.init(context) }
    val logoConfig by com.example.model.BrandLogoStore.config.collectAsState()
    val reducedMotion = remember(context) { isDeviceReducedMotionEnabled(context) }
    val subtitleAlpha = remember { Animatable(if (reducedMotion || !logoConfig.animationEnabled) 1f else 0f) }
    val footerAlpha = remember { Animatable(if (reducedMotion || !logoConfig.animationEnabled) 1f else 0f) }

    val spec = com.example.ui.theme.LocalSeasonalThemeSpec.current
    val heroStart = spec.heroStartColor
    val heroEnd = spec.heroEndColor
    val accent = spec.accentColor
    val titleFont = com.example.ui.theme.seasonFontFamily(activeSeason.fontFamilyKey)

    // Lock splash timing on launch so background Firestore syncs never restart the splash timer
    val lockedDurationMs = remember {
        when {
            reducedMotion -> 650L
            !logoConfig.animationEnabled -> 1200L
            else -> logoConfig.splashDurationMs.coerceIn(2000, 3000).toLong()
        }
    }
    val lockedAnimEnabled = remember { logoConfig.animationEnabled && !reducedMotion }

    LaunchedEffect(Unit) {
        if (!lockedAnimEnabled) {
            subtitleAlpha.snapTo(1f)
            footerAlpha.snapTo(1f)
            delay(lockedDurationMs)
            onFinished()
            return@LaunchedEffect
        }
        val smoothEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
        // Wait for the emblem & «نور الهجرين» title to finish unveiling gracefully
        val introWaitMs = (lockedDurationMs * 0.46f).toLong().coerceIn(850L, 1450L)
        delay(introWaitMs)
        subtitleAlpha.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = smoothEase))
        footerAlpha.animateTo(1f, animationSpec = tween(durationMillis = 360, easing = smoothEase))
        val elapsed = introWaitMs + 520L + 360L
        delay((lockedDurationMs - elapsed).coerceAtLeast(350L))
        onFinished()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(heroStart, heroEnd, heroStart)
                )
            )
            .testTag("noor_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        val responsiveEmblemSize = (minOf(maxWidth, maxHeight) * 0.34f).coerceIn(118.dp, 168.dp)
        val responsiveTitleSize = (responsiveEmblemSize.value * 0.275f).coerceIn(33f, 44f).sp

        // Cached Islamic 8-point geometric rosette & radial gold aura (zero per-frame allocations)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val cx = size.width / 2f
                    val cy = size.height * 0.44f
                    val center = androidx.compose.ui.geometry.Offset(cx, cy)
                    val outerR = size.minDimension * 0.46f
                    val auraBrush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.14f), Color.Transparent),
                        center = center,
                        radius = outerR * 1.15f
                    )
                    val outerRingStroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                    val innerRingStroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                    val squareSize = outerR * 1.05f
                    val half = squareSize / 2f
                    val starPaths = listOf(0f, 45f).map { angle ->
                        val rad = Math.toRadians(angle.toDouble())
                        androidx.compose.ui.graphics.Path().apply {
                            val corners = arrayOf(
                                -half to -half,
                                half to -half,
                                half to half,
                                -half to half
                            )
                            corners.forEachIndexed { idx, (px, py) ->
                                val rx = (px * kotlin.math.cos(rad) - py * kotlin.math.sin(rad)).toFloat() + cx
                                val ry = (px * kotlin.math.sin(rad) + py * kotlin.math.cos(rad)).toFloat() + cy
                                if (idx == 0) moveTo(rx, ry) else lineTo(rx, ry)
                            }
                            close()
                        }
                    }
                    onDrawBehind {
                        drawCircle(brush = auraBrush, radius = outerR * 1.15f, center = center)
                        drawCircle(color = accent.copy(alpha = 0.14f), radius = outerR * 0.92f, center = center, style = outerRingStroke)
                        drawCircle(color = accent.copy(alpha = 0.08f), radius = outerR * 0.76f, center = center, style = innerRingStroke)
                        for (p in starPaths) {
                            drawPath(p, color = accent.copy(alpha = 0.11f), style = innerRingStroke)
                        }
                    }
                }
        )
        SeasonMotifOverlay(
            motifStyle = activeSeason.motifStyle,
            accentColor = accent,
            animationStyle = activeSeason.animationStyle,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NoorAnimatedLogo(
                config = logoConfig,
                emblemSize = responsiveEmblemSize,
                showTitle = true,
                showEnglishSubtitle = true,
                titleFontFamily = titleFont,
                titleFontSize = responsiveTitleSize,
                titleColor = accent,
                subtitleColor = Color(0xFFD9EDE5),
                seasonalLogoUrl = activeSeason.logoUrl,
                isArabic = isArabic
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier.alpha(subtitleAlpha.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (isArabic) "أهلاً بك في نور الهجرين" else "Welcome to Noor Al-Hijrain",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF6F2E7),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("splash_greeting_text")
                )
                Text(
                    text = if (isArabic) "رفيقك للقرآن الكريم والعبادة اليومية" else "Your companion for the Holy Quran & daily worship",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFCDE6DC),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("splash_subtitle_text")
                )
            }
            if (activeSeason.seasonKey != com.example.model.IslamicSeasonPresets.KEY_DEFAULT) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.16f),
                    modifier = Modifier.border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(50))
                ) {
                    Text(
                        text = if (isArabic) activeSeason.greetingAr.ifBlank { activeSeason.nameAr }
                        else activeSeason.greetingEn.ifBlank { activeSeason.nameEn },
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp, start = 24.dp, end = 24.dp)
                .alpha(footerAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isArabic) "تصميم وبرمجة: ${AppIdentityConstants.DEVELOPER_NAME_AR}"
                else "Designed & Developed by: ${AppIdentityConstants.DEVELOPER_NAME_EN}",
                style = MaterialTheme.typography.labelMedium,
                color = accent.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isArabic) "للتواصل: ${AppIdentityConstants.CONTACT_PHONE_DISPLAY}"
                else "Contact: ${AppIdentityConstants.CONTACT_PHONE_DISPLAY}",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD9EDE5).copy(alpha = 0.8f)
            )
        }
    }
}

/**
 * Reusable developer attribution footer with interactive contact options (Call / WhatsApp).
 * Set [compact] = true for the subtle HomeScreen footer line.
 */
@Composable
fun DeveloperCreditsFooter(
    isArabic: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onOpenAbout: (() -> Unit)? = null,
    onShowToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var showContactDialog by remember { mutableStateOf(false) }

    if (compact) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f),
            modifier = modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(16.dp)
                )
                .testTag("home_developer_credits_footer")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isArabic) "تصميم وبرمجة: ${AppIdentityConstants.DEVELOPER_NAME_AR}"
                    else "Design & Dev: ${AppIdentityConstants.DEVELOPER_NAME_EN}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isArabic) "للتواصل: ${AppIdentityConstants.CONTACT_PHONE_DISPLAY}"
                        else "Contact: ${AppIdentityConstants.CONTACT_PHONE_DISPLAY}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            textDecoration = TextDecoration.Underline
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showContactDialog = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("home_contact_phone_link")
                    )
                    if (onOpenAbout != null) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = if (isArabic) "حول التطبيق" else "About",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenAbout)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("home_open_about_link")
                        )
                    }
                }
            }
        }
    } else {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(20.dp)
                )
                .testTag("settings_developer_credits_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isArabic) "تصميم وبرمجة: ${AppIdentityConstants.DEVELOPER_NAME_AR}"
                        else "Designed & Developed by: ${AppIdentityConstants.DEVELOPER_NAME_EN}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = if (isArabic) "للتواصل: ${AppIdentityConstants.CONTACT_PHONE_DISPLAY}"
                    else "Contact: ${AppIdentityConstants.CONTACT_PHONE_DISPLAY}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = TextDecoration.Underline
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showContactDialog = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("settings_contact_phone_link")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { AppIdentityConstants.openPhoneDialer(context, onShowToast, isArabic) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("credits_call_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isArabic) "اتصال" else "Call", maxLines = 1)
                    }
                    Button(
                        onClick = { AppIdentityConstants.openWhatsApp(context, onShowToast, isArabic) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("credits_whatsapp_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isArabic) "واتساب" else "WhatsApp", maxLines = 1)
                    }
                }

                if (onOpenAbout != null) {
                    TextButton(
                        onClick = onOpenAbout,
                        modifier = Modifier.testTag("settings_open_about_btn")
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isArabic) "حول التطبيق" else "About App")
                    }
                }
            }
        }
    }

    if (showContactDialog) {
        AlertDialog(
            onDismissRequest = { showContactDialog = false },
            title = {
                Text(
                    text = if (isArabic) "التواصل مع المطور" else "Contact Developer",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isArabic) {
                        "${AppIdentityConstants.DEVELOPER_NAME_AR}\n${AppIdentityConstants.CONTACT_PHONE_DISPLAY}\nاختر وسيلة التواصل المناسبة:"
                    } else {
                        "${AppIdentityConstants.DEVELOPER_NAME_EN}\n${AppIdentityConstants.CONTACT_PHONE_DISPLAY}\nChoose how you would like to reach out:"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showContactDialog = false
                        AppIdentityConstants.openWhatsApp(context, onShowToast, isArabic)
                    },
                    modifier = Modifier.testTag("dialog_whatsapp_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "واتساب" else "WhatsApp")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showContactDialog = false
                        AppIdentityConstants.openPhoneDialer(context, onShowToast, isArabic)
                    },
                    modifier = Modifier.testTag("dialog_call_btn")
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "اتصال" else "Call")
                }
            }
        )
    }
}

/**
 * Standalone "About App" (حول التطبيق) screen for Noor Al-Hijrain.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutAppScreen(
    isArabic: Boolean,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val versionName = remember(context) { AppIdentityConstants.appVersionName(context) }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isArabic) "حول التطبيق" else "About App",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("about_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isArabic) "رجوع" else "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.statusBarsPadding()
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Identity Card with Logo & Version
                val activeSeason = com.example.ui.theme.LocalActiveSeason.current
                val aboutSpec = com.example.ui.theme.LocalSeasonalThemeSpec.current
                val aboutHeroStart = aboutSpec.heroStartColor
                val aboutHeroEnd = aboutSpec.heroEndColor
                val aboutAccent = aboutSpec.accentColor
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = aboutHeroEnd),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, aboutAccent.copy(alpha = 0.65f), RoundedCornerShape(26.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(listOf(aboutHeroStart, aboutHeroEnd))
                            )
                            .padding(vertical = 28.dp, horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        SeasonMotifOverlay(
                            motifStyle = activeSeason.motifStyle,
                            accentColor = aboutAccent,
                            animationStyle = activeSeason.animationStyle,
                            modifier = Modifier.matchParentSize()
                        )
                        val aboutLogoConfig by com.example.model.BrandLogoStore.config.collectAsState()
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NoorAnimatedLogo(
                                config = aboutLogoConfig,
                                emblemSize = 120.dp,
                                showTitle = true,
                                showEnglishSubtitle = true,
                                titleFontFamily = com.example.ui.theme.seasonFontFamily(activeSeason.fontFamilyKey),
                                titleFontSize = 36.sp,
                                titleColor = aboutAccent,
                                subtitleColor = Color.White.copy(alpha = 0.86f),
                                seasonalLogoUrl = activeSeason.logoUrl,
                                isArabic = isArabic
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = aboutAccent.copy(alpha = 0.18f),
                                modifier = Modifier.border(1.dp, aboutAccent.copy(alpha = 0.5f), RoundedCornerShape(50))
                            ) {
                                Text(
                                    text = if (isArabic) "الإصدار $versionName" else "Version $versionName",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = aboutAccent,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Short Description Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isArabic) "عن تطبيق نور الهجرين" else "About Noor Al-Hijrain",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isArabic) {
                                "تطبيق إسلامي متكامل يضم المصحف الشريف بالرسم العثماني، التفاسير والترجمات الموثوقة، مكتبة التلاوات الصوتية والإذاعات الإسلامية المباشرة ودون إنترنت، مدير التنزيلات المركزي، مواقيت الصلاة الدقيقة لجميع مناطق حضرموت والعالم، اتجاه القبلة، الأذكار، وجدول الختمة والحفظ."
                            } else {
                                "A comprehensive Islamic companion featuring the Holy Quran in Uthmani script, authentic tafsir and translations, audio recitations, live and offline Islamic radio, a centralized download manager, accurate prayer times for all Hadramawt districts and worldwide, Qibla compass, Azkar, and Khatmah/Hifz tracking."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 24.sp
                        )
                    }
                }

                // Developer Credits & Direct Contact Buttons
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (isArabic) "تصميم وبرمجة" else "Design & Development",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isArabic) AppIdentityConstants.DEVELOPER_NAME_AR else AppIdentityConstants.DEVELOPER_NAME_EN,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        Text(
                            text = if (isArabic) "للتواصل: ${AppIdentityConstants.CONTACT_PHONE_DISPLAY}"
                            else "Contact: ${AppIdentityConstants.CONTACT_PHONE_DISPLAY}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { AppIdentityConstants.openPhoneDialer(context, onShowToast, isArabic) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("about_call_btn"),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isArabic) "اتصال هاتفي" else "Call", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            Button(
                                onClick = { AppIdentityConstants.openWhatsApp(context, onShowToast, isArabic) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("about_whatsapp_btn"),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isArabic) "مراسلة واتساب" else "WhatsApp", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }

                // Copyright Notice
                Text(
                    text = if (isArabic) {
                        "© 2026 ${AppIdentityConstants.APP_NAME_AR} — جميع الحقوق محفوظة\nتصميم وبرمجة: ${AppIdentityConstants.DEVELOPER_NAME_AR}"
                    } else {
                        "© 2026 ${AppIdentityConstants.APP_NAME_EN} — All Rights Reserved\nDesigned & Developed by ${AppIdentityConstants.DEVELOPER_NAME_EN}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(top = 6.dp, bottom = 24.dp)
                )
            }
        }
    }
}
