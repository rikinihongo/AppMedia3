package com.example.appmedia3.service

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import com.example.appmedia3.util.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaPlayerControllerImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : MediaPlayerController {

    private val playerJob = Job()
    private val playerScope = CoroutineScope(Dispatchers.Main + playerJob)

    private val _playbackState = MutableStateFlow(PlaybackState())
    override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    override val player: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()
        .also {
            it.addListener(playerListener)
        }

    override var mediaSession: MediaSession? = null

    init {
        updatePlaybackState()
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            updatePlaybackState()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updatePlaybackState()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            updatePlaybackState()
        }
    }

    private fun updatePlaybackState() {
        playerScope.launch {
            _playbackState.value = PlaybackState(
                playbackState = player.playbackState,
                isPlaying = player.isPlaying,
                currentMediaItem = player.currentMediaItem,
                currentPosition = player.currentPosition,
                bufferedPosition = player.bufferedPosition,
                duration = player.duration,
                playbackSpeed = player.playbackParameters.speed,
                playWhenReady = player.playWhenReady,
                playbackError = player.playerError
            )
        }
    }

    override fun setMediaItems(mediaItems: List<MediaItem>, startIndex: Int, startPositionMs: Long) {
        player.setMediaItems(mediaItems, startIndex, startPositionMs)
        player.prepare()
    }

    override fun setMediaItem(mediaItem: MediaItem, startPositionMs: Long) {
        player.setMediaItem(mediaItem, startPositionMs)
        player.prepare()
    }

    override fun play() {
        player.play()
    }

    override fun pause() {
        player.pause()
    }

    override fun seekTo(positionMs: Long) {
        player.seekTo(positionMs)
    }

    override fun seekTo(windowIndex: Int, positionMs: Long) {
        player.seekTo(windowIndex, positionMs)
    }

    override fun seekForward() {
        seekTo(player.currentPosition + Constants.SEEK_FORWARD_MS)
    }

    override fun seekBackward() {
        seekTo((player.currentPosition - Constants.SEEK_BACKWARD_MS).coerceAtLeast(0))
    }

    override fun setPlaybackSpeed(speed: Float) {
        player.setPlaybackSpeed(speed)
    }

    override fun nextTrack() {
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        }
    }

    override fun previousTrack() {
        if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        }
    }

    override fun release() {
        playerJob.cancel()
        mediaSession?.release()
        mediaSession = null
        player.release()
    }

    override fun getPosition(): Long = player.currentPosition

    override fun getDuration(): Long = player.duration

    override fun isPlaying(): Boolean = player.isPlaying
}