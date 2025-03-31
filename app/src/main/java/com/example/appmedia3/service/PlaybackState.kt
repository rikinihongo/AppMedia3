package com.example.appmedia3.service

/**
 * Đại diện cho trạng thái phát
 */
data class PlaybackState(
    val isPlaying: Boolean = false,
    val currentPosition: Long = 0L,
    val bufferedPosition: Long = 0L,
    val duration: Long = 0L,
    val isBuffering: Boolean = false,
    val playWhenReady: Boolean = true
)

/*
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
)*/
