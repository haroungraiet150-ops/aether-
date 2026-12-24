package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.PlaybackState
import com.example.core.SystemTools
import com.example.data.EqPreset
import com.example.data.LauncherSettings
import com.example.data.Playlist
import com.example.data.Track
import com.example.data.TrackCatalog
import com.example.data.UiState
import com.example.data.VisualizerStyle
import com.example.ui.components.VisualizerCanvas
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.StatusGood
import com.example.viewmodel.AiMixResult

@Composable
fun MediaPlayerScreen(
    settings: LauncherSettings,
    playback: PlaybackState,
    offlineTrackIds: Set<String>,
    playlistsState: UiState<List<Playlist>>,
    aiState: UiState<AiMixResult>,
    onSelectTrack: (Track) -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onToggleOfflineTrack: (String) -> Unit,
    onImportLocalAudio: (Uri, String) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onUpdateEqBand: (Int, Int) -> Unit,
    onSetVisualizerStyle: (VisualizerStyle) -> Unit,
    onCreatePlaylist: (String, String, List<String>, Boolean) -> Unit,
    onTogglePlaylistOffline: (Playlist) -> Unit,
    onAddTrackToPlaylist: (Playlist, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRequestSmartPicks: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf("Player") }
    var showTimerMenu by remember { mutableStateOf(false) }

    val openAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val displayName = try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && nameIdx >= 0) cursor.getString(nameIdx) else null
                } ?: "Imported Audio.flac"
            } catch (_: Exception) {
                "Imported Audio.flac"
            }
            onImportLocalAudio(uri, displayName)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        ObsidianBase,
                        ObsidianBase
                    )
                )
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Hi-Fi Media Deck",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    "${playback.currentTrack.formatBadge} · ${playback.currentTrack.sampleRateLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = { openAudioLauncher.launch(arrayOf("audio/*")) },
                modifier = Modifier.testTag("import_audio_button")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = "Import local lossless audio", tint = Color.White)
            }
            Box {
                IconButton(
                    onClick = { showTimerMenu = true },
                    modifier = Modifier.testTag("sleep_timer_button")
                ) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = "Sleep timer",
                        tint = if (playback.sleepRemainingSec != null) MaterialTheme.colorScheme.primary else Color.White
                    )
                }
                DropdownMenu(
                    expanded = showTimerMenu,
                    onDismissRequest = { showTimerMenu = false }
                ) {
                    listOf(null to "Off", 5 to "5 min", 15 to "15 min", 30 to "30 min", 60 to "60 min").forEach { (mins, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                onSetSleepTimer(mins)
                                showTimerMenu = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Segmented Deck Tabs
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Player", "EQ", "Playlists", "Smart AI").forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab) },
                    modifier = Modifier.testTag("media_tab_${tab.lowercase().replace(" ", "_")}")
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        when (activeTab) {
            "Player" -> NowPlayingTab(
                playback = playback,
                visualizerStyle = VisualizerStyle.safeValueOf(settings.visualizerStyle),
                offlineSaved = offlineTrackIds.contains(playback.currentTrack.id),
                onTogglePlay = onTogglePlay,
                onSeek = onSeek,
                onNext = onNext,
                onPrevious = onPrevious,
                onToggleOffline = { onToggleOfflineTrack(playback.currentTrack.id) },
                onShare = {
                    val activeLyric = playback.currentTrack.lyrics
                        .lastOrNull { it.timestampMs <= playback.positionMs }?.text
                    SystemTools.shareTrack(context, playback.currentTrack, activeLyric)
                },
                onSelectTrack = onSelectTrack
            )
            "EQ" -> EqualizerTab(
                settings = settings,
                visualizerStyle = VisualizerStyle.safeValueOf(settings.visualizerStyle),
                levels = playback.visualizerLevels,
                onSelectPreset = onSelectEqPreset,
                onUpdateBand = onUpdateEqBand,
                onSelectVisualizer = onSetVisualizerStyle
            )
            "Playlists" -> PlaylistsTab(
                playlistsState = playlistsState,
                offlineTrackIds = offlineTrackIds,
                currentTrack = playback.currentTrack,
                onSelectTrack = { track ->
                    onSelectTrack(track)
                    activeTab = "Player"
                },
                onCreatePlaylist = onCreatePlaylist,
                onTogglePlaylistOffline = onTogglePlaylistOffline,
                onAddTrackToPlaylist = onAddTrackToPlaylist,
                onDeletePlaylist = onDeletePlaylist
            )
            "Smart AI" -> SmartPicksTab(
                aiState = aiState,
                currentTrack = playback.currentTrack,
                eqPreset = EqPreset.safeValueOf(settings.eqPreset).displayName,
                onRequest = onRequestSmartPicks,
                onSaveMixAsPlaylist = { title ->
                    val defaultTracks = TrackCatalog.bundledTracks.take(3).map { it.id }
                    onCreatePlaylist(title, "AI Pick", defaultTracks, false)
                }
            )
        }
    }
}

@Composable
private fun NowPlayingTab(
    playback: PlaybackState,
    visualizerStyle: VisualizerStyle,
    offlineSaved: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleOffline: () -> Unit,
    onShare: () -> Unit,
    onSelectTrack: (Track) -> Unit
) {
    val track = playback.currentTrack
    val previewArt = if (LocalInspectionMode.current) painterResource(track.artRes) else null
    val activeLyricIndex = remember(track.id, playback.positionMs) {
        val idx = track.lyrics.indexOfLast { it.timestampMs <= playback.positionMs }
        if (idx >= 0) idx else 0
    }
    val lyricsListState = rememberLazyListState()

    LaunchedEffect(activeLyricIndex, track.id) {
        lyricsListState.animateScrollToItem((activeLyricIndex - 1).coerceAtLeast(0))
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, GlassStroke, RoundedCornerShape(22.dp))
                ) {
                    AsyncImage(
                        model = track.artRes,
                        contentDescription = "${track.title} album art",
                        placeholder = previewArt,
                        error = previewArt,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(track.artist, style = MaterialTheme.typography.titleMedium, color = InkSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                track.formatBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (playback.sleepRemainingSec != null) {
                            val m = playback.sleepRemainingSec / 60
                            val s = playback.sleepRemainingSec % 60
                            Surface(
                                color = StatusGood.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    "Sleep %d:%02d".format(m, s),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusGood,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Synced Visualizer
        item {
            VisualizerCanvas(
                levels = playback.visualizerLevels,
                style = visualizerStyle,
                primaryColor = MaterialTheme.colorScheme.primary,
                secondaryColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            )
        }

        // Scrubber & Transport Controls
        item {
            Column {
                val frac = if (playback.durationMs > 0L) {
                    (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Slider(
                    value = frac,
                    onValueChange = { onSeek((it * playback.durationMs).toLong()) }
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(SystemTools.formatDuration(playback.positionMs), style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    Text(SystemTools.formatDuration(playback.durationMs), style = MaterialTheme.typography.labelSmall, color = InkMuted)
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = onToggleOffline) {
                        Icon(
                            if (offlineSaved) Icons.Rounded.CloudDone else Icons.Rounded.DownloadForOffline,
                            contentDescription = if (offlineSaved) "Saved offline" else "Save offline",
                            tint = if (offlineSaved) StatusGood else InkSecondary
                        )
                    }
                    IconButton(onClick = onPrevious) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(onClick = onTogglePlay)
                            .testTag("media_play_pause_button")
                    ) {
                        Icon(
                            if (playback.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playback.playing) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    IconButton(onClick = onShare, modifier = Modifier.testTag("share_track_button")) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share track", tint = InkSecondary)
                    }
                }
            }
        }

        // Real-Time Scrolling Synced Lyrics Card
        item {
            Surface(
                color = ObsidianSurfaceHigh.copy(alpha = 0.72f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .border(1.dp, GlassStroke, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "Synced Lyrics · Tap any line to seek",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(
                        state = lyricsListState,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(track.lyrics) { index, line ->
                            val isActive = index == activeLyricIndex
                            Text(
                                text = line.text,
                                style = if (isActive) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                else MaterialTheme.typography.bodyLarge,
                                color = if (isActive) Color.White else InkMuted,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSeek(line.timestampMs) }
                                    .padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick Up Next selector
        item {
            Text(
                "Studio Lossless Queue",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        itemsIndexed(TrackCatalog.bundledTracks, key = { _, t -> t.id }) { _, item ->
            val selected = item.id == track.id
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else ObsidianSurfaceHigh.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else GlassStroke, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectTrack(item) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("${item.artist} · ${item.sampleRateLabel}", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    }
                    Text(item.formatBadge, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
    }
}
