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