package com.example.viewmodel

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.LosslessAudioEngine
import com.example.core.PlaybackState
import com.example.core.SystemTools
import com.example.data.AetherAccent
import com.example.data.AiRecommendationRepository
import com.example.data.AiTrackRecommendation
import com.example.data.DoubleTapAction
import com.example.data.EqPreset
import com.example.data.IconPackStyle
import com.example.data.InstalledAppInfo
import com.example.data.LauncherRepository
import com.example.data.LauncherSettings
import com.example.data.LayoutBackup
import com.example.data.NotificationItem
import com.example.data.Playlist
import com.example.data.SwipeDownAction
import com.example.data.SwipeUpAction
import com.example.data.SystemTelemetry
import com.example.data.Track
import com.example.data.TrackCatalog
import com.example.data.UiState
import com.example.data.VisualizerStyle
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "AetherVM"
private const val STOP_TIMEOUT_MS = 5_000L

data class AiMixResult(
    val playlistTitle: String,
    val recommendations: List<AiTrackRecommendation>
)

class AetherViewModel(
    private val repository: LauncherRepository,
    private val aiRepository: AiRecommendationRepository,
    private val appContext: Context,
    private val currentUserId: String
) : ViewModel() {

    val audioEngine = LosslessAudioEngine(appContext)
    val playbackState: StateFlow<PlaybackState> = audioEngine.state

    val settingsState: StateFlow<UiState<LauncherSettings>> = repository.observeSettings(currentUserId)
        .map<LauncherSettings?, UiState<LauncherSettings>> { loaded ->
            val resolved = loaded ?: LauncherSettings(userId = currentUserId)
            audioEngine.setEqBands(resolved.eqBands.map { it.toInt() })
            UiState.Success(resolved)
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing settings", fsError ?: error)
            emit(UiState.Error((fsError ?: error).message ?: "Failed to sync settings"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(LauncherSettings(userId = currentUserId))
        )

    val backupsState: StateFlow<UiState<List<LayoutBackup>>> = repository.observeBackups(currentUserId)
        .map<List<LayoutBackup>, UiState<List<LayoutBackup>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing backups", fsError ?: error)
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load cloud backups"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val playlistsState: StateFlow<UiState<List<Playlist>>> = repository.observePlaylists(currentUserId)
        .map<List<Playlist>, UiState<List<Playlist>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing playlists", fsError ?: error)
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load playlists"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val offlineTrackIds: StateFlow<Set<String>> = repository.observeOfflineTrackIds()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = setOf("nocturne", "solstice")
        )

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _telemetry = MutableStateFlow(SystemTools.readTelemetry(appContext))
    val telemetry: StateFlow<SystemTelemetry> = _telemetry.asStateFlow()

    private val _notifications = MutableStateFlow(TrackCatalog.defaultNotifications)
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _volumeFraction = MutableStateFlow(SystemTools.getMusicVolumeFraction(appContext))
    val volumeFraction: StateFlow<Float> = _volumeFraction.asStateFlow()

    private val _brightnessFraction = MutableStateFlow(0.82f)
    val brightnessFraction: StateFlow<Float> = _brightnessFraction.asStateFlow()

    private val _dndEnabled = MutableStateFlow(false)
    val dndEnabled: StateFlow<Boolean> = _dndEnabled.asStateFlow()

    private val _aiState = MutableStateFlow<UiState<AiMixResult>>(UiState.Idle)
    val aiState: StateFlow<UiState<AiMixResult>> = _aiState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isOptimizing = MutableStateFlow(false)
    val isOptimizing: StateFlow<Boolean> = _isOptimizing.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultSettings(currentUserId)
                .onFailure { Log.w(TAG, "Default settings init failed: ${it.message}") }
        }
        viewModelScope.launch {
            _installedApps.value = SystemTools.queryInstalledApps(appContext)
        }
        viewModelScope.launch {
            while (isActive) {
                val lastFreed = _telemetry.value.lastReclaimedMb
                _telemetry.value = SystemTools.readTelemetry(appContext, lastFreed)
                delay(6_000L)
            }
        }
    }

    val currentSettings: LauncherSettings
        get() = (settingsState.value as? UiState.Success)?.data
            ?: LauncherSettings(userId = currentUserId)

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun setAccentTheme(accent: AetherAccent) = updateSettingsMap(mapOf("themeName" to accent.name))
    fun setIconPack(pack: IconPackStyle) = updateSettingsMap(mapOf("iconPack" to pack.name))
    fun setGridColumns(cols: Int) = updateSettingsMap(mapOf("gridColumns" to cols.coerceIn(3, 6).toLong()))
    fun setAmbientDisplay(enabled: Boolean) = updateSettingsMap(mapOf("ambientDisplay" to enabled))
    fun setShowTicker(enabled: Boolean) = updateSettingsMap(mapOf("showTicker" to enabled))
    fun setLowRamMode(enabled: Boolean) = updateSettingsMap(mapOf("lowRamMode" to enabled))
    fun setSwipeUpAction(action: SwipeUpAction) = updateSettingsMap(mapOf("swipeUpAction" to action.name))
    fun setSwipeDownAction(action: SwipeDownAction) = updateSettingsMap(mapOf("swipeDownAction" to action.name))
    fun setDoubleTapAction(action: DoubleTapAction) = updateSettingsMap(mapOf("doubleTapAction" to action.name))
    fun setVisualizerStyle(style: VisualizerStyle) = updateSettingsMap(mapOf("visualizerStyle" to style.name))

    fun applyEqPreset(preset: EqPreset) {
        audioEngine.setEqBands(preset.bands)
        updateSettingsMap(
            mapOf(
                "eqPreset" to preset.name,
                "eqBands" to preset.bands.map { it.toLong() }
            )
        )
    }

    fun updateEqBand(index: Int, gainDb: Int) {
        val current = currentSettings.eqBands.map { it.toInt() }.toMutableList()
        if (current.size != 5) {
            current.clear()
            current.addAll(listOf(0, 0, 0, 0, 0))
        }
        current[index.coerceIn(0, 4)] = gainDb.coerceIn(-12, 12)
        audioEngine.setEqBands(current)
        updateSettingsMap(
            mapOf(
                "eqPreset" to EqPreset.CUSTOM.name,
                "eqBands" to current.map { it.toLong() }
            )
        )
    }

    private fun updateSettingsMap(updates: Map<String, Any>) {
        viewModelScope.launch {
            repository.updateSettings(currentUserId, updates)
                .onFailure { _statusBanner.value = "Sync failed: ${it.localizedMessage ?: "error"}" }
        }
    }

    fun saveLayoutBackup(label: String) {
        val clean = label.trim()
        if (clean.isEmpty()) {
            _statusBanner.value = "Enter a name for this layout backup."
            return
        }
        viewModelScope.launch {
            repository.createBackup(currentUserId, clean, currentSettings)
                .onSuccess { _statusBanner.value = "Saved cloud backup \"$clean\"." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Backup failed." }
        }
    }

    fun restoreLayoutBackup(backup: LayoutBackup) {
        viewModelScope.launch {
            repository.restoreBackup(currentUserId, backup)
                .onSuccess { _statusBanner.value = "Restored \"${backup.label}\"." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Restore failed." }
        }
    }

    fun deleteLayoutBackup(backupId: String) {
        viewModelScope.launch {
            repository.deleteBackup(currentUserId, backupId)
                .onSuccess { _statusBanner.value = "Backup deleted." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun createPlaylist(name: String, mood: String, trackIds: List<String>, offline: Boolean) {
        val clean = name.trim()
        if (clean.isEmpty()) {
            _statusBanner.value = "Playlist name cannot be empty."
            return
        }
        viewModelScope.launch {
            repository.createPlaylist(currentUserId, clean, mood.ifBlank { "Custom" }, trackIds, offline)
                .onSuccess { _statusBanner.value = "Created playlist \"$clean\"." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not create playlist." }
        }
    }

    fun togglePlaylistOffline(playlist: Playlist) {
        viewModelScope.launch {
            val next = !playlist.offline
            repository.updatePlaylistOffline(currentUserId, playlist.id, next)
                .onSuccess {
                    if (next) {
                        playlist.trackIds.forEach { id ->
                            if (!offlineTrackIds.value.contains(id)) {
                                repository.toggleOfflineTrack(id)
                            }
                        }
                    }
                    _statusBanner.value = if (next) "\"${playlist.name}\" saved for offline." else "Removed offline pin."
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun addTrackToPlaylist(playlist: Playlist, trackId: String) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(currentUserId, playlist, trackId)
                .onSuccess { _statusBanner.value = "Added track to \"${playlist.name}\"." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deletePlaylist(currentUserId, playlistId)
                .onSuccess { _statusBanner.value = "Playlist removed." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun toggleOfflineTrack(trackId: String) {
        viewModelScope.launch {
            val updated = repository.toggleOfflineTrack(trackId)
            val saved = updated.contains(trackId)
            _statusBanner.value = if (saved) "Cached locally for offline listening." else "Removed from offline cache."
        }
    }

    fun optimizeRam() {
        if (_isOptimizing.value) return
        viewModelScope.launch {
            _isOptimizing.value = true
            val result = SystemTools.optimizeMemory(appContext)
            _telemetry.value = result
            val freed = result.lastReclaimedMb ?: 0L
            _statusBanner.value = if (freed > 0L) {
                "Optimized memory — freed ${freed} MB."
            } else {
                "Memory already lean (${result.appHeapMb} MB app heap)."
            }
            _isOptimizing.value = false
        }
    }

    fun sendQuickReply(notificationId: String, replyText: String) {
        val clean = replyText.trim()
        if (clean.isEmpty()) return
        _notifications.value = _notifications.value.map { item ->
            if (item.id == notificationId) item.copy(lastReply = clean) else item
        }
        _statusBanner.value = "Quick reply sent."
    }

    fun dismissNotification(notificationId: String) {
        _notifications.value = _notifications.value.map { item ->
            if (item.id == notificationId) item.copy(dismissed = true) else item
        }
    }

    fun resetNotifications() {
        _notifications.value = TrackCatalog.defaultNotifications
    }

    fun setVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _volumeFraction.value = clamped
        SystemTools.setMusicVolumeFraction(appContext, clamped)
    }

    fun setBrightness(activity: Activity?, fraction: Float) {
        val clamped = fraction.coerceIn(0.08f, 1f)
        _brightnessFraction.value = clamped
        SystemTools.setWindowBrightness(activity, clamped)
    }

    fun toggleDnd() {
        _dndEnabled.value = !_dndEnabled.value
        _statusBanner.value = if (_dndEnabled.value) "Focus mode on — tickers muted." else "Focus mode off."
    }

    fun importLocalAudio(uri: Uri, displayName: String) {
        audioEngine.loadLocalAudioUri(uri, displayName)
        _statusBanner.value = "Loaded \"$displayName\"."
    }

    fun selectTrack(track: Track) {
        audioEngine.selectTrack(track, autoPlay = true)
    }

    fun requestSmartRecommendations(moodPrompt: String) {
        val cleanPrompt = moodPrompt.trim().ifBlank { "Late-night atmospheric lossless focus" }
        val track = playbackState.value.currentTrack
        val preset = EqPreset.safeValueOf(currentSettings.eqPreset).displayName

        viewModelScope.launch {
            _aiState.value = UiState.Loading
            try {
                val (title, recs) = aiRepository.getSmartRecommendations(
                    moodPrompt = cleanPrompt,
                    currentTrackTitle = track.title,
                    eqPresetName = preset
                )
                _aiState.value = UiState.Success(AiMixResult(title, recs))
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Smart recommendations timed out", e)
                _aiState.value = UiState.Error("Recommendations timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart recommendations failed", e)
                _aiState.value = UiState.Error(
                    e.localizedMessage ?: "Could not load smart recommendations."
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
