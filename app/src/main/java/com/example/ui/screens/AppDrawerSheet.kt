package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.SystemTools
import com.example.data.IconPackStyle
import com.example.data.InstalledAppInfo
import com.example.data.Track
import com.example.data.TrackCatalog
import com.example.ui.components.LauncherIconTile
import com.example.ui.theme.GlassFillStrong
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianSurfaceHigh

private data class QuickSearchAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onRun: () -> Unit
)

@Composable
fun AppDrawerSheet(
    apps: List<InstalledAppInfo>,
    gridColumns: Int,
    iconPack: IconPackStyle,
    onDismiss: () -> Unit,
    onSelectTrack: (Track) -> Unit,
    onOpenMedia: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenLockScreen: () -> Unit,
    onOptimizeRam: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("All") }

    val quickActions = remember(onOpenMedia, onOpenSettings, onOpenControlCenter, onOpenLockScreen, onOptimizeRam) {
        listOf(
            QuickSearchAction("ram", "Optimize RAM", "Trim cache & free memory", Icons.Rounded.Bolt) {
                onOptimizeRam(); onDismiss()
            },
            QuickSearchAction("eq", "Lossless Equalizer", "Tune 5-band audio presets", Icons.Rounded.Equalizer) {
                onOpenMedia(); onDismiss()
            },
            QuickSearchAction("cc", "Control Center", "Brightness, volume & toggles", Icons.Rounded.Tune) {
                onOpenControlCenter(); onDismiss()
            },
            QuickSearchAction("lock", "Ambient Lock Screen", "Switch to AOD or Lock view", Icons.Rounded.Lock) {
                onOpenLockScreen(); onDismiss()
            },
            QuickSearchAction("cfg", "Launcher Settings", "Themes, gestures & cloud backup", Icons.Rounded.Settings) {
                onOpenSettings(); onDismiss()
            }
        )
    }

    val q = query.trim().lowercase()
    val filteredApps = remember(apps, q) {
        if (q.isEmpty()) apps
        else apps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }
    val filteredTracks = remember(q) {
        if (q.isEmpty()) TrackCatalog.bundledTracks
        else TrackCatalog.bundledTracks.filter {
            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) || it.mood.lowercase().contains(q)
        }
    }
    val filteredActions = remember(quickActions, q) {
        if (q.isEmpty()) quickActions
        else quickActions.filter { it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GlassFillStrong)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "App Drawer & Search",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("drawer_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close drawer", tint = Color.White)
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search apps, lossless tracks, actions…", color = InkMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = InkSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianSurfaceHigh.copy(alpha = 0.9f),
                    unfocusedContainerColor = ObsidianSurfaceHigh.copy(alpha = 0.65f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = GlassStroke,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_search_input")
            )

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Apps", "Music", "Actions").forEach { tab ->
                    FilterChip(
                        selected = filterTab == tab,
                        onClick = { filterTab = tab },
                        label = { Text(tab) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            when (filterTab) {
                "Apps" -> {
                    AppsGridContent(
                        apps = filteredApps,
                        gridColumns = gridColumns,
                        iconPack = iconPack,
                        onLaunch = { pkg ->
                            SystemTools.launchApp(context, pkg)
                            onDismiss()
                        }
                    )
                }
                "Music" -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredTracks, key = { it.id }) { track ->
                            TrackQuickRow(track = track) {
                                onSelectTrack(track)
                                onOpenMedia()
                                onDismiss()
                            }
                        }
                    }
                }
                "Actions" -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredActions, key = { it.id }) { action ->
                            ActionQuickRow(action = action)
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        if (filteredActions.isNotEmpty() && q.isNotEmpty()) {
                            item {
                                Text("Quick Actions", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            items(filteredActions.take(3), key = { it.id }) { action ->
                                ActionQuickRow(action = action)
                            }
                        }
                        if (filteredApps.isNotEmpty()) {
                            item {
                                Text(
                                    "Installed Apps (${filteredApps.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkSecondary
                                )
                            }
                            item {
                                val rows = filteredApps.chunked(gridColumns.coerceIn(3, 5))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    rows.forEach { rowItems ->
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            rowItems.forEach { app ->
                                                LauncherIconTile(
                                                    label = app.label,
                                                    iconPack = iconPack,
                                                    appInfo = app,
                                                    onClick = {
                                                        SystemTools.launchApp(context, app.packageName)
                                                        onDismiss()
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            repeat((gridColumns.coerceIn(3, 5) - rowItems.size).coerceAtLeast(0)) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (filteredTracks.isNotEmpty()) {
                            item {
                                Text(
                                    "Lossless Library",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkSecondary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(filteredTracks.take(4), key = { it.id }) { track ->
                                TrackQuickRow(track = track) {
                                    onSelectTrack(track)
                                    onOpenMedia()
                                    onDismiss()
                                }
                            }
                        }
                        if (filteredActions.isNotEmpty() && q.isEmpty()) {
                            item {
                                Text(
                                    "System & Launcher Actions",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkSecondary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(filteredActions, key = { it.id }) { action ->
                                ActionQuickRow(action = action)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppsGridContent(
    apps: List<InstalledAppInfo>,
    gridColumns: Int,
    iconPack: IconPackStyle,
    onLaunch: (String) -> Unit
) {
    if (apps.isEmpty()) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text("No matching apps found", style = MaterialTheme.typography.bodyLarge, color = InkMuted)
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(gridColumns.coerceIn(3, 6)),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        items(apps, key = { it.packageName }) { app ->
            LauncherIconTile(
                label = app.label,
                iconPack = iconPack,
                appInfo = app,
                onClick = { onLaunch(app.packageName) }
            )
        }
    }
}

@Composable
private fun TrackQuickRow(track: Track, onClick: () -> Unit) {
    Surface(
        color = ObsidianSurfaceHigh.copy(alpha = 0.72f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GlassStroke, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("${track.artist} · ${track.mood}", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
            }
            Text(track.formatBadge, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ActionQuickRow(action: QuickSearchAction) {
    Surface(
        color = ObsidianSurfaceHigh.copy(alpha = 0.72f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GlassStroke, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = action.onRun)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
            ) {
                Icon(action.icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(action.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(action.subtitle, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
            }
        }
    }
}
