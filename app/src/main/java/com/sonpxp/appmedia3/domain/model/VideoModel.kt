package com.sonpxp.appmedia3.domain.model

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

object VideoDataSource {
    fun getMockVideos(): List<Video> {
        return listOf(
            Video(
                id = "1",
                title = "Big Buck Bunny",
                description = "Phim hoạt hình ngắn nổi tiếng của Blender Foundation (test MP4)",
                thumbnailUrl = "https://peach.blender.org/wp-content/uploads/title_anouncement.jpg",   // vẫn hoạt động tốt
                videoUrl = "https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/720/Big_Buck_Bunny_720_10s_1MB.mp4",
                duration = 10000 // ~10 giây
            ),
            Video(
                id = "2",
                title = "Sintel",
                description = "Bộ phim hoạt hình của Blender Foundation",
                thumbnailUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/2/2e/Durian_-_Sintel-wallpaper-dragon.jpg/1280px-Durian_-_Sintel-wallpaper-dragon.jpg",
                videoUrl = "https://test-videos.co.uk/vids/sintel/mp4/av1/720/Sintel_720_10s_1MB.mp4",
                duration = 10000 // ~10 giây
            ),
            Video(
                id = "3",
                title = "HLS Stream Example",
                description = "Video HLS adaptive stream (Mux test - rất ổn định)",
                thumbnailUrl = "https://raw.githubusercontent.com/mediaelement/mediaelement-files/master/big_buck_bunny.jpg",
                videoUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                duration = 634000 // ~10:34
            ),
            Video(
                id = "4",
                title = "Tears of Steel",
                description = "Phim khoa học viễn tưởng của Blender Foundation (HLS)",
                thumbnailUrl = "https://img.freepik.com/free-photo/beautiful-photo-sea-waves-bird-flying_58702-11118.jpg?semt=ais_incoming&w=740&q=80",
                videoUrl = "http://vjs.zencdn.net/v/oceans.mp4",
                duration = 46000 // ~46s
            ),
            Video(
                id = "5",
                title = "Tears of Steel",
                description = "Food test video",
                thumbnailUrl = "https://image.makewebeasy.net/makeweb/r_1920x1920/vq7Oemz1i/DefaultData/18_2.jpg?v=202405291424",
                videoUrl = "https://assets.afcdn.com/video49/20210722/v_645516.m3u8",
                duration = 30000 // ~30s
            )


        )
    }
}