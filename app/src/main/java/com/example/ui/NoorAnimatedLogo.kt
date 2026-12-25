package com.example.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BrandLogoConfig
import com.example.model.LogoAnimationStyle
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Gold300
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Preserved exact brand colors of نور الهجرين
private val DeepEmerald = Color(0xFF042119)
private val RichEmerald = Color(0xFF0A4735)
private val SoftEmerald = Color(0xFF12654C)
private val GoldBright = Color(0xFFFBE29A)
private val GoldWarm = Color(0xFFE0B243)
private val GoldBronze = Color(0xFF9E7018)
private val IvoryPaper = Color(0xFFFDF8EC)
private val IvoryShade = Color(0xFFE8D8B0)

// Luxurious, silky deceleration with zero overshoot/jitter
private val SilkEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val SilkEaseInOut = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)

/** Checks whether the user enabled "Remove animations / Reduce motion" in Android system settings. */
fun isDeviceReducedMotionEnabled(context: Context): Boolean = runCatching {
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1.0f
    )
    scale.isNaN() || scale <= 0.01f
}.getOrDefault(false)

/**
 * Luxury Islamic animated logo for **نور الهجرين**.
 *
 * Performance & fluidity architecture:
 * - Zero per-frame Compose recompositions: all motion values are read strictly inside
 *   `graphicsLayer { ... }` and `drawWithCache { onDrawBehind { ... } }`.
 * - Zero per-frame allocations: all vector `Path`s (including the boolean-combined crescent)
 *   and `Brush` gradients are cached once per emblem pixel size.
 * - One-shot entrance guard (`rememberSaveable(replayKey)`): prevents re-running the reveal
 *   animation on minor UI refreshes, theme updates, or lifecycle resumes.
 * - Battery-friendly lifecycle-aware ambient drift driven by `withFrameNanos`, pausing cleanly
 *   on `ON_PAUSE`/`ON_STOP` without resetting or snapping animation phase.
 */
@Composable
fun NoorAnimatedLogo(
    config: BrandLogoConfig = BrandLogoConfig.default(),
    emblemSize: Dp = 116.dp,
    showTitle: Boolean = true,
    showEnglishSubtitle: Boolean = false,
    titleFontFamily: FontFamily = AmiriFontFamily,
    titleFontSize: TextUnit = 38.sp,
    titleColor: Color = Gold300,
    subtitleColor: Color = Color(0xFFD9EDE5),
    seasonalLogoUrl: String = "",
    replayKey: Int = 0,
    isArabic: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    var reducedMotion by remember(context) { mutableStateOf(isDeviceReducedMotionEnabled(context)) }
    var isAppActive by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME, Lifecycle.Event.ON_START -> {
                    reducedMotion = isDeviceReducedMotionEnabled(context)
                    isAppActive = true
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isAppActive = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // One-shot guard keyed exclusively to replayKey so routine UI refreshes never replay the logo.
    var hasFinishedEntrance by rememberSaveable(replayKey) { mutableStateOf(false) }

    val startImmediatelyStatic = !config.animationEnabled || reducedMotion || hasFinishedEntrance
    val revealProgress = remember { Animatable(if (startImmediatelyStatic) 1f else 0f) }
    val titleReveal = remember { Animatable(if (startImmediatelyStatic) 1f else 0f) }
    val introShimmer = remember { Animatable(-0.45f) }

    // Ambient phase states updated strictly in draw/layer phase (zero recompositions)
    val orbitDegState = remember { mutableFloatStateOf(0f) }
    val breathState = remember { mutableFloatStateOf(1f) }
    val ambientShimmerState = remember { mutableFloatStateOf(-0.45f) }

    val speedMult = config.speed.multiplier.coerceIn(0.55f, 1.8f)

    // Sequenced entrance timeline (plays once per replayKey)
    LaunchedEffect(replayKey, config.animationEnabled, reducedMotion) {
        if (!config.animationEnabled || reducedMotion) {
            revealProgress.snapTo(1f)
            titleReveal.snapTo(1f)
            introShimmer.snapTo(-0.45f)
            hasFinishedEntrance = true
            return@LaunchedEffect
        }
        if (hasFinishedEntrance) {
            revealProgress.snapTo(1f)
            titleReveal.snapTo(1f)
            introShimmer.snapTo(-0.45f)
            return@LaunchedEffect
        }

        revealProgress.snapTo(0f)
        titleReveal.snapTo(0f)
        introShimmer.snapTo(-0.45f)

        val revealMs = (
            if (config.style == LogoAnimationStyle.SERENE_FADE) 1050f else 1350f
            ).div(speedMult).toInt().coerceIn(700, 2100)
        val titleMs = (620f / speedMult).toInt().coerceIn(380, 950)
        val shimmerMs = (1050f / speedMult).toInt().coerceIn(650, 1500)
        val shimmerDelay = (revealMs * 0.34f).toLong()
        val titleDelay = if (config.style == LogoAnimationStyle.SERENE_FADE) {
            (revealMs * 0.32f).toLong()
        } else {
            (revealMs * 0.56f).toLong()
        }

        coroutineScope {
            launch {
                revealProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = revealMs,
                        easing = SilkEaseOut
                    )
                )
            }
            launch {
                delay(shimmerDelay)
                introShimmer.animateTo(
                    targetValue = 1.45f,
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = shimmerMs,
                        easing = SilkEaseInOut
                    )
                )
                introShimmer.snapTo(-0.45f)
            }
            launch {
                delay(titleDelay)
                titleReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = titleMs,
                        easing = SilkEaseOut
                    )
                )
            }
        }
        hasFinishedEntrance = true
    }

    // Battery-friendly, lifecycle-paused ambient motion (never resets phase on pause/resume)
    val shouldRunAmbient = config.animationEnabled &&
        !reducedMotion &&
        isAppActive &&
        hasFinishedEntrance &&
        config.repeatCalmly &&
        config.style != LogoAnimationStyle.SERENE_FADE

    LaunchedEffect(shouldRunAmbient, config.styleKey, speedMult) {
        if (!shouldRunAmbient) {
            breathState.floatValue = 1f
            ambientShimmerState.floatValue = -0.45f
            return@LaunchedEffect
        }
        var lastNanos = 0L
        var breathAccum = 0f
        var shimmerAccum = 0f
        val shimmerCycleSec = (5.4f / speedMult).coerceIn(3.4f, 8.5f)
        val shimmerSweepSec = (1.25f / speedMult).coerceIn(0.85f, 1.9f)
        val orbitDegPerSec = when (config.style) {
            LogoAnimationStyle.GOLDEN_ORBIT -> 10.5f * speedMult
            LogoAnimationStyle.ROYAL_REVEAL -> 3.2f * speedMult
            else -> 0f
        }
        val breathPeriodSec = (4.4f / speedMult).coerceIn(2.6f, 6.8f)

        while (true) {
            withFrameNanos { nowNanos ->
                if (lastNanos == 0L) {
                    lastNanos = nowNanos
                    return@withFrameNanos
                }
                val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nowNanos

                if (orbitDegPerSec > 0f) {
                    orbitDegState.floatValue = (orbitDegState.floatValue + orbitDegPerSec * dt) % 360f
                }

                breathAccum = (breathAccum + dt) % breathPeriodSec
                val wave = sin((breathAccum / breathPeriodSec) * (2.0 * PI)).toFloat()
                breathState.floatValue = 0.96f + 0.12f * wave

                shimmerAccum = (shimmerAccum + dt) % shimmerCycleSec
                ambientShimmerState.floatValue = if (shimmerAccum <= shimmerSweepSec) {
                    val t = SilkEaseInOut.transform((shimmerAccum / shimmerSweepSec).coerceIn(0f, 1f))
                    -0.45f + 1.90f * t
                } else {
                    -0.45f
                }
            }
        }
    }

    val titleOffsetPx = remember(density) { with(density) { 10.dp.toPx() } }
    val glowStrength = config.glowIntensity.coerceIn(0f, 1f)
    val style = config.style

    val customLocalFile = remember(config.customLogoLocalPath) {
        config.customLogoLocalPath
            .takeIf { it.isNotBlank() }
            ?.let { File(it) }
            ?.takeIf { it.exists() && it.length() > 0L }
    }
    val customRemoteUrl = config.safeCustomLogoUrl()
        ?: seasonalLogoUrl.takeIf { it.startsWith("https://", ignoreCase = true) }

    val appDesc = stringResource(R.string.content_desc_app_icon)

    val revealProvider: () -> Float = revealProgress::value
    val shimmerProvider: () -> Float = {
        val intro = introShimmer.value
        if (intro in -0.35f..1.40f) intro else ambientShimmerState.floatValue
    }
    val glowProvider: () -> Float = {
        glowStrength * revealProgress.value * breathState.floatValue
    }
    val ornamentRotationProvider: () -> Float = {
        val p = revealProgress.value
        when (style) {
            LogoAnimationStyle.GOLDEN_ORBIT -> (1f - p) * -14f + orbitDegState.floatValue
            LogoAnimationStyle.ROYAL_REVEAL -> (1f - p) * -18f + orbitDegState.floatValue
            else -> 0f
        }
    }
    val crescentTiltProvider: () -> Float = {
        val p = revealProgress.value
        when (style) {
            LogoAnimationStyle.SERENE_FADE -> 0f
            LogoAnimationStyle.SHIMMER_BREATH -> (1f - p) * -3f
            else -> (1f - p) * -6f
        }
    }

    Column(
        modifier = modifier
            .semantics { contentDescription = if (isArabic) "شعار نور الهجرين" else "Noor Al-Hijrain Logo" }
            .testTag("noor_animated_logo"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(emblemSize)
                .graphicsLayer {
                    val p = revealProgress.value
                    alpha = p
                    val sc = when (style) {
                        LogoAnimationStyle.SERENE_FADE -> 0.96f + 0.04f * p
                        else -> 0.90f + 0.10f * p
                    }
                    scaleX = sc
                    scaleY = sc
                },
            contentAlignment = Alignment.Center
        ) {
            // Outer soft golden aura halo (cached brush, zero recomposition)
            GoldenAuraHalo(
                glowProvider = glowProvider,
                modifier = Modifier.fillMaxSize()
            )

            val medallionModifier = Modifier
                .fillMaxSize(0.86f)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    brush = Brush.sweepGradient(listOf(GoldBright, GoldBronze, GoldWarm, GoldBright)),
                    shape = CircleShape
                )

            when {
                customLocalFile != null -> {
                    Box(modifier = medallionModifier.background(Emerald950)) {
                        AsyncImage(
                            model = customLocalFile,
                            contentDescription = appDesc,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        ShimmerSweepOverlay(
                            shimmerProvider = shimmerProvider,
                            glowProvider = glowProvider
                        )
                    }
                }
                customRemoteUrl != null -> {
                    Box(modifier = medallionModifier.background(Emerald950)) {
                        AsyncImage(
                            model = customRemoteUrl,
                            contentDescription = appDesc,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        ShimmerSweepOverlay(
                            shimmerProvider = shimmerProvider,
                            glowProvider = glowProvider
                        )
                    }
                }
                !config.useVectorEmblem -> {
                    Box(modifier = medallionModifier.background(Emerald950)) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_noor_foreground),
                            contentDescription = appDesc,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        ShimmerSweepOverlay(
                            shimmerProvider = shimmerProvider,
                            glowProvider = glowProvider
                        )
                    }
                }
                else -> {
                    NoorIslamicEmblemCanvas(
                        revealProvider = revealProvider,
                        ornamentRotationProvider = ornamentRotationProvider,
                        crescentTiltProvider = crescentTiltProvider,
                        shimmerProvider = shimmerProvider,
                        glowProvider = glowProvider,
                        modifier = Modifier
                            .fillMaxSize(0.92f)
                            .testTag("noor_vector_emblem")
                    )
                }
            }
        }

        if (showTitle) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = AppIdentityConstants.APP_NAME_AR,
                fontFamily = titleFontFamily,
                fontSize = titleFontSize,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .graphicsLayer {
                        val t = titleReveal.value
                        alpha = t
                        translationY = (1f - t) * titleOffsetPx
                    }
                    .testTag("noor_animated_logo_title")
            )
            if (showEnglishSubtitle) {
                Text(
                    text = AppIdentityConstants.APP_NAME_EN.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.8.sp,
                    color = subtitleColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        alpha = titleReveal.value
                        translationY = (1f - titleReveal.value) * (titleOffsetPx * 0.65f)
                    }
                )
            }
        }
    }
}

@Composable
private fun GoldenAuraHalo(
    glowProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.drawWithCache {
            val auraRadius = size.minDimension * 0.62f
            val center = Offset(size.width / 2f, size.height / 2f)
            val auraBrush = Brush.radialGradient(
                0f to GoldBright.copy(alpha = 0.42f),
                0.52f to GoldWarm.copy(alpha = 0.16f),
                1f to Color.Transparent,
                center = center,
                radius = auraRadius
            )
            onDrawBehind {
                val glow = glowProvider().coerceIn(0f, 1.15f)
                if (glow > 0.02f) {
                    drawCircle(
                        brush = auraBrush,
                        radius = auraRadius,
                        center = center,
                        alpha = (glow * 0.85f).coerceIn(0f, 1f)
                    )
                }
            }
        }
    )
}

@Composable
private fun ShimmerSweepOverlay(
    shimmerProvider: () -> Float,
    glowProvider: () -> Float
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val band = w * 0.34f
                val beamBrush = Brush.linearGradient(
                    0f to Color.Transparent,
                    0.28f to GoldWarm.copy(alpha = 0.14f),
                    0.50f to GoldBright.copy(alpha = 0.42f),
                    0.72f to GoldWarm.copy(alpha = 0.14f),
                    1f to Color.Transparent,
                    start = Offset(0f, 0f),
                    end = Offset(band, h * 0.65f)
                )
                onDrawBehind {
                    val progress = shimmerProvider()
                    if (progress in -0.35f..1.40f) {
                        val glow = glowProvider().coerceIn(0.25f, 1.1f)
                        val x = progress * (w + band * 2f) - band
                        drawContext.canvas.save()
                        drawContext.canvas.translate(x, 0f)
                        drawRect(
                            brush = beamBrush,
                            topLeft = Offset(-band * 0.2f, 0f),
                            size = Size(band * 1.4f, h),
                            alpha = (0.72f * glow).coerceIn(0f, 0.88f)
                        )
                        drawContext.canvas.restore()
                    }
                }
            }
    )
}

/**
 * High-resolution cached vector Canvas emblem:
 * Emerald medallion, rotating 8-point Islamic rosette, sculpted crescent moon, radiant star,
 * open Mushaf with curved parchment pages, and velvety diagonal gold light reflection.
 * Every `Path` and `Brush` is constructed ONCE per size change for locked 60/120 FPS rendering.
 */
@Composable
private fun NoorIslamicEmblemCanvas(
    revealProvider: () -> Float,
    ornamentRotationProvider: () -> Float,
    crescentTiltProvider: () -> Float,
    shimmerProvider: () -> Float,
    glowProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .drawWithCache {
                val w = size.width
                val h = size.height
                val r = size.minDimension / 2f
                val cx = w / 2f
                val cy = h / 2f
                val center = Offset(cx, cy)

                // Clip circle mask so shimmer and rings stay razor-sharp without extra offscreen layer
                val clipCircle = Path().apply {
                    addOval(Rect(cx - r * 0.965f, cy - r * 0.965f, cx + r * 0.965f, cy + r * 0.965f))
                }

                // 1. Medallion gradient
                val medallionBrush = Brush.radialGradient(
                    colors = listOf(SoftEmerald, RichEmerald, DeepEmerald),
                    center = Offset(cx, cy - r * 0.16f),
                    radius = r * 1.15f
                )

                // 2. Islamic 8-point rosette paths & pearl dots
                val rosetteRadius = r * 0.84f
                val rosetteStroke = Stroke(width = r * 0.017f, join = StrokeJoin.Round, cap = StrokeCap.Round)
                val squareHalf = rosetteRadius * 0.72f
                val rosettePaths = listOf(0f, 45f).map { deg ->
                    Path().apply {
                        val rad = deg * PI / 180.0
                        val pts = arrayOf(
                            -squareHalf to -squareHalf,
                            squareHalf to -squareHalf,
                            squareHalf to squareHalf,
                            -squareHalf to squareHalf
                        )
                        pts.forEachIndexed { idx, (px, py) ->
                            val rx = (px * cos(rad) - py * sin(rad)).toFloat() + cx
                            val ry = (px * sin(rad) + py * cos(rad)).toFloat() + cy
                            if (idx == 0) moveTo(rx, ry) else lineTo(rx, ry)
                        }
                        close()
                    }
                }
                val pearlOffsets = Array(8) { i ->
                    val a = i * (PI / 4.0)
                    Offset(
                        cx + (rosetteRadius * 0.90f * cos(a)).toFloat(),
                        cy + (rosetteRadius * 0.90f * sin(a)).toFloat()
                    )
                }
                val pearlRadius = rosetteRadius * 0.028f

                // 3. Double beveled golden rim strokes
                val outerRimBrush = Brush.linearGradient(
                    colors = listOf(GoldBright, GoldWarm, GoldBronze, GoldBright),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
                val outerRimStroke = Stroke(width = r * 0.055f)
                val innerRimStroke = Stroke(width = r * 0.014f)

                // 4. Soft upward golden light brush behind the Mushaf
                val mushafGlowCenter = Offset(cx, cy + r * 0.05f)
                val mushafGlowRadius = r * 0.56f
                val mushafGlowBrush = Brush.radialGradient(
                    colors = listOf(GoldBright.copy(alpha = 0.40f), Color.Transparent),
                    center = mushafGlowCenter,
                    radius = mushafGlowRadius
                )

                // 5. Sculpted Crescent Moon (boolean difference computed ONCE!)
                val crescentCenter = Offset(cx, cy - r * 0.15f)
                val outerMoon = Path().apply {
                    addOval(
                        Rect(
                            left = crescentCenter.x - r * 0.34f,
                            top = crescentCenter.y - r * 0.34f,
                            right = crescentCenter.x + r * 0.34f,
                            bottom = crescentCenter.y + r * 0.34f
                        )
                    )
                }
                val cutoutMoon = Path().apply {
                    addOval(
                        Rect(
                            left = crescentCenter.x - r * 0.24f,
                            top = crescentCenter.y - r * 0.39f,
                            right = crescentCenter.x + r * 0.34f,
                            bottom = crescentCenter.y + r * 0.19f
                        )
                    )
                }
                val crescentPath = Path.combine(PathOperation.Difference, outerMoon, cutoutMoon)
                val crescentBrush = Brush.linearGradient(
                    colors = listOf(GoldBright, GoldWarm, GoldBronze),
                    start = Offset(cx - r * 0.3f, crescentCenter.y - r * 0.3f),
                    end = Offset(cx + r * 0.3f, crescentCenter.y + r * 0.3f)
                )

                // 6. Radiant 8-point star nestled inside the crescent curve
                val starCenter = Offset(cx + r * 0.05f, crescentCenter.y - r * 0.06f)
                val starPath = Path().apply {
                    val outerR = r * 0.125f
                    val innerR = r * 0.05f
                    for (i in 0 until 16) {
                        val rad = (i * 22.5 - 90.0) * PI / 180.0
                        val radLen = if (i % 2 == 0) outerR else innerR
                        val x = starCenter.x + (cos(rad) * radLen).toFloat()
                        val y = starCenter.y + (sin(rad) * radLen).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }

                // 7. Elegant Open Mushaf geometry & brushes
                val baseY = cy + r * 0.48f
                val halfW = r * 0.44f
                val pageH = r * 0.27f
                val standBrush = Brush.horizontalGradient(listOf(GoldBronze, GoldBright, GoldBronze))
                val standTopLeft = Offset(cx - halfW * 1.07f, baseY - pageH * 0.10f)
                val standSize = Size(halfW * 2.14f, r * 0.075f)
                val standCorner = CornerRadius(r * 0.04f, r * 0.04f)

                val leftPage = Path().apply {
                    moveTo(cx, baseY - pageH * 0.10f)
                    quadraticTo(cx - halfW * 0.46f, baseY - pageH * 0.34f, cx - halfW, baseY - pageH * 0.08f)
                    lineTo(cx - halfW * 0.96f, baseY - pageH * 0.96f)
                    quadraticTo(cx - halfW * 0.48f, baseY - pageH * 1.24f, cx, baseY - pageH * 0.90f)
                    close()
                }
                val rightPage = Path().apply {
                    moveTo(cx, baseY - pageH * 0.10f)
                    quadraticTo(cx + halfW * 0.46f, baseY - pageH * 0.34f, cx + halfW, baseY - pageH * 0.08f)
                    lineTo(cx + halfW * 0.96f, baseY - pageH * 0.96f)
                    quadraticTo(cx + halfW * 0.48f, baseY - pageH * 1.24f, cx, baseY - pageH * 0.90f)
                    close()
                }
                val leftPageBrush = Brush.linearGradient(
                    colors = listOf(IvoryShade, IvoryPaper),
                    start = Offset(cx - halfW, baseY),
                    end = Offset(cx, baseY - pageH)
                )
                val rightPageBrush = Brush.linearGradient(
                    colors = listOf(IvoryPaper, IvoryShade),
                    start = Offset(cx, baseY - pageH),
                    end = Offset(cx + halfW, baseY)
                )
                val pageOutlineStroke = Stroke(width = r * 0.018f, join = StrokeJoin.Round, cap = StrokeCap.Round)
                val spineStart = Offset(cx, baseY - pageH * 0.90f)
                val spineEnd = Offset(cx, baseY - pageH * 0.08f)
                val spineWidth = r * 0.025f
                val lineWidth = r * 0.014f
                val lineColor = RichEmerald.copy(alpha = 0.45f)
                val mushafLinePairs = (1..3).flatMap { row ->
                    val y = baseY - pageH * (0.28f + row * 0.24f * 0.72f)
                    listOf(
                        Offset(cx - halfW * 0.78f, y) to Offset(cx - halfW * 0.18f, y - pageH * 0.04f),
                        Offset(cx + halfW * 0.18f, y - pageH * 0.04f) to Offset(cx + halfW * 0.78f, y)
                    )
                }

                // 8. Soft diagonal golden shimmer beam (band cached once)
                val beamWidth = w * 0.34f
                val shimmerBrush = Brush.linearGradient(
                    0f to Color.Transparent,
                    0.30f to GoldWarm.copy(alpha = 0.13f),
                    0.50f to GoldBright.copy(alpha = 0.40f),
                    0.70f to GoldWarm.copy(alpha = 0.13f),
                    1f to Color.Transparent,
                    start = Offset(0f, 0f),
                    end = Offset(beamWidth, h * 0.70f)
                )

                onDrawBehind {
                    val reveal = revealProvider().coerceIn(0f, 1f)
                    val ornamentRot = ornamentRotationProvider()
                    val crescentTilt = crescentTiltProvider()
                    val shimmer = shimmerProvider()
                    val glow = glowProvider().coerceIn(0f, 1.15f)

                    clipPath(clipCircle) {
                        // Deep Emerald radial medallion background
                        drawCircle(brush = medallionBrush, radius = r * 0.96f, center = center)

                        // Rotating delicate 8-point Islamic geometric rosette
                        val rosetteAlpha = (0.28f + 0.18f * reveal).coerceIn(0f, 0.52f)
                        val pearlAlpha = (rosetteAlpha + 0.16f).coerceAtMost(0.70f)
                        rotate(degrees = ornamentRot, pivot = center) {
                            for (p in rosettePaths) {
                                drawPath(path = p, color = GoldBright.copy(alpha = rosetteAlpha), style = rosetteStroke)
                            }
                            for (dot in pearlOffsets) {
                                drawCircle(color = GoldBright.copy(alpha = pearlAlpha), radius = pearlRadius, center = dot)
                            }
                        }

                        // Soft upward golden glow behind the Mushaf
                        if (glow > 0.02f) {
                            drawCircle(
                                brush = mushafGlowBrush,
                                radius = mushafGlowRadius,
                                center = mushafGlowCenter,
                                alpha = (glow * 0.85f).coerceIn(0f, 1f)
                            )
                        }

                        // Sculpted Golden Crescent Moon with restrained poised settle
                        rotate(degrees = crescentTilt, pivot = crescentCenter) {
                            drawPath(path = crescentPath, brush = crescentBrush)
                        }

                        // Radiant 8-point star nestled cleanly inside the crescent
                        val starScale = 0.82f + 0.18f * reveal
                        scale(scale = starScale, pivot = starCenter) {
                            drawPath(path = starPath, color = GoldBright, alpha = 0.70f + 0.28f * reveal)
                        }

                        // Open Mushaf (Holy Quran) beneath the crescent
                        drawRoundRect(
                            brush = standBrush,
                            topLeft = standTopLeft,
                            size = standSize,
                            cornerRadius = standCorner
                        )
                        drawPath(path = leftPage, brush = leftPageBrush)
                        drawPath(path = rightPage, brush = rightPageBrush)
                        drawPath(path = leftPage, color = GoldWarm, style = pageOutlineStroke)
                        drawPath(path = rightPage, color = GoldWarm, style = pageOutlineStroke)
                        drawLine(
                            color = GoldBronze,
                            start = spineStart,
                            end = spineEnd,
                            strokeWidth = spineWidth,
                            cap = StrokeCap.Round
                        )
                        for ((start, end) in mushafLinePairs) {
                            drawLine(
                                color = lineColor,
                                start = start,
                                end = end,
                                strokeWidth = lineWidth,
                                cap = StrokeCap.Round
                            )
                        }

                        // Silky diagonal golden light reflection sweep
                        if (shimmer in -0.35f..1.40f && glow > 0.05f) {
                            val sx = shimmer * (w + beamWidth * 2f) - beamWidth
                            drawContext.canvas.save()
                            drawContext.canvas.translate(sx, 0f)
                            drawRect(
                                brush = shimmerBrush,
                                topLeft = Offset(-beamWidth * 0.2f, 0f),
                                size = Size(beamWidth * 1.4f, h),
                                alpha = (glow * 0.86f).coerceIn(0f, 0.92f)
                            )
                            drawContext.canvas.restore()
                        }

                        // Double beveled golden circular frame drawn cleanly on top for crisp edges
                        drawCircle(
                            brush = outerRimBrush,
                            radius = r * 0.93f,
                            center = center,
                            style = outerRimStroke
                        )
                        drawCircle(
                            color = GoldBright.copy(alpha = 0.42f),
                            radius = r * 0.82f,
                            center = center,
                            style = innerRimStroke
                        )
                    }
                }
            }
    )
}

/**
 * Compact branded loading indicator using the animated Noor Al-Hijrain emblem for page loading states.
 */
@Composable
fun NoorBrandLoadingIndicator(
    label: String = "",
    config: BrandLogoConfig = BrandLogoConfig.default(),
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.testTag("noor_brand_loading_indicator"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NoorAnimatedLogo(
            config = config,
            emblemSize = size,
            showTitle = false
        )
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
