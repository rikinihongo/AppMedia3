package com.example.appmedia3.ui.playback

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import androidx.media3.ui.PlayerView
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Lớp quản lý phát video, tích hợp với MediaSession và hỗ trợ các tính năng nâng cao
 * - Phát video từ URL online và offline
 * - Giám sát và điều khiển phát video
 * - Hỗ trợ background playback
 * - Cấu trúc mô-đun, dễ mở rộng
 * - Tích hợp với vòng đời của Activity/Fragment
 */
class VideoPlayerManager(
    private val context: Context,
    private val playerView: PlayerView
) : DefaultLifecycleObserver {

    companion object {
        private const val TAG = "VideoPlayerManager"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private var currentVideoUrl: String? = null
    private var currentVideoTitle: String? = null
    private var isCurrentVideoOnline: Boolean = true

    private var playerListener: Player.Listener? = null
    private var playbackStateListener: PlaybackStateListener? = null

    interface PlaybackStateListener {
        fun onPlaybackStateChanged(state: Int)
        fun onIsPlayingChanged(isPlaying: Boolean)
        fun onPlaybackError(errorMessage: String)
        fun onPlaybackEnded()
        fun onVideoSizeChanged(width: Int, height: Int)
    }

    fun initialize() {
        Log.d(TAG, "Initializing VideoPlayerManager")
        scope.launch {
            connectToMediaSession()
        }
    }

    private suspend fun connectToMediaSession() {
        withContext(Dispatchers.Main) {
            try {
                val sessionToken = SessionToken(context, ComponentName(context, VideoPlaybackService::class.java))
                controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()

                controllerFuture?.addListener({
                    mediaController = controllerFuture?.get()
                    mediaController?.let { controller ->
                        playerView.player = controller
                        setupPlayerListeners()
                        Log.d(TAG, "MediaController connected successfully")
                        resumePlaybackIfNeeded()
                    }
                }, ContextCompat.getMainExecutor(context)) // Chạy callback trên main thread an toàn
            } catch (e: Exception) {
                Log.e(TAG, "Failed to connect to MediaSession", e)
            }
        }
    }

    private fun resumePlaybackIfNeeded() {
        currentVideoUrl?.let { url ->
            if (mediaController?.currentMediaItem == null) {
                playVideo(url, currentVideoTitle ?: "Video", isCurrentVideoOnline)
            }
        }
    }

    private fun setupPlayerListeners() {
        mediaController?.let { controller ->
            playerListener?.let { controller.removeListener(it) }
            playerListener = object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    Log.d(TAG, "Playback state changed: $state")
                    playbackStateListener?.onPlaybackStateChanged(state)
                    if (state == Player.STATE_ENDED) playbackStateListener?.onPlaybackEnded()
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    Log.d(TAG, "IsPlaying changed: $isPlaying")
                    playbackStateListener?.onIsPlayingChanged(isPlaying)
                }

                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    Log.d(TAG, "Video size changed: ${videoSize.width}x${videoSize.height}")
                    playbackStateListener?.onVideoSizeChanged(videoSize.width, videoSize.height)
                }

                override fun onPlayerError(error: PlaybackException) {
                    Log.e(TAG, "Player error: ${error.message}")
                    playbackStateListener?.onPlaybackError(error.message ?: "Unknown error")
                }
            }
            controller.addListener(playerListener!!)
        }
    }

    fun setPlaybackStateListener(listener: PlaybackStateListener) {
        playbackStateListener = listener
    }

    fun playVideo(
        videoUrl: String,
        videoTitle: String = "Video",
        isOnline: Boolean = true,
        startPosition: Long = C.TIME_UNSET,
        playWhenReady: Boolean = true
    ) {
        Log.d(TAG, "Playing video: $videoUrl, isOnline: $isOnline")
        currentVideoUrl = videoUrl
        currentVideoTitle = videoTitle
        isCurrentVideoOnline = isOnline

        scope.launch {
            if (mediaController == null) {
                startVideoPlaybackService(videoUrl, videoTitle, isOnline, startPosition)
                return@launch
            }

            val uri = Uri.parse(videoUrl)
            val mediaItem = MediaItem.Builder()
                .setUri(uri)
                .setMediaId(videoUrl)
                .build()

            mediaController?.let { controller ->
                controller.setMediaItem(mediaItem)
                if (startPosition != C.TIME_UNSET) controller.seekTo(startPosition)
                controller.prepare()
                controller.playWhenReady = playWhenReady
            }
        }
    }

    private suspend fun startVideoPlaybackService(
        videoUrl: String,
        videoTitle: String,
        isOnline: Boolean,
        startPosition: Long
    ) {
        val intent = Intent(context, VideoPlaybackService::class.java).apply {
            putExtra(VideoPlaybackService.PARAM_VIDEO_URL, videoUrl)
            putExtra(VideoPlaybackService.PARAM_VIDEO_TITLE, videoTitle)
            putExtra(VideoPlaybackService.PARAM_IS_ONLINE, isOnline)
            putExtra(VideoPlaybackService.PARAM_POSITION, startPosition)
        }
        context.startService(intent)

        // Đợi service sẵn sàng
        withContext(Dispatchers.IO) {
            while (mediaController == null && controllerFuture?.isDone != true) {
                delay(100) // Đợi tối đa 500ms
            }
        }
        connectToMediaSession()
    }

    fun validateLocalVideoFile(videoPath: String): Boolean {
        if (videoPath.startsWith("http")) return true
        val file = File(videoPath)
        return file.exists() && file.canRead()
    }

    // Các hàm điều khiển khác giữ nguyên, chỉ thêm kiểm tra null
    fun togglePlayPause() {
        mediaController?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    fun pause() = mediaController?.pause()
    fun play() = mediaController?.play()
    fun stop() {
        mediaController?.stop()
        releasePlayer()
    }

    fun seekTo(positionMs: Long) = mediaController?.seekTo(positionMs)
    fun fastForward(durationMs: Long = 10000) {
        mediaController?.let { it.seekTo(it.currentPosition + durationMs) }
    }
    fun rewind(durationMs: Long = 10000) {
        mediaController?.let { it.seekTo((it.currentPosition - durationMs).coerceAtLeast(0)) }
    }

    fun getCurrentDuration(): Long = mediaController?.duration ?: 0
    fun getCurrentPosition(): Long = mediaController?.currentPosition ?: 0
    fun getBufferedPosition(): Long = mediaController?.bufferedPosition ?: 0
    fun isPlaying(): Boolean = mediaController?.isPlaying ?: false
    fun isBuffering(): Boolean = mediaController?.playbackState == Player.STATE_BUFFERING
    fun getPlaybackState(): Int = mediaController?.playbackState ?: Player.STATE_IDLE
    fun isInitialized(): Boolean = mediaController != null

    private fun releasePlayer() {
        mediaController?.let { controller ->
            playerListener?.let { controller.removeListener(it) }
        }
        playerListener = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    override fun onDestroy(owner: LifecycleOwner) {
        releasePlayer()
        scope.cancel()
    }
}