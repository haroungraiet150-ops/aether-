package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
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
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.StatusBad
import com.example.ui.theme.StatusGood
import com.example.viewmodel.AiMixResult
import kotlin.math.roundToInt

private val EQ_LABELS = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")

@Composable
fun EqualizerTab(
    settings: LauncherSettings,
    visualizerStyle: VisualizerStyle,
    levels: List<Float>,
    onSelectPreset: (EqPreset) -> Unit,
    onUpdateBand: (Int, Int) -> Unit,
    onSelectVisualizer: (VisualizerStyle) -> Unit
) {
    val activePreset = EqPreset.safeValueOf(settings.eqPreset)
    val bands = if (settings.eqBands.size == 5) settings.eqBands.map { it.toInt() } else listOf(0, 0, 0, 0, 0)

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Surface(
            color = ObsidianSurfaceHigh.copy(alpha = 0.78f),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, GlassStroke, RoundedCornerShape(22.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Live Audio Visualizer", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(10.dp))
                VisualizerCanvas(
                    levels = levels,
                    style = visualizerStyle,
                    primaryColor = MaterialTheme.colorScheme.primary,
                    secondaryColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VisualizerStyle.entries.forEach { style ->
                        FilterChip(
                            selected = style == visualizerStyle,
                            onClick = { onSelectVisualizer(style) },
                            label = { Text(style.displayName) }
                        )
                    }
                }
            }
        }

        Surface(
            color = ObsidianSurfaceHigh.copy(alpha = 0.78f),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, GlassStroke, RoundedCornerShape(22.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("5-Band Parametric Equalizer", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text("Adjusts live DSP output & Android AudioFX hardware EQ.", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                Spacer(Modifier.height(12.dp))
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EqPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = preset == activePreset,
                            onClick = { if (preset != EqPreset.CUSTOM) onSelectPreset(preset) },
                            label = { Text(preset.displayName, maxLines = 1) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                EQ_LABELS.forEachIndexed { idx, freqLabel ->
                    val gain = bands[idx]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(freqLabel, style = MaterialTheme.typography.labelMedium, color = InkSecondary, modifier = Modifier.width(62.dp))
                        Slider(
                            value = gain.toFloat(),
                            onValueChange = { onUpdateBand(idx, it.roundToInt()) },
                            valueRange = -12f..12f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (gain > 0) "+${gain}dB" else "${gain}dB",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(46.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun PlaylistsTab(
    playlistsState: UiState<List<Playlist>>,
    offlineTrackIds: Set<String>,
    currentTrack: Track,
    onSelectTrack: (Track) -> Unit,
    onCreatePlaylist: (String, String, List<String>, Boolean) -> Unit,
    onTogglePlaylistOffline: (Playlist) -> Unit,
    onAddTrackToPlaylist: (Playlist, String) -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    var moodInput by remember { mutableStateOf("") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = ObsidianSurfaceHigh.copy(alpha = 0.78f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassStroke, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Create Cloud Playlist", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            placeholder = { Text("Playlist name", color = InkMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = GlassStroke,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("playlist_name_input")
                        )
                        OutlinedTextField(
                            value = moodInput,
                            onValueChange = { moodInput = it },
                            placeholder = { Text("Mood", color = InkMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = GlassStroke,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (nameInput.isNotBlank()) {
                                onCreatePlaylist(nameInput, moodInput, listOf(currentTrack.id), true)
                                nameInput = ""
                                moodInput = ""
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("create_playlist_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save & Pin Offline")
                    }
                }
            }
        }

        item {
            Text(
                "Offline Cached Tracks (${offlineTrackIds.size})",
                style = MaterialTheme.typography.labelMedium,
                color = StatusGood
            )
        }

        when (playlistsState) {
            is UiState.Loading -> item {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                Text(playlistsState.message, color = StatusBad, style = MaterialTheme.typography.bodyMedium)
            }
            is UiState.Success -> {
                if (playlistsState.data.isEmpty()) {
                    item {
                        Text(
                            "No cloud playlists yet. Create one above to sync across your devices.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                    }
                } else {
                    items(playlistsState.data, key = { it.id }) { pl ->
                        Surface(
                            color = ObsidianSurfaceHigh.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, GlassStroke, RoundedCornerShape(18.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text(
                                            "${pl.mood.ifBlank { "Mix" }} · ${pl.trackIds.size} tracks",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSecondary
                                        )
                                    }
                                    IconButton(onClick = { onAddTrackToPlaylist(pl, currentTrack.id) }) {
                                        Icon(Icons.Rounded.PlaylistAdd, contentDescription = "Add current track", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onTogglePlaylistOffline(pl) }) {
                                        Icon(
                                            if (pl.offline) Icons.Rounded.CloudDone else Icons.Rounded.DownloadForOffline,
                                            contentDescription = "Toggle offline download",
                                            tint = if (pl.offline) StatusGood else InkSecondary
                                        )
                                    }
                                    IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = StatusBad)
                                    }
                                }
                                if (pl.trackIds.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        pl.trackIds.take(3).forEach { tid ->
                                            val t = TrackCatalog.findById(tid)
                                            if (t != null) {
                                                TextButton(onClick = { onSelectTrack(t) }) {
                                                    Text(t.title, style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            UiState.Idle -> {}
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun SmartPicksTab(
    aiState: UiState<AiMixResult>,
    currentTrack: Track,
    eqPreset: String,
    onRequest: (String) -> Unit,
    onSaveMixAsPlaylist: (String) -> Unit
) {
    var promptText by remember { mutableStateOf("") }
    val moodChips = listOf("Late-night focus", "Warm analog chill", "Morning energy", "Audiophile acoustic")

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = ObsidianSurfaceHigh.copy(alpha = 0.8f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassStroke, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Smart Recommendations", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Tailored to \"${currentTrack.title}\" and your $eqPreset EQ curve.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        placeholder = { Text("Describe your vibe or listening setup…", color = InkMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = GlassStroke,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_ai_prompt_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        moodChips.take(2).forEach { chip ->
                            FilterChip(
                                selected = promptText == chip,
                                onClick = { promptText = chip },
                                label = { Text(chip, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        moodChips.drop(2).forEach { chip ->
                            FilterChip(
                                selected = promptText == chip,
                                onClick = { promptText = chip },
                                label = { Text(chip, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onRequest(promptText) },
                        enabled = aiState !is UiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_ai_generate_button")
                    ) {
                        if (aiState is UiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Curating Hi-Fi Picks…")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Smart Picks")
                        }
                    }
                }
            }
        }

        when (aiState) {
            is UiState.Success -> {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            aiState.data.playlistTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onSaveMixAsPlaylist(aiState.data.playlistTitle) }) {
                            Text("Save Mix")
                        }
                    }
                }
                items(aiState.data.recommendations) { rec ->
                    Surface(
                        color = ObsidianSurfaceHigh.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GlassStroke, RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(rec.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text("${rec.artist} · ${rec.moodTag} · ${rec.bpm} BPM", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        rec.formatNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(rec.reason, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                        }
                    }
                }
            }
            is UiState.Error -> item {
                Surface(
                    color = StatusBad.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        aiState.message,
                        color = StatusBad,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            UiState.Idle -> item {
                Text(
                    "Choose a mood above to curate lossless track recommendations powered by your active EQ profile.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
            }
            UiState.Loading -> {}
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
