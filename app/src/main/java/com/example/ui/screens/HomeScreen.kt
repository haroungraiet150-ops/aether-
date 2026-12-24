package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.PlaybackState
import com.example.core.SystemTools
import com.example.data.DoubleTapAction
import com.example.data.IconPackStyle
import com.example.data.InstalledAppInfo
import com.example.data.LauncherSettings
import com.example.data.NotificationItem
import com.example.data.SwipeDownAction
import com.example.data.SwipeUpAction
import com.example.data.SystemTelemetry
import com.example.data.VisualizerStyle
import com.example.ui.components.LauncherIconTile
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

@Composable
fun HomeScreen(
    settings: LauncherSettings,
    playback: PlaybackState,
    telemetry: SystemTelemetry,
    installedApps: List<InstalledAppInfo>,
    notifications: List<NotificationItem>,
    dndEnabled: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenMedia: () -> Unit,
    onOpenSettings: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onOptimizeRam: () -> Unit,
    onSendQuickReply: (String, String) -> Unit,
    onDismissNotification: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val iconPack = IconPackStyle.safeValueOf(settings.iconPack)
    val visualizerStyle = VisualizerStyle.safeValueOf(settings.visualizerStyle)
    val swipeUpAction = SwipeUpAction.safeValueOf(settings.swipeUpAction)
    val swipeDownAction = SwipeDownAction.safeValueOf(settings.swipeDownAction)
    val doubleTapAction = DoubleTapAction.safeValueOf(settings.doubleTapAction)
    val gridCols = settings.gridColumns.toInt().coerceIn(3, 6)

    var verticalDrag by remember { mutableFloatStateOf(0f) }
    var tickerExpanded by remember { mutableStateOf(false) }
    var replyText by remember { mutableStateOf("") }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(20_000L)
        }
    }

    val clockStr = remember(nowMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateStr = remember(nowMillis) {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(nowMillis))
    }
    val activeTicker = notifications.firstOrNull { !it.dismissed }

    val previewWallpaper = if (LocalInspectionMode.current) painterResource(R.drawable.img_wallpaper_aurora) else null
    val previewArt = if (LocalInspectionMode.current) painterResource(playback.currentTrack.artRes) else null

    fun dispatchSwipeUp() {
        when (swipeUpAction) {
            SwipeUpAction.APP_DRAWER, SwipeUpAction.SEARCH -> onOpenDrawer()
            SwipeUpAction.MEDIA -> onOpenMedia()
            SwipeUpAction.CONTROL_CENTER -> onOpenControlCenter()
        }
    }

    fun dispatchSwipeDown() {
        when (swipeDownAction) {
            SwipeDownAction.CONTROL_CENTER -> onOpenControlCenter()
            SwipeDownAction.SEARCH -> onOpenDrawer()
            SwipeDownAction.LOCK_SCREEN -> onOpenLockScreen()
            SwipeDownAction.NOTIFICATIONS -> tickerExpanded = true
        }
    }

    fun dispatchDoubleTap() {
        when (doubleTapAction) {
            DoubleTapAction.LOCK_SCREEN -> onOpenLockScreen()
            DoubleTapAction.MEDIA_TOGGLE -> onTogglePlay()
            DoubleTapAction.RAM_BOOST -> onOptimizeRam()
            DoubleTapAction.CONTROL_CENTER -> onOpenControlCenter()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .pointerInput(doubleTapAction) {
                detectTapGestures(onDoubleTap = { dispatchDoubleTap() })
            }
            .pointerInput(swipeUpAction, swipeDownAction) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (verticalDrag < -110f) dispatchSwipeUp()
                        else if (verticalDrag > 110f) dispatchSwipeDown()
                        verticalDrag = 0f
                    },
                    onDragCancel = { verticalDrag = 0f },
                    onVerticalDrag = { _, dragAmount -> verticalDrag += dragAmount }
                )
            }
    ) {
        // Wallpaper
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
                            ObsidianVoid.copy(alpha = 0.42f),
                            MaterialTheme.colorScheme.primary.copy(alpha = if (settings.lowRamMode) 0f else 0.08f),
                            ObsidianVoid.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Notification Ticker Pill + Quick Action Bar
            if (settings.showTicker && !dndEnabled && activeTicker != null) {
                Surface(
                    color = GlassFill,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GlassStroke, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { tickerExpanded = !tickerExpanded }
                        .testTag("notification_ticker")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), CircleShape)
                            ) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${activeTicker.sender} · ${activeTicker.appName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                                Text(
                                    activeTicker.lastReply?.let { "You: $it" } ?: activeTicker.preview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = if (tickerExpanded) 3 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onDismissNotification(activeTicker.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss ticker", tint = InkMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                        AnimatedVisibility(visible = tickerExpanded) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            ) {
                                OutlinedTextField(
                                    value = replyText,
                                    onValueChange = { replyText = it },
                                    placeholder = { Text("Quick reply to ${activeTicker.sender}…", color = InkMuted) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = GlassStroke,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ticker_reply_input")
                                )
                                IconButton(
                                    onClick = {
                                        if (replyText.isNotBlank()) {
                                            onSendQuickReply(activeTicker.id, replyText)
                                            replyText = ""
                                            tickerExpanded = false
                                        }
                                    },
                                    modifier = Modifier.testTag("ticker_reply_send")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send quick reply",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // At-a-Glance Hero Clock & Telemetry Widget
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, start = 4.dp, end = 4.dp)
            ) {
                Text(
                    text = clockStr,
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White
                )
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkSecondary
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TelemetryPill(
                        icon = Icons.Rounded.BatteryChargingFull,
                        text = "${telemetry.batteryPercent}% · ${"%.0f".format(telemetry.batteryTempC)}°C",
                        accent = StatusGood,
                        onClick = onOpenControlCenter
                    )
                    TelemetryPill(
                        icon = Icons.Rounded.Memory,
                        text = "${telemetry.appHeapMb}MB app · Boost",
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onOptimizeRam
                    )
                }
            }

            // Now Playing Home Screen Widget
            Surface(
                color = GlassFill,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassStroke, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenMedia)
                    .testTag("home_media_widget")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, GlassStroke, RoundedCornerShape(14.dp))
                        ) {
                            AsyncImage(
                                model = playback.currentTrack.artRes,
                                contentDescription = "Current track art",
                                placeholder = previewArt,
                                error = previewArt,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = playback.currentTrack.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${playback.currentTrack.artist} · ${playback.currentTrack.formatBadge}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = onTogglePlay,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                .testTag("home_media_play_button")
                        ) {
                            Icon(
                                if (playback.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playback.playing) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        IconButton(onClick = onSkipNext) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = Color.White)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    VisualizerCanvas(
                        levels = if (settings.lowRamMode) playback.visualizerLevels.take(8) else playback.visualizerLevels,
                        style = visualizerStyle,
                        primaryColor = MaterialTheme.colorScheme.primary,
                        secondaryColor = MaterialTheme.colorScheme.secondary,
                        compact = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                    )
                }
            }

            // Fast Search Pill
            Surface(
                color = GlassFill,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassStroke, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenDrawer)
                    .testTag("home_search_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Search apps, tracks, actions…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Swipe ↑",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }

            // Pinned Home Grid (Core Aether shortcuts + real installed apps)
            val coreShortcuts = listOf(
                Triple("Media Deck", Icons.Rounded.GraphicEq, onOpenMedia),
                Triple("Control", Icons.Rounded.Tune, onOpenControlCenter),
                Triple("Lock AOD", Icons.Rounded.Lock, onOpenLockScreen),
                Triple("Boost RAM", Icons.Rounded.Bolt, onOptimizeRam)
            )
            val appSlots = installedApps.take((gridCols * 2 - coreShortcuts.size).coerceAtLeast(0))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val combinedCount = coreShortcuts.size + appSlots.size
                val rows = (0 until combinedCount).toList().chunked(gridCols)
                rows.forEach { rowIndices ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        rowIndices.forEach { idx ->
                            if (idx < coreShortcuts.size) {
                                val (label, icon, action) = coreShortcuts[idx]
                                LauncherIconTile(
                                    label = label,
                                    iconPack = iconPack,
                                    vectorIcon = icon,
                                    onClick = action,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                val app = appSlots[idx - coreShortcuts.size]
                                LauncherIconTile(
                                    label = app.label,
                                    iconPack = iconPack,
                                    appInfo = app,
                                    onClick = { SystemTools.launchApp(context, app.packageName) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        repeat((gridCols - rowIndices.size).coerceAtLeast(0)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Gesture Hint Footer + Quick Dock
            Surface(
                color = GlassFill,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassStroke, RoundedCornerShape(24.dp))
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 6.dp)
                ) {
                    LauncherIconTile(
                        label = "Drawer",
                        iconPack = iconPack,
                        vectorIcon = Icons.Rounded.Apps,
                        showLabel = false,
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("dock_drawer_button")
                    )
                    LauncherIconTile(
                        label = "Control",
                        iconPack = iconPack,
                        vectorIcon = Icons.Rounded.Tune,
                        showLabel = false,
                        onClick = onOpenControlCenter,
                        modifier = Modifier.testTag("dock_control_button")
                    )
                    LauncherIconTile(
                        label = "Lock",
                        iconPack = iconPack,
                        vectorIcon = Icons.Rounded.Lock,
                        showLabel = false,
                        onClick = onOpenLockScreen,
                        modifier = Modifier.testTag("dock_lock_button")
                    )
                    LauncherIconTile(
                        label = "Settings",
                        iconPack = iconPack,
                        vectorIcon = Icons.Rounded.Settings,
                        showLabel = false,
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("dock_settings_button")
                    )
                }
            }

            Text(
                text = "↑ ${swipeUpAction.displayName}  ·  ↓ ${swipeDownAction.displayName}  ·  2× Tap ${doubleTapAction.displayName}",
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun TelemetryPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        color = GlassFill,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .border(1.dp, GlassStroke, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = Color.White)
        }
    }
}
