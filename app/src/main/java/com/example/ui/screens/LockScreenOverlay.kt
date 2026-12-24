package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.PlaybackState
import com.example.data.NotificationItem
import com.example.data.SystemTelemetry
import com.example.data.VisualizerStyle
import com.example.ui.components.VisualizerCanvas
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusGood
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LockScreenOverlay(
    playback: PlaybackState,
    notifications: List<NotificationItem>,
    telemetry: SystemTelemetry,
    ambientDisplayEnabled: Boolean,
    showTicker: Boolean,
    visualizerStyle: VisualizerStyle,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSendReply: (String, String) -> Unit,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onUnlock)
    var aodMode by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var expandedNotifId by remember { mutableStateOf<String?>(null) }
    var replyDraft by remember { mutableStateOf("") }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val timeText = remember(nowMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
    }
    val previewWallpaper = if (LocalInspectionMode.current) painterResource(R.drawable.img_wallpaper_aurora) else null
    val previewArt = if (LocalInspectionMode.current) painterResource(playback.currentTrack.artRes) else null
    val activeNotifications = notifications.filterNot { it.dismissed }.take(2)

    Box(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(0, dragOffset.coerceAtMost(0f).roundToInt()) }
            .background(if (aodMode) Color.Black else ObsidianVoid)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragOffset < -160f) onUnlock()
                        dragOffset = 0f
                    },
                    onDragCancel = { dragOffset = 0f },
                    onVerticalDrag = { _, delta ->
                        dragOffset = (dragOffset + delta).coerceIn(-360f, 0f)
                    }
                )
            }
    ) {
        if (!aodMode) {
            AsyncImage(
                model = R.drawable.img_wallpaper_aurora,
                contentDescription = null,
                placeholder = previewWallpaper,
                error = previewWallpaper,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.55f),
                                Color.Black.copy(alpha = 0.38f),
                                Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
        ) {
            // Top controls row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = if (aodMode) InkMuted else StatusGood,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (aodMode) InkMuted else Color.White
                    )
                }
                if (ambientDisplayEnabled) {
                    TextButton(
                        onClick = { aodMode = !aodMode },
                        modifier = Modifier.testTag("toggle_aod_button")
                    ) {
                        Icon(
                            if (aodMode) Icons.Rounded.WbSunny else Icons.Rounded.NightlightRound,
                            contentDescription = null,
                            tint = if (aodMode) InkSecondary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (aodMode) "Wake Screen" else "Ambient AOD",
                            color = if (aodMode) InkSecondary else Color.White
                        )
                    }
                }
            }

            // Clock + Date
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = if (aodMode) Color.White.copy(alpha = 0.78f) else Color.White
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (aodMode) InkMuted else InkSecondary
                )
                if (aodMode && playback.playing) {
                    Spacer(Modifier.height(14.dp))
                    VisualizerCanvas(
                        levels = playback.visualizerLevels,
                        style = VisualizerStyle.WAVE,
                        primaryColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        secondaryColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                        compact = true,
                        modifier = Modifier
                            .width(150.dp)
                            .height(26.dp)
                    )
                }
            }

            // Center / Bottom Content
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Album Art Media Card
                if (!aodMode) {
                    Surface(
                        color = GlassFill,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, GlassStroke, RoundedCornerShape(24.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, GlassStroke, RoundedCornerShape(14.dp))
                                ) {
                                    AsyncImage(
                                        model = playback.currentTrack.artRes,
                                        contentDescription = "Album art",
                                        placeholder = previewArt,
                                        error = previewArt,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        playback.currentTrack.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${playback.currentTrack.artist} · ${playback.currentTrack.formatBadge}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                                IconButton(onClick = onPrevious) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White)
                                }
                                IconButton(
                                    onClick = onTogglePlay,
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                                ) {
                                    Icon(
                                        if (playback.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (playback.playing) "Pause" else "Play",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                IconButton(onClick = onNext) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            VisualizerCanvas(
                                levels = playback.visualizerLevels,
                                style = visualizerStyle,
                                primaryColor = MaterialTheme.colorScheme.primary,
                                secondaryColor = MaterialTheme.colorScheme.secondary,
                                compact = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            val progress = if (playback.durationMs > 0L) {
                                (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = Color.White.copy(alpha = 0.14f)
                            )
                        }
                    }

                    // Lock Screen Notification Tickers with Inline Quick Reply
                    if (showTicker && activeNotifications.isNotEmpty()) {
                        activeNotifications.forEach { notif ->
                            val isExpanded = expandedNotifId == notif.id
                            Surface(
                                color = GlassFill,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, GlassStroke, RoundedCornerShape(20.dp))
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        expandedNotifId = if (isExpanded) null else notif.id
                                        replyDraft = ""
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "${notif.appName} · ${notif.sender}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(notif.timestampLabel, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(notif.preview, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                    if (notif.lastReply != null) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Replied: ${notif.lastReply}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusGood
                                        )
                                    }
                                    AnimatedVisibility(visible = isExpanded) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = replyDraft,
                                                onValueChange = { replyDraft = it },
                                                placeholder = { Text("Quick reply…", color = InkMuted) },
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                    unfocusedBorderColor = GlassStroke,
                                                    focusedTextColor = Color.White,
                                                    unfocusedTextColor = Color.White
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    if (replyDraft.isNotBlank()) {
                                                        onSendReply(notif.id, replyDraft)
                                                        replyDraft = ""
                                                        expandedNotifId = null
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.Send,
                                                    contentDescription = "Send reply",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "${playback.currentTrack.title} · ${playback.currentTrack.artist}",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }

                // Swipe-to-Unlock Hint + Tap button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onUnlock)
                        .padding(vertical = 8.dp)
                        .testTag("unlock_screen_button")
                ) {
                    Icon(
                        Icons.Rounded.KeyboardArrowUp,
                        contentDescription = null,
                        tint = if (aodMode) InkMuted else Color.White.copy(alpha = 0.75f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = if (aodMode) InkMuted else Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Swipe up or tap to unlock",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (aodMode) InkMuted else Color.White.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }
    }
}
