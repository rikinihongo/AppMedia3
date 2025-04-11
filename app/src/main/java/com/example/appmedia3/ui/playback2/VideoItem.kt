package com.example.appmedia3.ui.playback2


import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Đối tượng đại diện cho một video trong ứng dụng
 */
@Parcelize
data class VideoItem(
    val id: String,
    val title: String,
    val description: String,
    val author: String,
    val videoUrl: String,
    val thumbnailUrl: String,
    val duration: Long = 0,
    val isOffline: Boolean = false
) : Parcelable {
    /**
     * Kiểm tra xem video có phải là HLS (m3u8) hay không
     */
    fun isHls(): Boolean = videoUrl.endsWith(".m3u8", ignoreCase = true)

    /**
     * Kiểm tra xem video có phải là MP4 hay không
     */
    fun isMp4(): Boolean = videoUrl.endsWith(".mp4", ignoreCase = true)

    /**
     * Trả về định dạng video dưới dạng chuỗi
     */
    fun getVideoFormat(): String = when {
        isHls() -> "HLS"
        isMp4() -> "MP4"
        else -> "Unknown"
    }
}