package com.example.appmedia3.ui.playback2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel cho màn hình phát video
 */
class VideoPlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val videoRepository = VideoRepository()

    // State flows
    private val _currentVideo = MutableStateFlow<VideoItem?>(null)
    val currentVideo: StateFlow<VideoItem?> = _currentVideo.asStateFlow()

    private val _playerState = MutableStateFlow<PlayerState>(PlayerState.Idle)
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    private val _isInPipMode = MutableStateFlow(false)
    val isInPipMode: StateFlow<Boolean> = _isInPipMode.asStateFlow()

    private val _videoList = MutableStateFlow<List<VideoItem>>(emptyList())
    val videoList: StateFlow<List<VideoItem>> = _videoList.asStateFlow()

    /**
     * Cập nhật video hiện tại
     */
    fun setCurrentVideo(video: VideoItem) {
        _currentVideo.value = video
    }

    /**
     * Cập nhật trạng thái player
     */
    fun setPlayerState(state: PlayerState) {
        _playerState.value = state
    }

    /**
     * Cập nhật chế độ PiP
     */
    fun setInPipMode(isInPipMode: Boolean) {
        _isInPipMode.value = isInPipMode
    }

    /**
     * Cập nhật danh sách phát
     */
    fun setVideoList(videos: List<VideoItem>) {
        _videoList.value = videos
    }

    /**
     * Tải video từ ID
     */
    fun loadVideoById(videoId: String) {
        viewModelScope.launch {
            try {
                val video = videoRepository.getVideoById(videoId)
                _currentVideo.value = video
            } catch (e: Exception) {
                // Xử lý lỗi
            }
        }
    }

    /**
     * Tải danh sách video dựa trên query
     */
    fun loadVideosByQuery(query: String) {
        viewModelScope.launch {
            try {
                val videos = videoRepository.searchVideos(query)
                _videoList.value = videos
            } catch (e: Exception) {
                // Xử lý lỗi
            }
        }
    }

    /**
     * Tải danh sách video đã tải về
     */
    fun loadOfflineVideos() {
        viewModelScope.launch {
            try {
                val videos = videoRepository.getOfflineVideos()
                _videoList.value = videos
            } catch (e: Exception) {
                // Xử lý lỗi
            }
        }
    }
}