package com.example.appmedia3.ui.playback2


import android.net.Uri
import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Model class representing a video item with all necessary information
 * for playback and display.
 */
@Parcelize
data class Video(
    val id: String,
    val title: String,
    val description: String,
    val videoUri: Uri,
    val thumbnailUri: Uri? = null,
    val duration: Long = 0L,
    val isOffline: Boolean = false,
    val mimeType: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val extras: Map<String, String> = emptyMap()
) : Parcelable {

    // Builder pattern for easier Video object creation
    class Builder {
        private var id: String = ""
        private var title: String = ""
        private var description: String = ""
        private lateinit var videoUri: Uri
        private var thumbnailUri: Uri? = null
        private var duration: Long = 0L
        private var isOffline: Boolean = false
        private var mimeType: String? = null
        private var width: Int = 0
        private var height: Int = 0
        private var extras: Map<String, String> = emptyMap()

        fun id(id: String) = apply { this.id = id }
        fun title(title: String) = apply { this.title = title }
        fun description(description: String) = apply { this.description = description }
        fun videoUri(videoUri: Uri) = apply { this.videoUri = videoUri }
        fun thumbnailUri(thumbnailUri: Uri?) = apply { this.thumbnailUri = thumbnailUri }
        fun duration(duration: Long) = apply { this.duration = duration }
        fun isOffline(isOffline: Boolean) = apply { this.isOffline = isOffline }
        fun mimeType(mimeType: String?) = apply { this.mimeType = mimeType }
        fun size(width: Int, height: Int) = apply {
            this.width = width
            this.height = height
        }
        fun extras(extras: Map<String, String>) = apply { this.extras = extras }

        fun build(): Video {
            require(id.isNotEmpty()) { "Video id cannot be empty" }
            //require(value = this::videoUri.isInitialized) { "Video URI must be provided" }

            return Video(
                id = id,
                title = title,
                description = description,
                videoUri = videoUri,
                thumbnailUri = thumbnailUri,
                duration = duration,
                isOffline = isOffline,
                mimeType = mimeType,
                width = width,
                height = height,
                extras = extras
            )
        }
    }

    companion object {
        /**
         * Creates a Video object from a file Uri
         */
        fun fromFileUri(uri: Uri, id: String = uri.lastPathSegment ?: System.currentTimeMillis().toString()): Video {
            val fileName = uri.lastPathSegment ?: "Unknown"

            return Builder()
                .id(id)
                .title(fileName)
                .videoUri(uri)
                .isOffline(true)
                .build()
        }

        /**
         * Creates a Video object from a remote URL
         */
        fun fromUrl(url: String, id: String = System.currentTimeMillis().toString(), title: String = "Video"): Video {
            return Builder()
                .id(id)
                .title(title)
                .videoUri(Uri.parse(url))
                .isOffline(false)
                .build()
        }
    }

    /**
     * Check if this video is an HLS stream
     */
    fun isHlsStream(): Boolean {
        return videoUri.toString().endsWith(".m3u8") ||
                mimeType == "application/vnd.apple.mpegurl" ||
                mimeType == "application/x-mpegURL"
    }

    /**
     * Check if this video is an MP4 file
     */
    fun isMp4(): Boolean {
        return videoUri.toString().endsWith(".mp4") ||
                mimeType == "video/mp4"
    }

    /**
     * Returns aspect ratio of the video, or 16:9 if unknown
     */
    fun getAspectRatio(): Float {
        if (width > 0 && height > 0) {
            return width.toFloat() / height
        }
        return 16f / 9f // Default aspect ratio
    }
}