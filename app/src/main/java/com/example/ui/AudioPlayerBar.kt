package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.QuranAudioDownloadManager
import com.example.model.AudioRepeatMode
import com.example.model.AudioUrlResolver

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioPlayerBar(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    onOpenAudioLibrary: () -> Unit = {}
) {
    val state by viewModel.audioState.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val strings = appStrings()
    var showSheet by remember { mutableStateOf(false) }

    AnimatedVisibility(visible = state.isVisible, modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                .clickable { showSheet = true }
                .testTag("audio_mini_player")
        ) {
            Column {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.GraphicEq, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val modeTag = when {
                            state.isLiveRadio -> if (strings.isArabic) " • بث مباشر LIVE" else " • LIVE"
                            state.isOfflineRadioPlaylist -> if (strings.isArabic) " • إذاعة محلية" else " • Offline Radio"
                            state.isPlayingOffline -> if (strings.isArabic) " • دون إنترنت" else " • Offline"
                            else -> ""
                        }
                        val ayahTag = if (state.radioAyahInfo.isNotBlank()) " (${state.radioAyahInfo})" else ""
                        Text(
                            text = state.errorMessage ?: "${state.subtitle}$ayahTag$modeTag",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (state.errorMessage != null) {
                        IconButton(
                            onClick = { viewModel.audioController.retryLastPlayback() },
                            modifier = Modifier.testTag("audio_mini_retry_btn")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Retry", tint = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        IconButton(onClick = { viewModel.audioController.togglePlayPause() }) {
                            Icon(if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = { viewModel.audioController.dismiss() }) {
                        Icon(Icons.Filled.Close, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                if (!state.isLiveRadio && state.durationMs > 0) {
                    LinearProgressIndicator(
                        progress = { (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(3.dp)
                    )
                }
            }
        }
    }

    if (showSheet) {
        val reciters = viewModel.allReciters()
        val key = QuranAudioDownloadManager.buildKey(state.reciterEdition, state.surahNumber)
        val isDownloaded = downloadState.completedKeys.contains(key)
        val task = downloadState.tasks[key]
        val isDownloading = downloadState.activeKey == key

        ModalBottomSheet(onDismissRequest = { showSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(state.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        val sheetSubtitle = if (state.isLiveRadio) {
                            if (strings.isArabic) "بث مباشر • LIVE" else "LIVE Radio Stream"
                        } else {
                            "${state.subtitle} • ${state.riwayah}" +
                                if (state.isPlayingOffline) (if (strings.isArabic) " • محلي" else " • Offline") else (if (strings.isArabic) " • بث مباشر" else " • Streaming")
                        }
                        Text(
                            text = sheetSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.isLiveRadio) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            fontWeight = if (state.isLiveRadio) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            showSheet = false
                            onOpenAudioLibrary()
                        },
                        modifier = Modifier.testTag("open_audio_library_from_sheet")
                    ) {
                        Icon(Icons.Filled.LibraryMusic, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (strings.isArabic) "المكتبة" else "Library", style = MaterialTheme.typography.labelSmall)
                    }
                }

                // Seek bar (hidden for live radio streams)
                if (!state.isLiveRadio && state.durationMs > 0) {
                    Slider(
                        value = state.positionMs.toFloat().coerceIn(0f, state.durationMs.toFloat()),
                        onValueChange = { viewModel.audioController.seekTo(it.toInt()) },
                        valueRange = 0f..state.durationMs.toFloat()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatTime(state.positionMs), style = MaterialTheme.typography.labelSmall)
                        Text(formatTime(state.durationMs), style = MaterialTheme.typography.labelSmall)
                    }
                } else if (state.isLiveRadio) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (state.liveStreamTimedOut) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Filled.GraphicEq, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = state.errorMessage ?: (if (strings.isArabic) "بث مباشر على مدار الساعة • LIVE" else "24/7 Live Broadcast • LIVE"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            if (state.liveStreamTimedOut || state.errorMessage != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { viewModel.audioController.retryLastPlayback() },
                                        modifier = Modifier.testTag("player_retry_btn")
                                    ) {
                                        Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (strings.isArabic) "إعادة المحاولة" else "Retry")
                                    }
                                    if (state.liveStreamTimedOut) {
                                        Button(
                                            onClick = { viewModel.audioController.switchToOfflineRadio() },
                                            modifier = Modifier.testTag("player_switch_offline_btn")
                                        ) {
                                            Icon(Icons.Filled.OfflinePin, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (strings.isArabic) "المحطات المحلية" else "Offline Radio")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Volume Control Slider
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    Slider(
                        value = state.volume,
                        onValueChange = { viewModel.audioController.setVolume(it) },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f).testTag("player_volume_slider")
                    )
                    Text("${(state.volume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                }

                // Transport Controls Row: Repeat, Prev, Play/Pause, Next, Download
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.audioController.cycleRepeatMode() }) {
                        Icon(
                            when (state.repeatMode) {
                                AudioRepeatMode.REPEAT_AYAH -> Icons.Filled.RepeatOne
                                else -> Icons.Filled.Repeat
                            },
                            contentDescription = "Repeat",
                            tint = if (state.repeatMode == AudioRepeatMode.NONE) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { viewModel.audioController.playPrevious() }) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(28.dp))
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(62.dp).clickable { viewModel.audioController.togglePlayPause() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.audioController.playNext() }) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next", modifier = Modifier.size(28.dp))
                    }
                    if (!state.isLiveRadio) {
                        IconButton(
                            onClick = {
                                when {
                                    isDownloading -> viewModel.audioController.downloadManager.pauseDownload(key)
                                    isDownloaded -> Unit
                                    task != null -> viewModel.audioController.downloadManager.resumeDownload(key)
                                    else -> viewModel.audioController.downloadSurahOffline(state.reciterEdition, state.surahNumber, state.sourceUrlTemplate)
                                }
                            }
                        ) {
                            when {
                                isDownloading -> CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                isDownloaded -> Icon(Icons.Filled.CheckCircle, strings.downloadedOffline, tint = MaterialTheme.colorScheme.primary)
                                else -> Icon(Icons.Filled.Download, strings.downloadOffline, tint = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }

                if (!state.isLiveRadio) {
                    Text(
                        text = when (state.repeatMode) {
                            AudioRepeatMode.NONE -> strings.repeatOff
                            AudioRepeatMode.REPEAT_AYAH -> strings.repeatAyah
                            AudioRepeatMode.REPEAT_SURAH -> strings.repeatSurah
                            AudioRepeatMode.REPEAT_QUEUE -> if (strings.isArabic) "تكرار القائمة" else "Repeat Queue"
                        } + if (isDownloaded) " • ${strings.downloadedOffline}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Speed chips (0.5x..2.0x)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Speed, null, modifier = Modifier.size(18.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)) { spd ->
                                FilterChip(
                                    selected = state.playbackSpeed == spd,
                                    onClick = { viewModel.audioController.setPlaybackSpeed(spd) },
                                    label = { Text("${spd}x", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                // Sleep timer chips
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Bedtime, null, modifier = Modifier.size(18.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(0, 10, 15, 30, 60)) { min ->
                            FilterChip(
                                selected = state.sleepTimerMinutesLeft == min,
                                onClick = { viewModel.audioController.setSleepTimer(min) },
                                label = { Text(if (min == 0) strings.timerOff else "$min ${strings.minutesUnit}", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                // Active Queue List
                if (state.queue.size > 1) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (strings.isArabic) "قائمة التشغيل (${state.queue.size})" else "Queue (${state.queue.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = { viewModel.audioController.clearQueue() },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("clear_queue_btn")
                        ) {
                            Text(if (strings.isArabic) "مسح القائمة" else "Clear", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    state.queue.forEachIndexed { idx, q ->
                        val isCurrent = idx == state.queueIndex
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth().clickable { viewModel.audioController.playQueueIndex(idx) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(if (strings.isArabic) q.surahTitleAr else q.surahTitleEn, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal)
                                    Text(if (strings.isArabic) q.reciterNameAr else q.reciterNameEn, style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { viewModel.audioController.removeFromQueue(idx) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // Downloaded Files Quick Summary
                if (downloadState.downloadedFiles.isNotEmpty()) {
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.OfflinePin, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (strings.isArabic) {
                                "الملفات المحملة (${downloadState.downloadedFiles.size}) • ${AudioUrlResolver.formatBytes(downloadState.totalStorageBytes)}"
                            } else {
                                "Downloaded (${downloadState.downloadedFiles.size}) • ${AudioUrlResolver.formatBytes(downloadState.totalStorageBytes)}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    downloadState.downloadedFiles.take(5).forEach { file ->
                        val rOpt = reciters.firstOrNull { it.id == file.reciterEdition }
                        val reciterName = rOpt?.let { if (strings.isArabic) it.nameAr else it.nameEn } ?: file.reciterEdition
                        val surahLabel = if (strings.isArabic) "سورة رقم ${file.surahNumber}" else "Surah ${file.surahNumber}"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.audioController.playSurah(
                                        file.surahNumber, surahLabel, file.reciterEdition, reciterName,
                                        riwayah = rOpt?.riwayah ?: "حفص عن عاصم",
                                        customSourceUrl = rOpt?.sourceUrl.orEmpty()
                                    )
                                }
                                .testTag("downloaded_file_${file.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(surahLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("$reciterName • ${AudioUrlResolver.formatBytes(file.sizeBytes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(
                                    onClick = { viewModel.audioController.deleteDownloadedFile(file.key) },
                                    modifier = Modifier.testTag("delete_download_${file.key}")
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

private fun formatTime(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%02d:%02d".format(min, sec)
}
