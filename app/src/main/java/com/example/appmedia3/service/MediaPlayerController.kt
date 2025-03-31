package com.example.appmedia3.service

import androidx.media3.common.MediaItem
import androidx.media3.common.Tracks
import com.example.appmedia3.domain.model.Video
import com.example.appmedia3.domain.model.VideoQuality
import kotlinx.coroutines.flow.StateFlow

/**
 * Interface định nghĩa các chức năng điều khiển trình phát media
 */
interface MediaPlayerController {
    // State flow quan sát trạng thái hiện tại
    val playbackState: StateFlow<PlaybackState>

    // Thông tin video hiện tại
    val currentVideo: StateFlow<Video?>

    // Tracks của player
    val currentTracks: StateFlow<Tracks>

    // Danh sách chất lượng video có sẵn
    val availableVideoQualities: StateFlow<List<VideoQuality>>

    // Chất lượng video hiện tại
    val selectedVideoQuality: StateFlow<VideoQuality?>

    // Các tốc độ phát có sẵn
    val availablePlaybackSpeeds: List<Float>

    // Tốc độ phát hiện tại
    val currentPlaybackSpeed: StateFlow<Float>

    // Các phương thức điều khiển
    fun play(video: Video)
    fun play(mediaItem: MediaItem)
    fun resume()
    fun pause()
    fun stop()
    fun seekTo(positionMs: Long)
    fun seekForward()
    fun seekBackward()
    fun setPlaybackSpeed(speed: Float)
    fun selectVideoTrack(trackIndex: Int)
    fun togglePlayPause()
    fun release()
    fun downloadVideo(video: Video)
    fun getDownloadedVideos(): List<Video>
    fun isVideoDownloaded(videoId: String): Boolean
    fun deleteDownloadedVideo(videoId: String)
    fun enterPictureInPictureMode()

    // Lấy danh sách chất lượng video hiện có
    fun getVideoQualities(): List<VideoQuality>
}


/*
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
}*/
