package com.omniverselabs.aura_launcher.data

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaPlayerState(
    val hasActiveSession: Boolean = false,
    val title: String = "Nothing playing",
    val artist: String = "Tap to open music",
    val albumArt: ImageBitmap? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 1L,
    val packageName: String? = null
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

class MediaControllerManager(private val context: Context) {
    private val sessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val listenerComponent =
        ComponentName(context, AuraMediaNotificationListener::class.java)

    private var activeController: MediaController? = null
    private val _state = MutableStateFlow(MediaPlayerState())
    val state: StateFlow<MediaPlayerState> = _state.asStateFlow()

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = refreshFromController()
        override fun onPlaybackStateChanged(state: PlaybackState?) = refreshFromController()
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindController(controllers?.firstOrNull())
    }

    fun hasNotificationAccess(): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return enabled.contains(context.packageName)
    }

    fun startObserving() {
        if (!hasNotificationAccess()) return
        runCatching {
            val controllers = sessionManager?.getActiveSessions(listenerComponent)
            bindController(controllers?.firstOrNull())
            sessionManager?.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent)
        }
    }

    fun stopObserving() {
        runCatching {
            activeController?.unregisterCallback(controllerCallback)
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        }
        activeController = null
    }

    fun togglePlayPause() {
        val ctrl = activeController ?: return
        val isPlaying = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
        if (isPlaying) ctrl.transportControls.pause() else ctrl.transportControls.play()
    }

    fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    private fun bindController(controller: MediaController?) {
        activeController?.unregisterCallback(controllerCallback)
        activeController = controller
        controller?.registerCallback(controllerCallback)
        refreshFromController()
    }

    private fun refreshFromController() {
        val ctrl = activeController
        if (ctrl == null) {
            _state.value = MediaPlayerState(hasActiveSession = false)
            return
        }
        val meta = ctrl.metadata
        val pb = ctrl.playbackState
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Playing"
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val art: Bitmap? = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(1L) ?: 1L
        val position = pb?.position?.coerceAtLeast(0L) ?: 0L
        val playing = pb?.state == PlaybackState.STATE_PLAYING

        _state.value = MediaPlayerState(
            hasActiveSession = true,
            title = title,
            artist = artist,
            albumArt = art?.asImageBitmap(),
            isPlaying = playing,
            positionMs = position,
            durationMs = duration,
            packageName = ctrl.packageName
        )
    }
}
