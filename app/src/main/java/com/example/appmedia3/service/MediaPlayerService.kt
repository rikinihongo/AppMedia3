package com.example.appmedia3.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContentProviderCompat.requireContext
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import com.example.appmedia3.R
import com.example.appmedia3.domain.model.Video
import com.example.appmedia3.domain.model.VideoQuality
import com.example.appmedia3.ui.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.core.net.toUri

@AndroidEntryPoint
class MediaPlayerService : MediaSessionService(), MediaPlayerController {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    private var trackSelector: DefaultTrackSelector? = null

    private val binder = LocalBinder()

    private val _playbackState = MutableStateFlow(PlaybackState())
    override val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _currentVideo = MutableStateFlow<Video?>(null)
    override val currentVideo: StateFlow<Video?> = _currentVideo.asStateFlow()

    private val _currentTracks = MutableStateFlow<Tracks>(Tracks.EMPTY)
    override val currentTracks: StateFlow<Tracks> = _currentTracks.asStateFlow()

    private val _availableVideoQualities =
        MutableStateFlow<List<VideoQuality>>(listOf(VideoQuality.AUTO))
    override val availableVideoQualities: StateFlow<List<VideoQuality>> =
        _availableVideoQualities.asStateFlow()

    private val _selectedVideoQuality = MutableStateFlow<VideoQuality?>(VideoQuality.AUTO)
    override val selectedVideoQuality: StateFlow<VideoQuality?> =
        _selectedVideoQuality.asStateFlow()

    override val availablePlaybackSpeeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    private val _currentPlaybackSpeed = MutableStateFlow(1.0f)
    override val currentPlaybackSpeed: StateFlow<Float> = _currentPlaybackSpeed.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            updatePlaybackState()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updatePlaybackState()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            updatePlaybackState()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            updatePlaybackState()
        }

        override fun onTracksChanged(tracks: Tracks) {
            _currentTracks.value = tracks

            // Khi tracks thay đổi, cập nhật danh sách chất lượng video
            serviceScope.launch {
                updateVideoQualities(tracks)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        createNotificationChannel()

        // Khởi tạo ExoPlayer
        initializePlayer()

        // Đặt các giá trị mặc định từ SharedPreferences
        restorePlayerSettings()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationChannel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.app_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Media playback controls"
                setShowBadge(false)
            }

            val notificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(notificationChannel)
        }
    }

    @UnstableApi
    private fun initializePlayer() {
        val trackSelectionFactory = AdaptiveTrackSelection.Factory()
        trackSelector = DefaultTrackSelector(this, trackSelectionFactory).apply {
            // Cấu hình mặc định cho phép adaptive streaming
            parameters = buildUponParameters()
                .setAllowVideoMixedMimeTypeAdaptiveness(true)
                .setForceHighestSupportedBitrate(false) // Không ép buộc sử dụng bitrate cao nhất
                .setExceedRendererCapabilitiesIfNecessary(true) // Cho phép vượt quá khả năng của renderer nếu cần
                .setTunnelingEnabled(true) // Bật tunneling để cải thiện hiệu suất
                .build()
        }

        player = ExoPlayer.Builder(this)
            .setTrackSelector(trackSelector!!)
            .build()
            .apply {
                addListener(playerListener)
                playWhenReady = true
            }

        // Khởi tạo MediaSession
        mediaSession = MediaSession.Builder(this, player!!)
            .setSessionActivity(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

        // Đặt tốc độ phát mặc định
        setPlaybackSpeed(1.0f)
    }

    // Không cần phương thức restorePlayerSettings nữa
    private fun restorePlayerSettings() {
        // Đặt tốc độ phát mặc định
        setPlaybackSpeed(1.0f)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onBind(intent: Intent?): IBinder? {
        super.onBind(intent)
        return binder
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        player?.let { player ->
            if (!player.isPlaying) {
                stopSelf()
            }
        }
    }

    override fun onDestroy() {
        releasePlayer()
        mediaSession?.release()
        mediaSession = null
        serviceJob.cancel()
        super.onDestroy()
    }

    private fun releasePlayer() {
        player?.let { player ->
            player.removeListener(playerListener)
            player.release()
            this.player = null
        }
    }

    private fun updatePlaybackState() {
        player?.let { player ->
            _playbackState.value = PlaybackState(
                isPlaying = player.isPlaying,
                currentPosition = player.currentPosition,
                bufferedPosition = player.bufferedPosition,
                duration = player.duration,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                playWhenReady = player.playWhenReady
            )
        }
    }

    @UnstableApi
    override fun play(video: Video) {
        _currentVideo.value = video

        val mediaItem = if (video.videoUrl.endsWith(".m3u8")) {
            // HLS stream
            MediaItem.Builder()
                .setUri(video.videoUrl)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(video.title)
                        .setDisplayTitle(video.title)
                        .setDescription(video.description)
                        .setArtworkUri(video.thumbnailUrl.toUri())
                        .build()
                )
                .build()
        } else {
            // Tạo MediaItem thông thường (MP4)
            MediaItem.Builder()
                .setUri(video.videoUrl)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(video.title)
                        .setDisplayTitle(video.title)
                        .setDescription(video.description)
                        .setArtworkUri(video.thumbnailUrl.toUri())
                        .build()
                )
                .build()
        }

        play(mediaItem)
    }

    @UnstableApi
    override fun play(mediaItem: MediaItem) {
        player?.let { player ->
            val mediaSource = if (mediaItem.localConfiguration?.uri.toString().endsWith(".m3u8")) {
                val dataSourceFactory = androidx.media3.datasource.DefaultDataSource.Factory(this)
                HlsMediaSource.Factory(dataSourceFactory).createMediaSource(mediaItem)
            } else {
                val mediaSourceFactory = DefaultMediaSourceFactory(this)
                mediaSourceFactory.createMediaSource(mediaItem)
            }

            player.setMediaSource(mediaSource)
            player.prepare()
            player.playWhenReady = true

            // Bắt đầu phát từ đầu
            player.seekTo(0)

            startForegroundService()
        }
    }

    override fun resume() {
        player?.play()
    }

    override fun pause() {
        player?.pause()
    }

    override fun stop() {
        player?.stop()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
    }

    override fun seekForward() {
        player?.let { player ->
            val newPosition = minOf(player.currentPosition + 10000, player.duration)
            player.seekTo(newPosition)
        }
    }

    override fun seekBackward() {
        player?.let { player ->
            val newPosition = maxOf(player.currentPosition - 10000, 0)
            player.seekTo(newPosition)
        }
    }

    override fun setPlaybackSpeed(speed: Float) {
        player?.setPlaybackSpeed(speed)
        _currentPlaybackSpeed.value = speed
    }

    override fun selectVideoTrack(trackIndex: Int) {
        trackSelector?.let { selector ->
            val parametersBuilder = selector.parameters.buildUpon() // Lấy TrackSelectionParameters hiện tại

            if (trackIndex < 0) {
                // Chọn chế độ "Tự động"
                parametersBuilder
                    .clearVideoSizeConstraints() // Xóa giới hạn kích thước
                    .setMaxVideoBitrate(Int.MAX_VALUE) // Cho phép bitrate tối đa
                    .setForceHighestSupportedBitrate(false) // Không ép chọn bitrate cao nhất
                    .setRendererDisabled(C.TRACK_TYPE_VIDEO, false) // Bật renderer video

                _selectedVideoQuality.value = VideoQuality.AUTO
            } else {
                // Tìm chất lượng video tương ứng với trackIndex
                val selectedQuality = _availableVideoQualities.value.find {
                    it.trackIndex == trackIndex && it.trackIndex >= 0
                }

                if (selectedQuality != null) {
                    parametersBuilder
                        .setMaxVideoSize(selectedQuality.width, selectedQuality.height) // Giới hạn kích thước video
                        .setMaxVideoBitrate(selectedQuality.bitrate) // Giới hạn bitrate

                    _selectedVideoQuality.value = selectedQuality
                }
            }

            // Áp dụng tham số mới vào TrackSelector
            selector.parameters = parametersBuilder.build()
        }
    }

    private fun updateVideoQualities(tracks: Tracks) {
        val qualities = mutableListOf<VideoQuality>()

        // Luôn thêm tùy chọn "Tự động"
        qualities.add(VideoQuality.AUTO)

        // Duyệt qua các track video để lấy thông tin chất lượng
        for (group in tracks.groups) {
            if (group.type == C.TRACK_TYPE_VIDEO) {
                // Lấy thông tin format của mỗi track trong group
                for (trackIndex in 0 until group.length) {
                    val format = group.getTrackFormat(trackIndex)

                    if (format.width > 0 && format.height > 0) {
                        // Tính toán bitrate (nếu không có thì ước lượng)
                        val bitrate = if (format.bitrate > 0) format.bitrate
                        else (format.width * format.height * 30 * 0.1).toInt() // Ước lượng thô

                        // Tạo tên hiển thị
                        val qualityName = when {
                            format.height <= 240 -> "240p"
                            format.height <= 360 -> "360p"
                            format.height <= 480 -> "480p"
                            format.height <= 720 -> "720p HD"
                            format.height <= 1080 -> "1080p Full HD"
                            format.height <= 1440 -> "1440p QHD"
                            format.height <= 2160 -> "2160p 4K"
                            else -> "${format.height}p"
                        }

                        // Thêm vào danh sách
                        qualities.add(
                            VideoQuality(
                                trackIndex = trackIndex,
                                groupIndex = group.mediaTrackGroup.indexOf(format),
                                height = format.height,
                                width = format.width,
                                bitrate = bitrate,
                                name = qualityName
                            )
                        )
                    }
                }
            }
        }

        // Sắp xếp theo độ phân giải từ thấp đến cao (Tự động luôn đầu tiên)
        if (qualities.size > 1) {
            val auto = qualities.first()
            val sorted = qualities.drop(1).sortedBy { it.height }
            _availableVideoQualities.value = listOf(auto) + sorted
        } else {
            _availableVideoQualities.value = qualities
        }
    }

    override fun getVideoQualities(): List<VideoQuality> {
        return _availableVideoQualities.value
    }

    override fun togglePlayPause() {
        player?.let { player ->
            if (player.isPlaying) {
                pause()
            } else {
                resume()
            }
        }
    }

    override fun release() {
        releasePlayer()
    }

    override fun downloadVideo(video: Video) {
        // Triển khai tải xuống video
        // Sẽ triển khai sau
    }

    override fun getDownloadedVideos(): List<Video> {
        // Lấy danh sách video đã tải xuống
        // Triển khai sau
        return emptyList()
    }

    override fun isVideoDownloaded(videoId: String): Boolean {
        // Kiểm tra xem video đã được tải xuống chưa
        // Triển khai sau
        return false
    }

    override fun deleteDownloadedVideo(videoId: String) {
        // Xóa video đã tải xuống
        // Triển khai sau
    }

    override fun enterPictureInPictureMode() {
        // Sẽ được triển khai trong Activity
    }

    private fun startForegroundService() {
        val notification = createNotification()
        startForeground(NOTIFICATION_ID, notification)
    }

    private fun createNotification(): Notification {
        val video = _currentVideo.value ?: return createEmptyNotification()

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        // Tải hình thu nhỏ từ URL
        var thumbnail: Bitmap? = null
        try {
            thumbnail = Glide.with(this)
                .asBitmap()
                .load(video.thumbnailUrl)
                .apply(RequestOptions.diskCacheStrategyOf(DiskCacheStrategy.ALL))
                .submit(144, 144)
                .get()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(video.title)
            .setContentText(video.description)
            .setSmallIcon(R.drawable.ic_notification)
            .setLargeIcon(thumbnail)
            .setContentIntent(pendingIntent)
            /*.setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(mediaSession?.token)
            )*/
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(true)

        return builder.build()
    }

    private fun createEmptyNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.app_name))
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    inner class LocalBinder : Binder() {
        fun getService(): MediaPlayerService = this@MediaPlayerService
    }

    companion object {
        private const val CHANNEL_ID = "media_playback_channel"
        private const val NOTIFICATION_ID = 1
    }
}