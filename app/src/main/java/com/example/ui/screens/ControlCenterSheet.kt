package com.example.ui.screens

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.SystemTools
import com.example.core.findActivity
import com.example.data.AetherAccent
import com.example.data.LauncherSettings
import com.example.data.SystemTelemetry
import com.example.ui.theme.GlassFillStrong
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.StatusGood
import com.example.ui.theme.accentColorsFor

@Composable
fun ControlCenterSheet(
    settings: LauncherSettings,
    telemetry: SystemTelemetry,
    isOptimizing: Boolean,
    volumeFraction: Float,
    brightnessFraction: Float,
    dndEnabled: Boolean,
    onVolumeChange: (Float) -> Unit,
    onBrightnessChange: (android.app.Activity?, Float) -> Unit,
    onToggleDnd: () -> Unit,
    onToggleLowRam: (Boolean) -> Unit,
    onToggleAmbient: (Boolean) -> Unit,
    onSelectTheme: (AetherAccent) -> Unit,
    onOptimizeRam: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val activity = context.findActivity()
    val currentAccent = AetherAccent.safeValueOf(settings.themeName)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GlassFillStrong)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Control Center",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Quick toggles, brightness, audio & memory",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("control_center_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close control center", tint = Color.White)
                }
            }

            Spacer(Modifier.height(16.dp))

            // Quick Toggle Tiles (2 rows x 3 columns)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ControlTile(
                    icon = Icons.Rounded.Wifi,
                    label = "Wi-Fi",
                    active = true,
                    onClick = { SystemTools.openSystemSettings(context, Settings.ACTION_WIFI_SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
                ControlTile(
                    icon = Icons.Rounded.Bluetooth,
                    label = "Bluetooth",
                    active = true,
                    onClick = { SystemTools.openSystemSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
                ControlTile(
                    icon = Icons.Rounded.DoNotDisturbOn,
                    label = "Focus",
                    active = dndEnabled,
                    onClick = onToggleDnd,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ControlTile(
                    icon = Icons.Rounded.Bolt,
                    label = "Low RAM",
                    active = settings.lowRamMode,
                    onClick = { onToggleLowRam(!settings.lowRamMode) },
                    modifier = Modifier.weight(1f)
                )
                ControlTile(
                    icon = Icons.Rounded.NightlightRound,
                    label = "Ambient",
                    active = settings.ambientDisplay,
                    onClick = { onToggleAmbient(!settings.ambientDisplay) },
                    modifier = Modifier.weight(1f)
                )
                ControlTile(
                    icon = Icons.Rounded.Palette,
                    label = "Battery",
                    active = false,
                    onClick = { SystemTools.openSystemSettings(context, Settings.ACTION_BATTERY_SAVER_SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(18.dp))

            // Sliders Card
            Surface(
                color = ObsidianSurfaceHigh.copy(alpha = 0.78f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassStroke, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text("Brightness", style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.weight(1f))
                        Text("${(brightnessFraction * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                    }
                    Slider(
                        value = brightnessFraction,
                        onValueChange = { onBrightnessChange(activity, it) },
                        valueRange = 0.08f..1f
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text("Media Volume", style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.weight(1f))
                        Text("${(volumeFraction * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                    }
                    Slider(
                        value = volumeFraction,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Live RAM & Battery Optimizer Card
            Surface(
                color = ObsidianSurfaceHigh.copy(alpha = 0.78f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassStroke, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Performance & Battery",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.BatteryChargingFull,
                                contentDescription = null,
                                tint = StatusGood,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${telemetry.batteryPercent}% · ${"%.1f".format(telemetry.batteryTempC)}°C",
                                style = MaterialTheme.typography.labelMedium,
                                color = StatusGood
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "System RAM: ${telemetry.usedRamMb} / ${telemetry.totalRamMb} MB   ·   Aether Heap: ${telemetry.appHeapMb} MB",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { telemetry.ramUsageFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.10f)
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = telemetry.lastReclaimedMb?.let { "Last boost freed ${it} MB" }
                                ?: "Ultra-light mode ready",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                        Button(
                            onClick = onOptimizeRam,
                            enabled = !isOptimizing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("optimize_ram_button")
                        ) {
                            if (isOptimizing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Boost RAM")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Instant Accent Theme Switcher
            Surface(
                color = ObsidianSurfaceHigh.copy(alpha = 0.78f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassStroke, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Dynamic Theme Accent", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AetherAccent.entries.forEach { accent ->
                            val (c, _, _) = accentColorsFor(accent)
                            val selected = accent == currentAccent
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectTheme(accent) }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .then(
                                            if (selected) Modifier.border(3.dp, Color.White, CircleShape)
                                            else Modifier
                                        )
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = accent.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White else InkMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    else ObsidianSurfaceHigh.copy(alpha = 0.72f)
    val border = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else GlassStroke
    val tint = if (active) MaterialTheme.colorScheme.primary else Color.White

    Surface(
        color = bg,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .height(76.dp)
            .border(1.dp, border, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
        }
    }
}
