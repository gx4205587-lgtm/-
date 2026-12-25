package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

data class AudioNotificationSnapshot(
    val title: String,
    val subtitle: String,
    val isPlaying: Boolean,
    val isOffline: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val playbackSpeed: Float,
    val isLiveRadio: Boolean = false
)

/**
 * Foreground Media Playback Service providing true background Quran audio playback
 * and native lock-screen / notification-shade / Bluetooth transport controls via MediaSession.
 */
class QuranAudioService : Service() {

    companion object {
        const val CHANNEL_ID = "noor_audio_playback"
        const val NOTIFICATION_ID = 4102

        const val ACTION_UPDATE = "com.example.audio.UPDATE"
        const val ACTION_PLAY_PAUSE = "com.example.audio.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.audio.NEXT"
        const val ACTION_PREV = "com.example.audio.PREV"
        const val ACTION_STOP = "com.example.audio.STOP"

        @Volatile
        var currentSnapshot: AudioNotificationSnapshot? = null

        @Volatile
        var onTogglePlayPause: (() -> Unit)? = null

        @Volatile
        var onNextTrack: (() -> Unit)? = null

        @Volatile
        var onPrevTrack: (() -> Unit)? = null

        @Volatile
        var onSeekTo: ((Long) -> Unit)? = null

        @Volatile
        var onStopPlayback: (() -> Unit)? = null

        fun sync(context: Context, snapshot: AudioNotificationSnapshot) {
            currentSnapshot = snapshot
            val intent = Intent(context, QuranAudioService::class.java).apply { action = ACTION_UPDATE }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            currentSnapshot = null
            runCatching {
                context.stopService(Intent(context, QuranAudioService::class.java))
            }
        }
    }

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        mediaSession = MediaSession(this, "NoorAlQuranAudio").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() { onTogglePlayPause?.invoke() }
                override fun onPause() { onTogglePlayPause?.invoke() }
                override fun onSkipToNext() { onNextTrack?.invoke() }
                override fun onSkipToPrevious() { onPrevTrack?.invoke() }
                override fun onSeekTo(pos: Long) { onSeekTo?.invoke(pos) }
                override fun onStop() {
                    onStopPlayback?.invoke()
                    stopForegroundCompat()
                    stopSelf()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> onTogglePlayPause?.invoke()
            ACTION_NEXT -> onNextTrack?.invoke()
            ACTION_PREV -> onPrevTrack?.invoke()
            ACTION_STOP -> {
                onStopPlayback?.invoke()
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
        }
        val snap = currentSnapshot
        if (snap == null) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }
        updateMediaSession(snap)
        val notification = buildNotification(snap)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تشغيل التلاوات القرآنية",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "عناصر التحكم في مشغل القرآن على شاشة القفل والإشعارات"
                    setShowBadge(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun updateMediaSession(snap: AudioNotificationSnapshot) {
        val session = mediaSession ?: return
        val artistLabel = when {
            snap.isLiveRadio -> "${snap.subtitle} • LIVE"
            snap.isOffline -> "${snap.subtitle} • دون إنترنت"
            else -> snap.subtitle
        }
        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, snap.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, artistLabel)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, getString(R.string.app_name))
            .putLong(MediaMetadata.METADATA_KEY_DURATION, if (snap.isLiveRadio) -1L else snap.durationMs.coerceAtLeast(0L))
            .build()
        session.setMetadata(metadata)

        val stateCode = if (snap.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        var actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_STOP
        if (!snap.isLiveRadio) {
            actions = actions or PlaybackState.ACTION_SEEK_TO
        }

        val playbackState = PlaybackState.Builder()
            .setActions(actions)
            .setState(stateCode, if (snap.isLiveRadio) 0L else snap.positionMs.coerceAtLeast(0L), if (snap.isPlaying) snap.playbackSpeed else 0f)
            .build()
        session.setPlaybackState(playbackState)
    }

    private fun buildNotification(snap: AudioNotificationSnapshot): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevIntent = servicePendingIntent(1, ACTION_PREV)
        val playPauseIntent = servicePendingIntent(2, ACTION_PLAY_PAUSE)
        val nextIntent = servicePendingIntent(3, ACTION_NEXT)
        val stopIntent = servicePendingIntent(4, ACTION_STOP)

        val subText = when {
            snap.isLiveRadio -> "${snap.subtitle} • بث مباشر LIVE"
            snap.isOffline -> "${snap.subtitle} • دون إنترنت"
            else -> snap.subtitle
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(snap.title)
            .setContentText(subText)
            .setContentIntent(openAppIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(snap.isPlaying)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .addAction(android.R.drawable.ic_media_previous, "السابق", prevIntent)
            .addAction(
                if (snap.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (snap.isPlaying) "إيقاف مؤقت" else "تشغيل",
                playPauseIntent
            )
            .addAction(android.R.drawable.ic_media_next, "التالي", nextIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إغلاق", stopIntent)

        // Attach platform MediaStyle for lock-screen & shade media card without extra MediaX dependency
        val nativeBuilder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(snap.title)
            .setContentText(subText)
            .setContentIntent(openAppIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(snap.isPlaying)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_previous, "Prev", prevIntent).build())
            .addAction(
                Notification.Action.Builder(
                    if (snap.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                    if (snap.isPlaying) "Pause" else "Play",
                    playPauseIntent
                ).build()
            )
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_next, "Next", nextIntent).build())
            .addAction(Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopIntent).build())
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(mediaSession?.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) nativeBuilder.build() else builder.build()
    }

    private fun servicePendingIntent(reqCode: Int, action: String): PendingIntent =
        PendingIntent.getService(
            this,
            reqCode,
            Intent(this, QuranAudioService::class.java).apply { this.action = action },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }
}
