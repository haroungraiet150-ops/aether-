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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.AetherAccent
import com.example.data.DoubleTapAction
import com.example.data.IconPackStyle
import com.example.data.LauncherSettings
import com.example.data.LayoutBackup
import com.example.data.SwipeDownAction
import com.example.data.SwipeUpAction
import com.example.data.UiState
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.StatusBad
import com.example.ui.theme.StatusGood
import com.example.ui.theme.accentColorsFor
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    userEmail: String?,
    settings: LauncherSettings,
    backupsState: UiState<List<LayoutBackup>>,
    onSelectTheme: (AetherAccent) -> Unit,
    onSelectIconPack: (IconPackStyle) -> Unit,
    onGridColumnsChange: (Int) -> Unit,
    onSetAmbientDisplay: (Boolean) -> Unit,
    onSetShowTicker: (Boolean) -> Unit,
    onSetLowRamMode: (Boolean) -> Unit,
    onSelectSwipeUp: (SwipeUpAction) -> Unit,
    onSelectSwipeDown: (SwipeDownAction) -> Unit,
    onSelectDoubleTap: (DoubleTapAction) -> Unit,
    onSaveBackup: (String) -> Unit,
    onRestoreBackup: (LayoutBackup) -> Unit,
    onDeleteBackup: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var backupLabel by remember { mutableStateOf("") }
    val activeAccent = AetherAccent.safeValueOf(settings.themeName)
    val activePack = IconPackStyle.safeValueOf(settings.iconPack)
    val swipeUp = SwipeUpAction.safeValueOf(settings.swipeUpAction)
    val swipeDown = SwipeDownAction.safeValueOf(settings.swipeDownAction)
    val doubleTap = DoubleTapAction.safeValueOf(settings.doubleTapAction)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Custom Settings", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("Themes, icon packs, gestures & cloud sync", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                }
                Surface(
                    color = StatusGood.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = StatusGood, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Synced", style = MaterialTheme.typography.labelSmall, color = StatusGood)
                    }
                }
            }
        }

        // Dynamic Theme & Icon Pack
        item {
            SettingsCard("Appearance & Icon Packs") {
                Text("Accent Theme", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    AetherAccent.entries.forEach { accent ->
                        val (c, _, _) = accentColorsFor(accent)
                        val selected = accent == activeAccent
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectTheme(accent) }
                                .padding(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .then(if (selected) Modifier.border(3.dp, Color.White, CircleShape) else Modifier)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(accent.displayName, style = MaterialTheme.typography.labelSmall, color = if (selected) Color.White else InkMuted)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Icon Pack Style", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                Spacer(Modifier.height(8.dp))
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconPackStyle.entries.forEach { pack ->
                        FilterChip(
                            selected = pack == activePack,
                            onClick = { onSelectIconPack(pack) },
                            label = { Text(pack.displayName, maxLines = 1) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Home Grid Columns", style = MaterialTheme.typography.bodyLarge, color = Color.White, modifier = Modifier.weight(1f))
                    Text("${settings.gridColumns} cols", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = settings.gridColumns.toFloat().coerceIn(3f, 6f),
                    onValueChange = { onGridColumnsChange(it.roundToInt()) },
                    valueRange = 3f..6f,
                    steps = 2
                )
            }
        }

        // Gestures
        item {
            SettingsCard("Customizable Gestures") {
                Text("Swipe Up", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    SwipeUpAction.entries.take(2).forEach { act ->
                        FilterChip(selected = act == swipeUp, onClick = { onSelectSwipeUp(act) }, label = { Text(act.displayName) }, modifier = Modifier.weight(1f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    SwipeUpAction.entries.drop(2).forEach { act ->
                        FilterChip(selected = act == swipeUp, onClick = { onSelectSwipeUp(act) }, label = { Text(act.displayName) }, modifier = Modifier.weight(1f))
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Swipe Down", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    SwipeDownAction.entries.take(2).forEach { act ->
                        FilterChip(selected = act == swipeDown, onClick = { onSelectSwipeDown(act) }, label = { Text(act.displayName) }, modifier = Modifier.weight(1f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    SwipeDownAction.entries.drop(2).forEach { act ->
                        FilterChip(selected = act == swipeDown, onClick = { onSelectSwipeDown(act) }, label = { Text(act.displayName) }, modifier = Modifier.weight(1f))
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Double Tap", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    DoubleTapAction.entries.take(2).forEach { act ->
                        FilterChip(selected = act == doubleTap, onClick = { onSelectDoubleTap(act) }, label = { Text(act.displayName) }, modifier = Modifier.weight(1f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    DoubleTapAction.entries.drop(2).forEach { act ->
                        FilterChip(selected = act == doubleTap, onClick = { onSelectDoubleTap(act) }, label = { Text(act.displayName) }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Display & Performance Toggles
        item {
            SettingsCard("Display & Low-RAM Engine") {
                ToggleRow("Ambient Display (AOD)", "Pure black low-power lock clock", settings.ambientDisplay, onSetAmbientDisplay)
                Spacer(Modifier.height(8.dp))
                ToggleRow("Notification Tickers", "Inline quick-reply pills on home & lock", settings.showTicker, onSetShowTicker)
                Spacer(Modifier.height(8.dp))
                ToggleRow("Low-RAM Performance Mode", "Lighter glow & fewer visualizer bars", settings.lowRamMode, onSetLowRamMode)
            }
        }

        // Cloud Layout Backup & Restore
        item {
            SettingsCard("Cloud Layout Backup & Restore") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = backupLabel,
                        onValueChange = { backupLabel = it },
                        placeholder = { Text("Snapshot name (e.g. Minimal Desk)", color = InkMuted) },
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
                            .testTag("backup_label_input")
                    )
                    Button(
                        onClick = {
                            if (backupLabel.isNotBlank()) {
                                onSaveBackup(backupLabel)
                                backupLabel = ""
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("save_backup_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save")
                    }
                }
            }
        }

        when (backupsState) {
            is UiState.Loading -> item {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                Text(backupsState.message, color = StatusBad, style = MaterialTheme.typography.bodyMedium)
            }
            is UiState.Success -> {
                if (backupsState.data.isEmpty()) {
                    item {
                        Text(
                            "No backups saved yet. Save your current theme, icon pack, and gestures to restore anytime across devices.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                    }
                } else {
                    items(backupsState.data, key = { it.id }) { bak ->
                        Surface(
                            color = ObsidianSurfaceHigh.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, GlassStroke, RoundedCornerShape(18.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(bak.label, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(
                                        "${bak.themeName} · ${bak.iconPack} · ${bak.gridColumns} cols",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                }
                                TextButton(onClick = { onRestoreBackup(bak) }) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Restore")
                                }
                                IconButton(onClick = { onDeleteBackup(bak.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete backup", tint = StatusBad)
                                }
                            }
                        }
                    }
                }
            }
            UiState.Idle -> {}
        }

        // Account & Sign Out
        item {
            SettingsCard("Account") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Google Cloud Sync", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(userEmail ?: "Signed in", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = ObsidianSurfaceHigh.copy(alpha = 0.78f),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GlassStroke, RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
