package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.example.model.AdhanVoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class AdhanTestResult(
    val success: Boolean,
    val isWarningOnly: Boolean = false,
    val voiceId: String,
    val voiceLabelAr: String,
    val voiceLabelEn: String,
    val fileName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val streamVolume: Int,
    val streamMaxVolume: Int,
    val messageAr: String,
    val messageEn: String,
    val errorDetail: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

data class AdhanPlayerState(
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val activeVoiceId: String? = null,
    val isFullPlayback: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val volumeFraction: Float = 1.0f,
    val lastError: String? = null,
    val lastTestResult: AdhanTestResult? = null
)

/**
 * Standalone, offline-first Adhan audio engine using Android MediaPlayer with proper
 * AudioAttributes (USAGE_ALARM / USAGE_MEDIA), AudioFocus handling, numeric resource URIs,
 * live progress tracking, volume scaling within system limits, and real diagnostic testing.
 */
object AdhanAudioPlayer {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private var audioManagerRef: AudioManager? = null
    private var progressRunnable: Runnable? = null

    private val _state = MutableStateFlow(AdhanPlayerState())
    val state: StateFlow<AdhanPlayerState> = _state.asStateFlow()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                stop()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                val duck = (_state.value.volumeFraction * 0.35f).coerceIn(0f, 1f)
                runCatching { mediaPlayer?.setVolume(duck, duck) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                val v = _state.value.volumeFraction.coerceIn(0f, 1f)
                runCatching { mediaPlayer?.setVolume(v, v) }
            }
        }
    }

    fun resolveRawResId(context: Context, rawResName: String): Int {
        if (rawResName.isBlank()) return 0
        return context.resources.getIdentifier(rawResName, "raw", context.packageName)
    }

    /**
     * Returns the numeric `android.resource://<pkg>/<resId>` URI — most reliable across Android 8–16
     * OEMs (Samsung OneUI, Xiaomi MIUI, Pixel) for NotificationChannel sounds and MediaPlayer.
     */
    fun rawNumericUriFor(context: Context, rawResName: String): Uri? {
        val resId = resolveRawResId(context, rawResName)
        if (resId == 0) return null
        return Uri.parse("android.resource://${context.packageName}/$resId")
    }

    fun inspectStreamVolume(context: Context, useAlarmStream: Boolean): Pair<Int, Int> {
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val stream = if (useAlarmStream) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC
            am.getStreamVolume(stream) to am.getStreamMaxVolume(stream).coerceAtLeast(1)
        }.getOrDefault(1 to 1)
    }

    fun verifyAssetLoadable(context: Context, rawResName: String): Pair<Boolean, Long> {
        val resId = resolveRawResId(context, rawResName)
        if (resId == 0) return false to 0L
        return runCatching {
            val size = context.resources.openRawResourceFd(resId)?.use { it.length } ?: 0L
            val header = context.resources.openRawResource(resId).use { input ->
                val buf = ByteArray(16)
                val n = input.read(buf)
                if (n > 0) buf.copyOf(n) else ByteArray(0)
            }
            val validHeader = PrayerDiagnostics.hasValidAudioHeader(header)
            val totalSize = if (size > 0L) size else header.size.toLong()
            (validHeader && totalSize > 256L) to totalSize
        }.getOrDefault(false to 0L)
    }

    fun countLoadableAssets(context: Context, includeFullRecordings: Boolean = false): Pair<Int, Int> {
        val names = mutableListOf<String>()
        AdhanVoice.builtInVoices.forEach { v ->
            names += v.rawResName
            if (includeFullRecordings && v.fullRawResName != v.rawResName && v.fullRawResName.isNotBlank()) {
                names += v.fullRawResName
            }
        }
        val unique = names.distinct()
        val ok = unique.count { verifyAssetLoadable(context, it).first }
        return ok to unique.size
    }

    fun setVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _state.value = _state.value.copy(volumeFraction = clamped)
        runCatching { mediaPlayer?.setVolume(clamped, clamped) }
    }

    fun play(
        context: Context,
        voice: AdhanVoice,
        useFullRecording: Boolean = false,
        useAlarmStream: Boolean = true,
        customSoundUri: String = "",
        volumeFraction: Float = _state.value.volumeFraction,
        onComplete: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        stopInternal(clearTestResult = false)
        val appCtx = context.applicationContext
        val clampedVol = volumeFraction.coerceIn(0f, 1f)
        val targetResName = if (useFullRecording && voice.fullRawResName.isNotBlank()) {
            voice.fullRawResName
        } else {
            voice.rawResName
        }

        val resolvedUri: Uri? = when {
            voice == AdhanVoice.CUSTOM && customSoundUri.isNotBlank() -> Uri.parse(customSoundUri)
            targetResName.isNotBlank() -> rawNumericUriFor(appCtx, targetResName)
            else -> rawNumericUriFor(appCtx, AdhanVoice.MAKKAH.rawResName)
        }

        if (resolvedUri == null) {
            val msg = "Audio resource missing for ${voice.id} ($targetResName)"
            PrayerDiagnostics.recordError(appCtx, msg)
            _state.value = _state.value.copy(isPlaying = false, isLoading = false, lastError = msg)
            onError(msg)
            return
        }

        _state.value = _state.value.copy(
            isPlaying = false,
            isLoading = true,
            activeVoiceId = voice.id,
            isFullPlayback = useFullRecording,
            positionMs = 0,
            durationMs = 0,
            volumeFraction = clampedVol,
            lastError = null
        )

        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManagerRef = am
        val attrs = AudioAttributes.Builder()
            .setUsage(if (useAlarmStream) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        requestAudioFocus(am, attrs)

        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(attrs)
                if (voice != AdhanVoice.CUSTOM) {
                    val resId = resolveRawResId(appCtx, targetResName)
                    val afd = appCtx.resources.openRawResourceFd(resId)
                        ?: throw IllegalStateException("openRawResourceFd returned null for $targetResName")
                    afd.use {
                        setDataSource(it.fileDescriptor, it.startOffset, it.length)
                    }
                } else {
                    setDataSource(appCtx, resolvedUri)
                }
                setVolume(clampedVol, clampedVol)
                setOnCompletionListener {
                    stopInternal(clearTestResult = false)
                    onComplete()
                }
                setOnErrorListener { _, what, extra ->
                    val err = "MediaPlayer error (what=$what, extra=$extra)"
                    PrayerDiagnostics.recordError(appCtx, "Adhan playback failed: $err")
                    stopInternal(clearTestResult = false)
                    _state.value = _state.value.copy(lastError = err)
                    onError(err)
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            _state.value = _state.value.copy(
                isPlaying = true,
                isLoading = false,
                activeVoiceId = voice.id,
                isFullPlayback = useFullRecording,
                positionMs = 0,
                durationMs = mp.duration.coerceAtLeast(0),
                lastError = null
            )
            startProgressTicker()
        }.onFailure { err ->
            val msg = err.localizedMessage ?: err.javaClass.simpleName
            PrayerDiagnostics.recordError(appCtx, "Adhan play($targetResName) failed: $msg")
            stopInternal(clearTestResult = false)
            _state.value = _state.value.copy(lastError = msg)
            onError(msg)
        }
    }

    /**
     * Runs a real end-to-end audio playback test of the selected Adhan asset and produces
     * a truthful Pass / Warning / Fail report including file integrity, size, duration,
     * system stream volume, and any playback error code.
     */
    fun testSound(
        context: Context,
        voice: AdhanVoice,
        useFullRecording: Boolean,
        useAlarmStream: Boolean,
        customSoundUri: String,
        isArabic: Boolean,
        onResult: (AdhanTestResult) -> Unit = {}
    ) {
        val appCtx = context.applicationContext
        val targetResName = if (voice == AdhanVoice.CUSTOM) {
            customSoundUri.takeLast(32).ifBlank { "custom_file" }
        } else if (useFullRecording && voice.fullRawResName.isNotBlank()) {
            voice.fullRawResName
        } else {
            voice.rawResName
        }

        val (vol, maxVol) = inspectStreamVolume(appCtx, useAlarmStream)
        val (loadable, sizeBytes) = if (voice == AdhanVoice.CUSTOM) {
            verifyCustomUriLoadable(appCtx, customSoundUri)
        } else {
            verifyAssetLoadable(appCtx, targetResName)
        }

        if (!loadable) {
            val result = AdhanTestResult(
                success = false,
                voiceId = voice.id,
                voiceLabelAr = voice.nameAr,
                voiceLabelEn = voice.nameEn,
                fileName = if (voice == AdhanVoice.CUSTOM) targetResName else "$targetResName.mp3",
                sizeBytes = sizeBytes,
                durationMs = 0L,
                streamVolume = vol,
                streamMaxVolume = maxVol,
                messageAr = "فشل تحميل ملف الصوت: الملف غير موجود أو تالف",
                messageEn = "Audio load failed: file missing or corrupted",
                errorDetail = "Resource '$targetResName' could not be validated"
            )
            PrayerDiagnostics.recordError(appCtx, result.errorDetail)
            _state.value = _state.value.copy(lastTestResult = result, lastError = result.errorDetail)
            onResult(result)
            return
        }

        play(
            context = appCtx,
            voice = voice,
            useFullRecording = useFullRecording,
            useAlarmStream = useAlarmStream,
            customSoundUri = customSoundUri,
            onError = { err ->
                val result = AdhanTestResult(
                    success = false,
                    voiceId = voice.id,
                    voiceLabelAr = voice.nameAr,
                    voiceLabelEn = voice.nameEn,
                    fileName = if (voice == AdhanVoice.CUSTOM) targetResName else "$targetResName.mp3",
                    sizeBytes = sizeBytes,
                    durationMs = 0L,
                    streamVolume = vol,
                    streamMaxVolume = maxVol,
                    messageAr = "فشل تشغيل صوت الأذان: $err",
                    messageEn = "Adhan playback failed: $err",
                    errorDetail = err
                )
                _state.value = _state.value.copy(lastTestResult = result)
                onResult(result)
            }
        )

        val current = _state.value
        if (current.isPlaying) {
            val durMs = current.durationMs.toLong()
            val sec = "%.1f".format(Locale.US, durMs / 1000.0)
            val kb = "%.1f".format(Locale.US, sizeBytes / 1024.0)
            val streamMuted = vol == 0
            val streamNameAr = if (useAlarmStream) "صوت المنبّه" else "صوت الوسائط"
            val streamNameEn = if (useAlarmStream) "Alarm stream" else "Media stream"
            val result = AdhanTestResult(
                success = !streamMuted,
                isWarningOnly = streamMuted,
                voiceId = voice.id,
                voiceLabelAr = voice.nameAr,
                voiceLabelEn = voice.nameEn,
                fileName = if (voice == AdhanVoice.CUSTOM) targetResName else "$targetResName.mp3",
                sizeBytes = sizeBytes,
                durationMs = durMs,
                streamVolume = vol,
                streamMaxVolume = maxVol,
                messageAr = if (streamMuted) {
                    "تم تشغيل الملف ($sec ث • $kb KB) لكن مستوى $streamNameAr مكتوم (0/$maxVol)! ارفع الصوت من أزرار الهاتف."
                } else {
                    "يعمل بنجاح • ${sec} ث • $kb KB • $streamNameAr ($vol/$maxVol)"
                },
                messageEn = if (streamMuted) {
                    "File playing (${sec}s • $kb KB) but $streamNameEn is muted (0/$maxVol)! Raise device volume."
                } else {
                    "Playing cleanly • ${sec}s • $kb KB • $streamNameEn ($vol/$maxVol)"
                },
                errorDetail = if (streamMuted) "$streamNameEn volume is 0/$maxVol" else ""
            )
            _state.value = _state.value.copy(lastTestResult = result)
            onResult(result)
        }
    }

    /**
     * Plays a custom local audio URI when an alarm fires (retaining a strong reference),
     * automatically falling back to the built-in real Adhan MP3 if the custom file fails.
     */
    fun playCustomUriOnAlarm(
        context: Context,
        customSoundUri: String,
        prayerKey: String,
        useAlarmStream: Boolean
    ) {
        val fallbackVoice = if (prayerKey == "fajr") AdhanVoice.FAJR_SPECIAL else AdhanVoice.MAKKAH
        if (customSoundUri.isBlank()) {
            play(context, fallbackVoice, useFullRecording = false, useAlarmStream = useAlarmStream)
            return
        }
        play(
            context = context,
            voice = AdhanVoice.CUSTOM,
            useFullRecording = false,
            useAlarmStream = useAlarmStream,
            customSoundUri = customSoundUri,
            onError = { err ->
                PrayerDiagnostics.recordError(context, "Custom alarm audio failed ($err), using built-in fallback")
                play(context, fallbackVoice, useFullRecording = false, useAlarmStream = useAlarmStream)
            }
        )
    }

    fun verifyCustomUriLoadable(context: Context, uriString: String): Pair<Boolean, Long> {
        if (uriString.isBlank()) return false to 0L
        return runCatching {
            val uri = Uri.parse(uriString)
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                val len = afd.length.coerceAtLeast(0L)
                true to len
            } ?: (false to 0L)
        }.getOrDefault(false to 0L)
    }

    fun stop() {
        stopInternal(clearTestResult = false)
    }

    private fun stopInternal(clearTestResult: Boolean) {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
        abandonAudioFocus()
        val prev = _state.value
        _state.value = prev.copy(
            isPlaying = false,
            isLoading = false,
            positionMs = 0,
            lastTestResult = if (clearTestResult) null else prev.lastTestResult
        )
    }

    private fun startProgressTicker() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = object : Runnable {
            override fun run() {
                val mp = mediaPlayer ?: return
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                if (playing) {
                    val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                    val dur = runCatching { mp.duration }.getOrDefault(_state.value.durationMs)
                    _state.value = _state.value.copy(positionMs = pos, durationMs = dur)
                    mainHandler.postDelayed(this, 250L)
                }
            }
        }
        progressRunnable = r
        mainHandler.postDelayed(r, 250L)
    }

    private fun requestAudioFocus(am: AudioManager, attrs: AudioAttributes) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_ALARM,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManagerRef ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusChangeListener)
            }
        }
    }
}
