package com.example.appmedia3.domain.model

data class Video(
    val id: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String,
    val videoUrl: String,
    val duration: Long, // Thời lượng tính bằng mili giây
)

/**
 * Đại diện cho các chất lượng video
 */
data class VideoQuality(
    val trackIndex: Int, // Index của track trong group
    val groupIndex: Int, // Index của group
    val height: Int,     // Chiều cao của video
    val width: Int,      // Chiều rộng của video
    val bitrate: Int,    // Bitrate
    val name: String     // Tên hiển thị
) {
    companion object {
        val AUTO = VideoQuality(-1, -1, 0, 0, 0, "Auto")
    }
}

// Mock dữ liệu
object VideoDataSource {
    fun getMockVideos(): List<Video> {
        return listOf(
            Video(
                id = "1",
                title = "Big Buck Bunny",
                description = "Big Buck Bunny là một bộ phim hoạt hình ngắn do Blender Foundation sản xuất",
                thumbnailUrl = "https://peach.blender.org/wp-content/uploads/title_anouncement.jpg",
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                duration = 596000 // 9:56
            ),
            Video(
                id = "2",
                title = "Elephant Dream",
                description = "Bộ phim hoạt hình mã nguồn mở đầu tiên của Blender Foundation",
                thumbnailUrl = "https://download.blender.org/ED/cover.jpg",
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                duration = 654000 // 10:54
            ),
            Video(
                id = "3",
                title = "HLS Stream Example",
                description = "Video dạng HLS stream",
                thumbnailUrl = "https://raw.githubusercontent.com/mediaelement/mediaelement-files/master/big_buck_bunny.jpg",
                videoUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                duration = 634000 // 10:34
            ),
            Video(
                id = "4",
                title = "Sintel",
                description = "Một bộ phim hoạt hình khác của Blender Foundation",
                thumbnailUrl = "https://durian.blender.org/wp-content/uploads/2010/07/01_thom.jpg",
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                duration = 888000 // 14:48
            )
        )
    }
}