package com.example.appmedia3.domain.model

data class Video(
    val id: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String,
    val videoUrl: String,
    val duration: Long, // Thời lượng tính bằng mili giây
    val format: VideoFormat,
    val availableResolutions: List<VideoResolution>
)

enum class VideoFormat {
    MP4, HLS
}

enum class VideoResolution(val height: Int) {
    SD(480),
    HD(720),
    FULL_HD(1080),
    ULTRA_HD(2160)
}

// Lớp chứa các setting cho player
data class PlayerSettings(
    val playbackSpeed: Float = 1.0f,
    val selectedResolution: VideoResolution = VideoResolution.HD,
    val autoPlay: Boolean = true,
    val seekIncrement: Long = 10000, // 10 giây
    val enableSubtitles: Boolean = true
)

// Mock data để test
object MockDataProvider {
    fun getVideos(): List<Video> {
        return listOf(
            Video(
                id = "1",
                title = "Big Buck Bunny",
                description = "Big Buck Bunny là một bộ phim hoạt hình ngắn được sản xuất bởi Blender Foundation",
                thumbnailUrl = "https://peach.blender.org/wp-content/uploads/title_anouncement.jpg",
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                duration = 596000, // 9:56
                format = VideoFormat.MP4,
                availableResolutions = listOf(VideoResolution.SD, VideoResolution.HD)
            ),
            Video(
                id = "2",
                title = "Elephants Dream",
                description = "Elephants Dream là bộ phim hoạt hình ngắn 3D đầu tiên được sản xuất bởi Blender Foundation",
                thumbnailUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/d/d1/Elephants_Dream_poster.jpg/800px-Elephants_Dream_poster.jpg",
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                duration = 653000, // 10:53
                format = VideoFormat.MP4,
                availableResolutions = listOf(VideoResolution.SD, VideoResolution.HD, VideoResolution.FULL_HD)
            ),
            Video(
                id = "3",
                title = "Sintel",
                description = "Sintel là bộ phim hoạt hình ngắn 3D được sản xuất bởi Blender Foundation",
                thumbnailUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/2/29/Sintel_poster.jpg/800px-Sintel_poster.jpg",
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                duration = 888000, // 14:48
                format = VideoFormat.MP4,
                availableResolutions = listOf(VideoResolution.SD, VideoResolution.HD, VideoResolution.FULL_HD)
            ),
            Video(
                id = "4",
                title = "HLS Stream Example",
                description = "Ví dụ về HLS streaming",
                thumbnailUrl = "https://example.com/thumbnail.jpg",
                videoUrl = "https://bitdash-a.akamaihd.net/content/MI201109210084_1/m3u8s/f08e80da-bf1d-4e3d-8899-f0f6155f6efa.m3u8",
                duration = 600000, // 10:00
                format = VideoFormat.HLS,
                availableResolutions = listOf(VideoResolution.SD, VideoResolution.HD, VideoResolution.FULL_HD, VideoResolution.ULTRA_HD)
            )
        )
    }

    fun getVideoById(videoId: String): Video? {
        return getVideos().find { it.id == videoId }
    }
}