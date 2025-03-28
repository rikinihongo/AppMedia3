package com.example.appmedia3.util

object Constants {
    // Mock Media URLs
    const val VIDEO_MP4_URL = "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4"
    const val VIDEO_HLS_URL = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8"

    // Playback speeds
    val PLAYBACK_SPEEDS = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

    // Video qualities
    val VIDEO_QUALITIES = listOf("144p", "240p", "360p", "480p", "720p", "1080p", "Auto")

    // Seek intervals
    const val SEEK_FORWARD_MS = 10000L
    const val SEEK_BACKWARD_MS = 10000L

    // Notification
    const val NOTIFICATION_CHANNEL_ID = "media_playback_channel"
    const val NOTIFICATION_ID = 1
    const val REQUEST_CODE = 100
}