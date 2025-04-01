package com.example.appmedia3.util.ext

/**
 * Format thời gian (milliseconds) thành định dạng hiển thị giống YouTube
 * - Ví dụ: 10:30, 1:30:45
 */
fun Long.formatYoutubeTime(): String {
    val totalSeconds = this / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}