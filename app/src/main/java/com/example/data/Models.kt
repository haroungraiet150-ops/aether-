package com.example.data

import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AetherAccent(val displayName: String) {
    AURORA("Aurora"),
    AMBER("Amber"),
    EMERALD("Emerald"),
    CRIMSON("Crimson"),
    VIOLET("Violet");

    companion object {
        fun safeValueOf(raw: String): AetherAccent =
            entries.firstOrNull { it.name == raw } ?: AURORA
    }
}

enum class IconPackStyle(val displayName: String, val subtitle: String) {
    MINIMAL("Minimal", "Soft tinted tiles"),
    MONO("Mono", "Single-tone glyphs"),
    NEON("Neon", "Glowing rims"),
    GLASS("Glass", "Frosted rings");

    companion object {
        fun safeValueOf(raw: String): IconPackStyle =
            entries.firstOrNull { it.name == raw } ?: MINIMAL
    }
}

enum class SwipeUpAction(val displayName: String) {
    APP_DRAWER("App Drawer"),
    SEARCH("Fast Search"),
    MEDIA("Media Deck"),
    CONTROL_CENTER("Control Center");

    companion object {
        fun safeValueOf(raw: String): SwipeUpAction =
            entries.firstOrNull { it.name == raw } ?: APP_DRAWER
    }
}

enum class SwipeDownAction(val displayName: String) {
    CONTROL_CENTER("Control Center"),
    SEARCH("Fast Search"),
    LOCK_SCREEN("Lock Screen"),
    NOTIFICATIONS("Quick Replies");

    companion object {
        fun safeValueOf(raw: String): SwipeDownAction =
            entries.firstOrNull { it.name == raw } ?: CONTROL_CENTER
    }
}

enum class DoubleTapAction(val displayName: String) {
    LOCK_SCREEN("Lock Screen"),
    MEDIA_TOGGLE("Play / Pause"),
    RAM_BOOST("Boost RAM"),
    CONTROL_CENTER("Control Center");

    companion object {
        fun safeValueOf(raw: String): DoubleTapAction =
            entries.firstOrNull { it.name == raw } ?: LOCK_SCREEN
    }
}

enum class EqPreset(val displayName: String, val bands: List<Int>) {
    STUDIO("Studio", listOf(0, 0, 0, 0, 0)),
    BASS_BOOST("Bass+", listOf(6, 4, 0, -1, 1)),
    VOCAL("Vocal", listOf(-2, 0, 4, 3, 1)),
    WARM_VINYL("Vinyl", listOf(3, 2, 1, -1, -2)),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0));

    companion object {
        fun safeValueOf(raw: String): EqPreset =
            entries.firstOrNull { it.name == raw } ?: STUDIO
    }
}

enum class VisualizerStyle(val displayName: String) {
    BARS("Bars"),
    WAVE("Wave"),
    ORBS("Orbs");

    companion object {
        fun safeValueOf(raw: String): VisualizerStyle =
            entries.firstOrNull { it.name == raw } ?: BARS
    }
}

@Keep
@IgnoreExtraProperties
data class LauncherSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val themeName: String = AetherAccent.AURORA.name,
    val iconPack: String = IconPackStyle.MINIMAL.name,
    val gridColumns: Long = 4L,
    val ambientDisplay: Boolean = true,
    val showTicker: Boolean = true,
    val lowRamMode: Boolean = false,
    val swipeUpAction: String = SwipeUpAction.APP_DRAWER.name,
    val swipeDownAction: String = SwipeDownAction.CONTROL_CENTER.name,
    val doubleTapAction: String = DoubleTapAction.LOCK_SCREEN.name,
    val eqPreset: String = EqPreset.STUDIO.name,
    val eqBands: List<Long> = listOf(0L, 0L, 0L, 0L, 0L),
    val visualizerStyle: String = VisualizerStyle.BARS.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LayoutBackup(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val themeName: String = AetherAccent.AURORA.name,
    val iconPack: String = IconPackStyle.MINIMAL.name,
    val gridColumns: Long = 4L,
    val ambientDisplay: Boolean = true,
    val showTicker: Boolean = true,
    val lowRamMode: Boolean = false,
    val swipeUpAction: String = SwipeUpAction.APP_DRAWER.name,
    val swipeDownAction: String = SwipeDownAction.CONTROL_CENTER.name,
    val doubleTapAction: String = DoubleTapAction.LOCK_SCREEN.name,
    val eqPreset: String = EqPreset.STUDIO.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Playlist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val mood: String = "",
    val trackIds: List<String> = emptyList(),
    val offline: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val formatBadge: String,
    val sampleRateLabel: String,
    val durationMs: Long,
    @DrawableRes val artRes: Int,
    val mood: String,
    val baseFreqs: List<Double>,
    val lyrics: List<LyricLine>,
    val localUriString: String? = null
)

data class NotificationItem(
    val id: String,
    val appName: String,
    val sender: String,
    val preview: String,
    val timestampLabel: String,
    val lastReply: String? = null,
    val dismissed: Boolean = false
)

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val icon: Drawable? = null,
    val category: String = "App"
)

data class SystemTelemetry(
    val usedRamMb: Long = 0L,
    val totalRamMb: Long = 4096L,
    val appHeapMb: Long = 0L,
    val batteryPercent: Int = 86,
    val charging: Boolean = false,
    val batteryTempC: Float = 29.4f,
    val lastReclaimedMb: Long? = null,
    val lowMemory: Boolean = false
) {
    val ramUsageFraction: Float
        get() = if (totalRamMb > 0L) (usedRamMb.toFloat() / totalRamMb.toFloat()).coerceIn(0f, 1f) else 0f
}

data class AiTrackRecommendation(
    val title: String,
    val artist: String,
    val formatNote: String,
    val bpm: Int,
    val moodTag: String,
    val reason: String
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AetherDestination {
    HOME,
    MEDIA,
    SETTINGS
}
