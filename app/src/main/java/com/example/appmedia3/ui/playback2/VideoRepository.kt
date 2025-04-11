package com.example.appmedia3.ui.playback2

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Repository cung cấp dữ liệu video cho ứng dụng
 */
class VideoRepository {

    /**
     * Lấy thông tin của video từ ID
     */
    suspend fun getVideoById(videoId: String): VideoItem? = withContext(Dispatchers.IO) {
        // Trong thực tế, sẽ lấy dữ liệu từ API hoặc cơ sở dữ liệu
        // Đây là mẫu dữ liệu giả
        return@withContext sampleVideos.find { it.id == videoId }
    }

    /**
     * Tìm kiếm video theo từ khóa
     */
    suspend fun searchVideos(query: String): List<VideoItem> = withContext(Dispatchers.IO) {
        // Trong thực tế, sẽ gọi API tìm kiếm
        // Đây là mẫu dữ liệu giả
        return@withContext sampleVideos.filter {
            it.title.contains(query, ignoreCase = true) ||
                    it.description.contains(query, ignoreCase = true)
        }
    }

    /**
     * Lấy danh sách video theo loại
     */
    suspend fun getVideosByCategory(category: String): List<VideoItem> = withContext(Dispatchers.IO) {
        // Trong thực tế, sẽ lấy dữ liệu từ API hoặc cơ sở dữ liệu
        // Đây là mẫu dữ liệu giả
        return@withContext sampleVideos
    }

    /**
     * Lấy danh sách video đã tải về
     */
    suspend fun getOfflineVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        // Trong thực tế, sẽ lấy danh sách video từ bộ nhớ cục bộ
        return@withContext sampleVideos.filter { it.isOffline }
    }

    /**
     * Lưu video để xem offline
     */
    suspend fun saveVideoForOffline(videoItem: VideoItem, videoFile: File): VideoItem = withContext(Dispatchers.IO) {
        // Trong thực tế, sẽ lưu video vào bộ nhớ cục bộ và cập nhật cơ sở dữ liệu
        return@withContext videoItem.copy(
            videoUrl = videoFile.absolutePath,
            isOffline = true
        )
    }

    /**
     * Xóa video đã tải
     */
    suspend fun deleteOfflineVideo(videoId: String): Boolean = withContext(Dispatchers.IO) {
        // Trong thực tế, sẽ xóa file và cập nhật cơ sở dữ liệu
        return@withContext true
    }

    // Dữ liệu mẫu để test
    private val sampleVideos = listOf(
        VideoItem(
            id = "1",
            title = "Big Buck Bunny",
            description = "Big Buck Bunny movie from the Blender Foundation",
            author = "Blender Foundation",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            thumbnailUrl = "https://peach.blender.org/wp-content/uploads/bbb-splash.png",
            duration = 596000
        ),
        VideoItem(
            id = "2",
            title = "Elephant Dream",
            description = "The first Blender Foundation movie",
            author = "Blender Foundation",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            thumbnailUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e8/Elephants_Dream_poster.jpg/1200px-Elephants_Dream_poster.jpg",
            duration = 653000
        ),
        VideoItem(
            id = "3",
            title = "Sintel",
            description = "Third Blender Foundation movie",
            author = "Blender Foundation",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
            thumbnailUrl = "https://durian.blender.org/wp-content/uploads/2010/06/09.jpg",
            duration = 888000
        ),
        VideoItem(
            id = "4",
            title = "Tears of Steel",
            description = "Mango project from the Blender Foundation",
            author = "Blender Foundation",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            thumbnailUrl = "https://mango.blender.org/wp-content/uploads/2012/09/01_thom_celia_bridge.jpg",
            duration = 734000
        ),
        VideoItem(
            id = "5",
            title = "HLS Stream Example",
            description = "Streaming example with HLS format",
            author = "Test",
            videoUrl = "https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8",
            thumbnailUrl = "https://durian.blender.org/wp-content/uploads/2010/06/09.jpg",
            duration = 888000
        )
    )
}