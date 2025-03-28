package com.example.appmedia3.service

import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player

data class PlaybackState(
    val playbackState: Int = Player.STATE_IDLE,
    val isPlaying: Boolean = false,
    val currentMediaItem: MediaItem? = null,
    val currentPosition: Long = 0L,
    val bufferedPosition: Long = 0L,
    val duration: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val playWhenReady: Boolean = true,
    val playbackError: PlaybackException? = null
)