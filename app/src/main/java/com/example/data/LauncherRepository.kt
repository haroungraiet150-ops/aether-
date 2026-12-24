package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val Context.aetherDataStore by preferencesDataStore(name = "aether_offline_cache")

class LauncherRepository(
    private val db: FirebaseFirestore,
    private val appContext: Context,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        appContext = context.applicationContext
    )

    private val offlineTracksKey = stringSetPreferencesKey("offline_track_ids")

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeOfflineTrackIds(): Flow<Set<String>> =
        appContext.aetherDataStore.data.map { prefs ->
            prefs[offlineTracksKey] ?: setOf("nocturne", "solstice")
        }

    suspend fun toggleOfflineTrack(trackId: String): Set<String> {
        var result: Set<String> = emptySet()
        appContext.aetherDataStore.edit { prefs ->
            val current = (prefs[offlineTracksKey] ?: setOf("nocturne", "solstice")).toMutableSet()
            if (!current.add(trackId)) {
                current.remove(trackId)
            }
            prefs[offlineTracksKey] = current
            result = current
        }
        return result
    }

    fun observeSettings(userId: String): Flow<LauncherSettings?> = flow {
        val docRef = db.collection("users").document(userId)
            .collection("settings").document("current")
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            LauncherSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logIfActiveUser(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeBackups(userId: String): Flow<List<LayoutBackup>> = flow {
        val colRef = db.collection("users").document(userId).collection("backups")
        val path = colRef.path
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LayoutBackup::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfActiveUser(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePlaylists(userId: String): Flow<List<Playlist>> = flow {
        val colRef = db.collection("users").document(userId).collection("playlists")
        val path = colRef.path
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Playlist::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfActiveUser(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private fun logIfActiveUser(
        error: Throwable,
        userId: String,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        if (auth.currentUser?.uid == userId) {
            handleFirestoreError(firestoreError ?: error, op, path)
        }
    }

    suspend fun ensureDefaultSettings(userId: String): Result<Unit> {
        val docRef = db.collection("users").document(userId)
            .collection("settings").document("current")
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed." }
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "themeName" to AetherAccent.AURORA.name,
                    "iconPack" to IconPackStyle.MINIMAL.name,
                    "gridColumns" to 4L,
                    "ambientDisplay" to true,
                    "showTicker" to true,
                    "lowRamMode" to false,
                    "swipeUpAction" to SwipeUpAction.APP_DRAWER.name,
                    "swipeDownAction" to SwipeDownAction.CONTROL_CENTER.name,
                    "doubleTapAction" to DoubleTapAction.LOCK_SCREEN.name,
                    "eqPreset" to EqPreset.STUDIO.name,
                    "eqBands" to listOf(0L, 0L, 0L, 0L, 0L),
                    "visualizerStyle" to VisualizerStyle.BARS.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(userId: String, updates: Map<String, Any>): Result<Unit> {
        val docRef = db.collection("users").document(userId)
            .collection("settings").document("current")
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed." }
            val existing = docRef.get().await()
            if (!existing.exists()) {
                ensureDefaultSettings(uid)
            }
            val safeUpdates = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createBackup(
        userId: String,
        label: String,
        settings: LauncherSettings
    ): Result<Unit> {
        val colRef = db.collection("users").document(userId).collection("backups")
        var docPath = colRef.path
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed." }
            val cleanLabel = label.trim().take(60)
            require(cleanLabel.isNotEmpty()) { "Backup name cannot be empty." }
            val docRef = colRef.document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "label" to cleanLabel,
                "themeName" to settings.themeName,
                "iconPack" to settings.iconPack,
                "gridColumns" to settings.gridColumns.coerceIn(3L, 6L),
                "ambientDisplay" to settings.ambientDisplay,
                "showTicker" to settings.showTicker,
                "lowRamMode" to settings.lowRamMode,
                "swipeUpAction" to settings.swipeUpAction,
                "swipeDownAction" to settings.swipeDownAction,
                "doubleTapAction" to settings.doubleTapAction,
                "eqPreset" to settings.eqPreset,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun restoreBackup(userId: String, backup: LayoutBackup): Result<Unit> {
        val preset = EqPreset.safeValueOf(backup.eqPreset)
        return updateSettings(
            userId = userId,
            updates = mapOf(
                "themeName" to backup.themeName,
                "iconPack" to backup.iconPack,
                "gridColumns" to backup.gridColumns.coerceIn(3L, 6L),
                "ambientDisplay" to backup.ambientDisplay,
                "showTicker" to backup.showTicker,
                "lowRamMode" to backup.lowRamMode,
                "swipeUpAction" to backup.swipeUpAction,
                "swipeDownAction" to backup.swipeDownAction,
                "doubleTapAction" to backup.doubleTapAction,
                "eqPreset" to preset.name,
                "eqBands" to preset.bands.map { it.toLong() }
            )
        )
    }

    suspend fun deleteBackup(userId: String, backupId: String): Result<Unit> {
        val docRef = db.collection("users").document(userId)
            .collection("backups").document(backupId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed." }
            require(backupId.isNotBlank()) { "Invalid backup ID." }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createPlaylist(
        userId: String,
        name: String,
        mood: String,
        trackIds: List<String>,
        offline: Boolean = false
    ): Result<Unit> {
        val colRef = db.collection("users").document(userId).collection("playlists")
        var docPath = colRef.path
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed." }
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Playlist name cannot be empty." }
            val docRef = colRef.document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "mood" to mood.trim().take(40),
                "trackIds" to trackIds.distinct().take(50),
                "offline" to offline,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePlaylistOffline(
        userId: String,
        playlistId: String,
        offline: Boolean
    ): Result<Unit> {
        val docRef = db.collection("users").document(userId)
            .collection("playlists").document(playlistId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed." }
            docRef.update(
                mapOf(
                    "offline" to offline,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addTrackToPlaylist(
        userId: String,
        playlist: Playlist,
        trackId: String
    ): Result<Unit> {
        val docRef = db.collection("users").document(userId)
            .collection("playlists").document(playlist.id)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed." }
            val updated = (playlist.trackIds + trackId).distinct().take(50)
            docRef.update(
                mapOf(
                    "trackIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(userId: String, playlistId: String): Result<Unit> {
        val docRef = db.collection("users").document(userId)
            .collection("playlists").document(playlistId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed." }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
