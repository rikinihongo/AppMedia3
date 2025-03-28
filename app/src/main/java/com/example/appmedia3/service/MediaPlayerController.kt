package com.example.appmedia3.service

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import kotlinx.coroutines.flow.StateFlow

interface MediaPlayerController {
    val player: Player
    val mediaSession: MediaSession?
    val playbackState: StateFlow<PlaybackState>

    fun setMediaItems(mediaItems: List<MediaItem>, startIndex: Int = 0, startPositionMs: Long = 0)
    fun setMediaItem(mediaItem: MediaItem, startPositionMs: Long = 0)
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun seekTo(windowIndex: Int, positionMs: Long)
    fun seekForward()
    fun seekBackward()
    fun setPlaybackSpeed(speed: Float)
    fun nextTrack()
    fun previousTrack()
    fun release()
    fun getPosition(): Long
    fun getDuration(): Long
    fun isPlaying(): Boolean
}