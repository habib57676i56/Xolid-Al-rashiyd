package com.example.media

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.Lecture
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "KhutabPlayerCtrl"

enum class VideoQualityOption(val label: String, val maxHeight: Int) {
    AUTO("Auto", Int.MAX_VALUE),
    HD_1080("1080p", 1080),
    HD_720("720p", 720),
    SD_480("480p", 480),
    LOW_360("360p", 360)
}

data class PlayerUiState(
    val activeLecture: Lecture? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val selectedQuality: VideoQualityOption = VideoQualityOption.AUTO,
    val isOfflineFile: Boolean = false,
    val errorMessage: String? = null
)

class KhutabPlayerController(
    private val context: Context,
    private val onProgressPersist: (Lecture, Long, Long) -> Unit = { _, _, _ -> }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionTickerJob: Job? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val _playerFlow = MutableStateFlow<Player?>(null)
    val playerFlow: StateFlow<Player?> = _playerFlow.asStateFlow()

    val playerOrNull: Player?
        get() = mediaController

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, KhutabPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val controller = future.get()
                mediaController = controller
                _playerFlow.value = controller
                attachListener(controller)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to connect MediaController", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun attachListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(
                    isPlaying = isPlaying,
                    currentPositionMs = controller.currentPosition.coerceAtLeast(0L),
                    durationMs = controller.duration.coerceAtLeast(0L)
                )
                if (isPlaying) startTicker() else stopTickerAndPersist()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _state.value = _state.value.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = controller.duration.coerceAtLeast(0L)
                )
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "Playback error", error)
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = error.localizedMessage ?: "Unable to stream media."
                )
            }
        })
    }

    fun playLecture(
        lecture: Lecture,
        localFilePath: String? = null,
        resumePositionMs: Long = 0L
    ) {
        connect()
        val offlineFile = localFilePath?.let { File(it) }?.takeIf { it.exists() }
        val normalizedVideo = MediaMetadataHelper.normalizeDirectVideoUrl(lecture.videoUrl)
        val streamUri: Uri? = when {
            offlineFile != null -> Uri.fromFile(offlineFile)
            !normalizedVideo.isNullOrBlank() -> Uri.parse(normalizedVideo)
            !lecture.audioUrl.isNullOrBlank() -> Uri.parse(lecture.audioUrl)
            else -> null
        }

        _state.value = _state.value.copy(
            activeLecture = lecture,
            isOfflineFile = offlineFile != null,
            errorMessage = null,
            currentPositionMs = resumePositionMs
        )

        if (streamUri == null) {
            mediaController?.run {
                pause()
                clearMediaItems()
            }
            if (lecture.youtubeVideoId.isNullOrBlank()) {
                _state.value = _state.value.copy(errorMessage = "No playable audio or video URL attached to this item.")
            }
            return
        }

        val controller = mediaController ?: run {
            scope.launch {
                delay(350)
                mediaController?.let { startMediaItem(it, lecture, streamUri, resumePositionMs) }
            }
            return
        }
        startMediaItem(controller, lecture, streamUri, resumePositionMs)
    }

    private fun startMediaItem(
        controller: MediaController,
        lecture: Lecture,
        uri: Uri,
        resumePositionMs: Long
    ) {
        val metadata = MediaMetadata.Builder()
            .setTitle(lecture.title.ifBlank { lecture.arabicTitle })
            .setArtist(lecture.scholarName.ifBlank { lecture.scholarArabicName })
            .build()
        val item = MediaItem.Builder()
            .setMediaId(lecture.id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()

        controller.setMediaItem(item)
        controller.prepare()
        if (resumePositionMs > 2000L) {
            controller.seekTo(resumePositionMs)
        }
        controller.play()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        _state.value = _state.value.copy(currentPositionMs = positionMs.coerceAtLeast(0L))
    }

    fun skipBy(deltaMs: Long) {
        val controller = mediaController ?: return
        val target = (controller.currentPosition + deltaMs).coerceIn(0L, controller.duration.coerceAtLeast(0L))
        seekTo(target)
    }

    fun setPlaybackSpeed(speed: Float) {
        val controller = mediaController ?: return
        controller.setPlaybackSpeed(speed)
        _state.value = _state.value.copy(playbackSpeed = speed)
    }

    fun setVideoQuality(quality: VideoQualityOption) {
        val controller = mediaController ?: return
        val paramsBuilder = controller.trackSelectionParameters.buildUpon()
        if (quality == VideoQualityOption.AUTO) {
            paramsBuilder.clearVideoSizeConstraints()
        } else {
            paramsBuilder.setMaxVideoSize(Int.MAX_VALUE, quality.maxHeight)
        }
        controller.trackSelectionParameters = paramsBuilder.build()
        _state.value = _state.value.copy(selectedQuality = quality)
    }

    private fun startTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            var tickCount = 0
            while (isActive) {
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.coerceAtLeast(0L)
                    _state.value = _state.value.copy(currentPositionMs = pos, durationMs = dur)
                    if (tickCount % 5 == 0) {
                        _state.value.activeLecture?.let { onProgressPersist(it, pos, dur) }
                    }
                }
                tickCount++
                delay(1000L)
            }
        }
    }

    private fun stopTickerAndPersist() {
        positionTickerJob?.cancel()
        val s = _state.value
        s.activeLecture?.let { onProgressPersist(it, s.currentPositionMs, s.durationMs) }
    }

    fun release() {
        stopTickerAndPersist()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        _playerFlow.value = null
    }
}
