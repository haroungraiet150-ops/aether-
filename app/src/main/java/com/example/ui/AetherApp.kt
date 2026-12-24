package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.signOut
import com.example.data.AetherAccent
import com.example.data.AetherDestination
import com.example.data.AiRecommendationRepository
import com.example.data.IconPackStyle
import com.example.data.LauncherRepository
import com.example.data.LauncherSettings
import com.example.data.UiState
import com.example.data.VisualizerStyle
import com.example.ui.screens.AppDrawerSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ControlCenterSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LockScreenOverlay
import com.example.ui.screens.MediaPlayerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AetherTheme
import com.example.ui.theme.ObsidianBase
import com.example.viewmodel.AetherViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AetherAppRoot(isExpandedWidth: Boolean = false) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AetherTheme(accent = AetherAccent.AURORA) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val user = currentUser!!
        key(user.uid) {
            AuthenticatedAetherShell(
                currentUserId = user.uid,
                userEmail = user.email,
                isExpandedWidth = isExpandedWidth
            )
        }
    }
}

@Composable
private fun AuthenticatedAetherShell(
    currentUserId: String,
    userEmail: String?,
    isExpandedWidth: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: AetherViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AetherViewModel(
                    repository = LauncherRepository(db, app),
                    aiRepository = AiRecommendationRepository(),
                    appContext = app,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val settingsState by vm.settingsState.collectAsStateWithLifecycle()
    val settings = (settingsState as? UiState.Success)?.data ?: LauncherSettings(userId = currentUserId)
    val accent = AetherAccent.safeValueOf(settings.themeName)
    val backupsState by vm.backupsState.collectAsStateWithLifecycle()
    val playlistsState by vm.playlistsState.collectAsStateWithLifecycle()
    val offlineTrackIds by vm.offlineTrackIds.collectAsStateWithLifecycle()
    val playback by vm.playbackState.collectAsStateWithLifecycle()
    val installedApps by vm.installedApps.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val volumeFraction by vm.volumeFraction.collectAsStateWithLifecycle()
    val brightnessFraction by vm.brightnessFraction.collectAsStateWithLifecycle()
    val dndEnabled by vm.dndEnabled.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
    val isOptimizing by vm.isOptimizing.collectAsStateWithLifecycle()

    var destination by remember { mutableStateOf(AetherDestination.HOME) }
    var drawerVisible by remember { mutableStateOf(false) }
    var controlCenterVisible by remember { mutableStateOf(false) }
    var lockScreenVisible by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    AetherTheme(accent = accent) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = ObsidianBase,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                bottomBar = {
                    if (!isExpandedWidth) {
                        NavigationBar(
                            containerColor = ObsidianBase.copy(alpha = 0.96f),
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            NavigationBarItem(
                                selected = destination == AetherDestination.HOME,
                                onClick = { destination = AetherDestination.HOME },
                                icon = { Icon(if (destination == AetherDestination.HOME) Icons.Rounded.Home else Icons.Outlined.Home, contentDescription = "Home") },
                                label = { Text("Home") },
                                modifier = Modifier.testTag("nav_home")
                            )
                            NavigationBarItem(
                                selected = destination == AetherDestination.MEDIA,
                                onClick = { destination = AetherDestination.MEDIA },
                                icon = { Icon(if (destination == AetherDestination.MEDIA) Icons.Rounded.GraphicEq else Icons.Outlined.GraphicEq, contentDescription = "Media") },
                                label = { Text("Media") },
                                modifier = Modifier.testTag("nav_media")
                            )
                            NavigationBarItem(
                                selected = destination == AetherDestination.SETTINGS,
                                onClick = { destination = AetherDestination.SETTINGS },
                                icon = { Icon(if (destination == AetherDestination.SETTINGS) Icons.Rounded.Settings else Icons.Outlined.Settings, contentDescription = "Settings") },
                                label = { Text("Settings") },
                                modifier = Modifier.testTag("nav_settings")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isExpandedWidth) {
                        NavigationRail(containerColor = ObsidianBase) {
                            NavigationRailItem(
                                selected = destination == AetherDestination.HOME,
                                onClick = { destination = AetherDestination.HOME },
                                icon = { Icon(if (destination == AetherDestination.HOME) Icons.Rounded.Home else Icons.Outlined.Home, contentDescription = "Home") },
                                label = { Text("Home") }
                            )
                            NavigationRailItem(
                                selected = destination == AetherDestination.MEDIA,
                                onClick = { destination = AetherDestination.MEDIA },
                                icon = { Icon(if (destination == AetherDestination.MEDIA) Icons.Rounded.GraphicEq else Icons.Outlined.GraphicEq, contentDescription = "Media") },
                                label = { Text("Media") }
                            )
                            NavigationRailItem(
                                selected = destination == AetherDestination.SETTINGS,
                                onClick = { destination = AetherDestination.SETTINGS },
                                icon = { Icon(if (destination == AetherDestination.SETTINGS) Icons.Rounded.Settings else Icons.Outlined.Settings, contentDescription = "Settings") },
                                label = { Text("Settings") }
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (destination) {
                            AetherDestination.HOME -> HomeScreen(
                                settings = settings,
                                playback = playback,
                                telemetry = telemetry,
                                installedApps = installedApps,
                                notifications = notifications,
                                dndEnabled = dndEnabled,
                                onOpenDrawer = { drawerVisible = true },
                                onOpenControlCenter = { controlCenterVisible = true },
                                onOpenLockScreen = { lockScreenVisible = true },
                                onOpenMedia = { destination = AetherDestination.MEDIA },
                                onOpenSettings = { destination = AetherDestination.SETTINGS },
                                onTogglePlay = vm.audioEngine::togglePlayPause,
                                onSkipNext = vm.audioEngine::skipNext,
                                onOptimizeRam = vm::optimizeRam,
                                onSendQuickReply = vm::sendQuickReply,
                                onDismissNotification = vm::dismissNotification
                            )

                            AetherDestination.MEDIA -> MediaPlayerScreen(
                                settings = settings,
                                playback = playback,
                                offlineTrackIds = offlineTrackIds,
                                playlistsState = playlistsState,
                                aiState = aiState,
                                onSelectTrack = vm::selectTrack,
                                onTogglePlay = vm.audioEngine::togglePlayPause,
                                onSeek = vm.audioEngine::seekTo,
                                onNext = vm.audioEngine::skipNext,
                                onPrevious = vm.audioEngine::skipPrevious,
                                onSetSleepTimer = vm.audioEngine::setSleepTimer,
                                onToggleOfflineTrack = vm::toggleOfflineTrack,
                                onImportLocalAudio = vm::importLocalAudio,
                                onSelectEqPreset = vm::applyEqPreset,
                                onUpdateEqBand = vm::updateEqBand,
                                onSetVisualizerStyle = vm::setVisualizerStyle,
                                onCreatePlaylist = vm::createPlaylist,
                                onTogglePlaylistOffline = vm::togglePlaylistOffline,
                                onAddTrackToPlaylist = vm::addTrackToPlaylist,
                                onDeletePlaylist = vm::deletePlaylist,
                                onRequestSmartPicks = vm::requestSmartRecommendations
                            )

                            AetherDestination.SETTINGS -> SettingsScreen(
                                userEmail = userEmail,
                                settings = settings,
                                backupsState = backupsState,
                                onSelectTheme = vm::setAccentTheme,
                                onSelectIconPack = vm::setIconPack,
                                onGridColumnsChange = vm::setGridColumns,
                                onSetAmbientDisplay = vm::setAmbientDisplay,
                                onSetShowTicker = vm::setShowTicker,
                                onSetLowRamMode = vm::setLowRamMode,
                                onSelectSwipeUp = vm::setSwipeUpAction,
                                onSelectSwipeDown = vm::setSwipeDownAction,
                                onSelectDoubleTap = vm::setDoubleTapAction,
                                onSaveBackup = vm::saveLayoutBackup,
                                onRestoreBackup = vm::restoreLayoutBackup,
                                onDeleteBackup = vm::deleteLayoutBackup,
                                onSignOut = {
                                    vm.audioEngine.pause()
                                    signOut(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }

            // Smooth App Drawer Overlay
            AnimatedVisibility(
                visible = drawerVisible,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
            ) {
                AppDrawerSheet(
                    apps = installedApps,
                    gridColumns = settings.gridColumns.toInt().coerceIn(3, 6),
                    iconPack = IconPackStyle.safeValueOf(settings.iconPack),
                    onDismiss = { drawerVisible = false },
                    onSelectTrack = vm::selectTrack,
                    onOpenMedia = { destination = AetherDestination.MEDIA },
                    onOpenSettings = { destination = AetherDestination.SETTINGS },
                    onOpenControlCenter = { controlCenterVisible = true },
                    onOpenLockScreen = { lockScreenVisible = true },
                    onOptimizeRam = vm::optimizeRam
                )
            }

            // Smooth Pull-Down Control Center Overlay
            AnimatedVisibility(
                visible = controlCenterVisible,
                enter = slideInVertically(
                    initialOffsetY = { -it / 2 },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut()
            ) {
                ControlCenterSheet(
                    settings = settings,
                    telemetry = telemetry,
                    isOptimizing = isOptimizing,
                    volumeFraction = volumeFraction,
                    brightnessFraction = brightnessFraction,
                    dndEnabled = dndEnabled,
                    onVolumeChange = vm::setVolume,
                    onBrightnessChange = vm::setBrightness,
                    onToggleDnd = vm::toggleDnd,
                    onToggleLowRam = vm::setLowRamMode,
                    onToggleAmbient = vm::setAmbientDisplay,
                    onSelectTheme = vm::setAccentTheme,
                    onOptimizeRam = vm::optimizeRam,
                    onDismiss = { controlCenterVisible = false }
                )
            }

            // Smooth Lock Screen & Ambient AOD Overlay
            AnimatedVisibility(
                visible = lockScreenVisible,
                enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
            ) {
                LockScreenOverlay(
                    playback = playback,
                    notifications = notifications,
                    telemetry = telemetry,
                    ambientDisplayEnabled = settings.ambientDisplay,
                    showTicker = settings.showTicker && !dndEnabled,
                    visualizerStyle = VisualizerStyle.safeValueOf(settings.visualizerStyle),
                    onTogglePlay = vm.audioEngine::togglePlayPause,
                    onNext = vm.audioEngine::skipNext,
                    onPrevious = vm.audioEngine::skipPrevious,
                    onSendReply = vm::sendQuickReply,
                    onUnlock = { lockScreenVisible = false }
                )
            }
        }
    }
}
