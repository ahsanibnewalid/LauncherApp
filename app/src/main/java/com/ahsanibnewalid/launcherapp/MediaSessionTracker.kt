package com.ahsanibnewalid.launcherapp

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaSessionUiState(
    val packageName: String,
    val title: String,
    val artist: String,
    val album: String,
    val artwork: ImageBitmap?,
    val playing: Boolean,
    val controller: MediaController
)

class MediaSessionTracker(context: Context) {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val handler = Handler(Looper.getMainLooper())
    private val mutableState = MutableStateFlow<MediaSessionUiState?>(null)
    val state: StateFlow<MediaSessionUiState?> = mutableState.asStateFlow()
    private var listening = false
    private var activeController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) { publish(activeController) }
        override fun onPlaybackStateChanged(state: PlaybackState?) { publish(activeController) }
        override fun onSessionDestroyed() { refresh() }
    }

    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        chooseController(controllers.orEmpty())
    }

    fun start() {
        if (listening) return
        listening = true
        try {
            manager.addOnActiveSessionsChangedListener(
                sessionsChanged,
                ComponentName(appContext, LauncherNotificationService::class.java),
                handler
            )
            refresh()
        } catch (_: SecurityException) {
            mutableState.value = null
        } catch (_: RuntimeException) {
            mutableState.value = null
        }
    }

    fun stop() {
        if (!listening) return
        listening = false
        runCatching { manager.removeOnActiveSessionsChangedListener(sessionsChanged) }
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
        mutableState.value = null
    }

    fun playPause() {
        val controller = activeController ?: return
        if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) controller.transportControls.pause()
        else controller.transportControls.play()
    }

    fun next() { activeController?.transportControls?.skipToNext() }
    fun previous() { activeController?.transportControls?.skipToPrevious() }

    private fun refresh() {
        if (!listening) return
        try {
            chooseController(manager.getActiveSessions(ComponentName(appContext, LauncherNotificationService::class.java)))
        } catch (_: SecurityException) {
            mutableState.value = null
        } catch (_: RuntimeException) {
            mutableState.value = null
        }
    }

    private fun chooseController(controllers: List<MediaController>) {
        val selected = controllers.firstOrNull {
            val state = it.playbackState?.state
            state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_PAUSED ||
                state == PlaybackState.STATE_BUFFERING
        } ?: controllers.firstOrNull()
        if (selected?.sessionToken != activeController?.sessionToken) {
            activeController?.unregisterCallback(controllerCallback)
            activeController = selected
            selected?.registerCallback(controllerCallback, handler)
        }
        publish(selected)
    }

    private fun publish(controller: MediaController?) {
        if (controller == null) {
            mutableState.value = null
            return
        }
        val metadata = controller.metadata
        val playback = controller.playbackState
        val rawArtwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val artwork = rawArtwork?.let { source ->
            runCatching {
                val ratio = minOf(1f, 192f / maxOf(source.width, source.height).coerceAtLeast(1))
                Bitmap.createScaledBitmap(
                    source,
                    (source.width * ratio).toInt().coerceAtLeast(1),
                    (source.height * ratio).toInt().coerceAtLeast(1),
                    true
                ).asImageBitmap()
            }.getOrNull()
        }
        mutableState.value = MediaSessionUiState(
            packageName = controller.packageName,
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
            album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty(),
            artwork = artwork,
            playing = playback?.state == PlaybackState.STATE_PLAYING,
            controller = controller
        )
    }
}
