package com.example.appmedia3.ui.playback2


import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.TaskStackBuilder
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.util.Log
import android.util.Rational
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.FileDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.appmedia3.R
import com.example.appmedia3.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class VideoPlayerService : MediaSessionService() {

    companion object {
        private const val TAG = "VideoPlayerService"
        private const val NOTIFICATION_ID = 1
        private const val NOTIFICATION_CHANNEL_ID = "video_player_channel"
        private const val MEDIA_SESSION_TAG = "video_player_session"

        // Các action tùy chỉnh
        private const val ACTION_TOGGLE_PIP = "com.example.videoplayer.TOGGLE_PIP"
        private const val ACTION_EXIT = "com.example.videoplayer.EXIT"
    }

    // Local binder class cho Service
    inner class LocalBinder : Binder() {
        fun getService(): VideoPlayerService = this@VideoPlayerService
    }

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    // ExoPlayer và MediaSession
    lateinit var player: ExoPlayer
    private lateinit var mediaSession: MediaSession

    // State flows để theo dõi trạng thái của player
    private val _playerState = MutableStateFlow<PlayerState>(PlayerState.Idle)
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    private val _currentVideo = MutableStateFlow<VideoItem?>(null)
    val currentVideo: StateFlow<VideoItem?> = _currentVideo.asStateFlow()

    private val _isInPipMode = MutableStateFlow(false)
    val isInPipMode: StateFlow<Boolean> = _isInPipMode.asStateFlow()

    // Danh sách phát hiện tại
    private val _playlist = MutableStateFlow<List<VideoItem>>(emptyList())
    val playlist: StateFlow<List<VideoItem>> = _playlist.asStateFlow()

    // Các callback listener
    private val playerListener = PlayerEventListener()

    // Binder cho kết nối đến service
    private val binder = LocalBinder()

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")

        // Khởi tạo player
        initializePlayer()

        // Khởi tạo notification channel
        createNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder? {
        val binder = super.onBind(intent)
        return binder ?: this.binder
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        releasePlayer()
        serviceScope.cancel()
        super.onDestroy()
        Log.d(TAG, "Service destroyed")
    }

    private fun initializePlayer() {
        // Tạo AudioAttributes
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        // Khởi tạo các DataSource Factory
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(15000)
            .setReadTimeoutMs(15000)
            .setAllowCrossProtocolRedirects(true)

        val fileDataSourceFactory = DataSource.Factory { FileDataSource() }

        val dataSourceFactory = DefaultDataSource.Factory(
            this,
            httpDataSourceFactory
        ).also { it.setTransferListener(null) }

        // Media Source Factory
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)

        // Khởi tạo ExoPlayer
        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        // Thiết lập player behavior
        player.setWakeMode(C.WAKE_MODE_NETWORK)
        player.setHandleAudioBecomingNoisy(true)
        player.repeatMode = Player.REPEAT_MODE_OFF
        player.addListener(playerListener)

        // Khởi tạo MediaSession
        mediaSession = MediaSession.Builder(this, player)
            .setId(MEDIA_SESSION_TAG)
            .setSessionActivity(createSessionActivityPendingIntent())
            .build()
    }

    fun getPipParams(): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()

        // Thiết lập tỷ lệ khung hình cho PiP (16:9 ratio)
        val rational = Rational(16, 9)
        builder.setAspectRatio(rational)

        // Các thiết lập khác cho PiP mode
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setSeamlessResizeEnabled(true)
        }

        return builder.build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "Video Player Channel",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Video player notifications"
                setShowBadge(false)
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createSessionActivityPendingIntent(): PendingIntent {
        //val intent = Intent(this, MainActivity::class.java)
        val intent = Intent(this, VideoPlayerActivity::class.java)
        return TaskStackBuilder.create(this).run {
            addNextIntent(intent)
            getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
    }

    private fun releasePlayer() {
        if (this::player.isInitialized) {
            player.removeListener(playerListener)
            player.release()
        }

        if (this::mediaSession.isInitialized) {
            mediaSession.release()
        }
    }

    /**
     * Phát video từ một VideoItem
     */
    fun playVideo(videoItem: VideoItem) {
        serviceScope.launch {
            try {
                // Cập nhật video hiện tại
                _currentVideo.value = videoItem
                _playerState.value = PlayerState.Loading

                // Tạo MediaItem dựa trên loại video
                val mediaItem = createMediaItem(videoItem)

                // Thiết lập MediaItem và bắt đầu phát
                player.setMediaItem(mediaItem)
                player.prepare()
                player.playWhenReady = true

                // Cập nhật state
                _playerState.value = PlayerState.Playing

                // Cập nhật notification
                updateNotification()
            } catch (e: Exception) {
                Log.e(TAG, "Error playing video", e)
                _playerState.value = PlayerState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun playVideoList(videos: List<VideoItem>, startIndex: Int = 0) {
        serviceScope.launch {
            try {
                _playlist.value = videos
                _playerState.value = PlayerState.Loading

                // Xóa media items hiện tại
                player.clearMediaItems()

                // Tạo và thêm tất cả media items
                val mediaItems = videos.map { createMediaItem(it) }
                player.addMediaItems(mediaItems)

                // Đặt index hiện tại và bắt đầu phát
                player.seekToDefaultPosition(startIndex)
                player.prepare()
                player.playWhenReady = true

                // Cập nhật video hiện tại
                if (videos.isNotEmpty() && startIndex < videos.size) {
                    _currentVideo.value = videos[startIndex]
                }

                _playerState.value = PlayerState.Playing
                updateNotification()
            } catch (e: Exception) {
                Log.e(TAG, "Error playing video list", e)
                _playerState.value = PlayerState.Error(e.message ?: "Unknown error")
            }
        }
    }

    private fun createMediaItem(videoItem: VideoItem): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(videoItem.title)
            .setDisplayTitle(videoItem.title)
            .setDescription(videoItem.description)
            .setArtist(videoItem.author)
            .setArtworkUri(Uri.parse(videoItem.thumbnailUrl))
            .build()

        return MediaItem.Builder()
            .setUri(videoItem.videoUrl)
            .setMediaId(videoItem.id)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun createMediaSource(mediaItem: MediaItem): MediaSource {
        val uri = mediaItem.localConfiguration?.uri ?: return ProgressiveMediaSource.Factory(
            DefaultDataSource.Factory(this)
        ).createMediaSource(mediaItem)

        // Kiểm tra m3u8 (HLS) hoặc mp4
        return when {
            uri.toString().endsWith(".m3u8") -> {
                HlsMediaSource.Factory(
                    DefaultDataSource.Factory(this)
                ).createMediaSource(mediaItem)
            }

            else -> {
                // Mặc định sử dụng ProgressiveMediaSource cho MP4 và các định dạng khác
                ProgressiveMediaSource.Factory(
                    DefaultDataSource.Factory(this)
                ).createMediaSource(mediaItem)
            }
        }
    }

    /**
     * Toggle play/pause
     */
    fun togglePlayPause() {
        if (player.isPlaying) {
            player.pause()
            _playerState.value = PlayerState.Paused
        } else {
            player.play()
            _playerState.value = PlayerState.Playing
        }
        updateNotification()
    }

    /**
     * Seek to position
     */
    fun seekTo(position: Long) {
        player.seekTo(position)
    }

    /**
     * Seek forward/backward
     */
    fun seekForward() {
        val newPosition = minOf(
            player.currentPosition + 10000, // 10 seconds forward
            player.duration
        )
        player.seekTo(newPosition)
    }

    fun seekBackward() {
        val newPosition = maxOf(
            player.currentPosition - 10000, // 10 seconds backward
            0
        )
        player.seekTo(newPosition)
    }

    /**
     * Play next video
     */
    fun playNext() {
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        }
    }

    /**
     * Play previous video
     */
    fun playPrevious() {
        if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        }
    }

    /**
     * Toggle PiP mode
     */
    fun togglePipMode(isInPipMode: Boolean) {
        _isInPipMode.value = isInPipMode
        updateNotification()
    }

    /**
     * Xử lý khi bắt đầu PiP mode
     */
    fun onPipModeEntered() {
        _isInPipMode.value = true
    }

    /**
     * Xử lý khi thoát PiP mode
     */
    fun onPipModeExited() {
        _isInPipMode.value = false
    }

    /**
     * Cập nhật notification
     */
    private fun updateNotification() {
        serviceScope.launch {
            val currentVideo = _currentVideo.value ?: return@launch
            //val artworkBitmap = currentVideo.thumbnailUrl?.let { loadArtworkBitmap(it) }
            val artworkBitmap = BitmapFactory.decodeResource(resources, R.drawable.img_album_art)

            // Thiết lập MediaMetadata
            val metadata = MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, currentVideo.title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, currentVideo.author)
                .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, currentVideo.title)
                .putString(
                    MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE,
                    currentVideo.description
                )
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, player.duration)

            // Thêm artwork nếu có
            artworkBitmap?.let {
                metadata.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, it)
                metadata.putBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON, it)
            }

            // Tạo notification
            val notification = createNotification(metadata.build())

            // Update foreground service notification
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotification(metadata: MediaMetadataCompat): android.app.Notification {
        // Intent cho việc mở lại activity
        //val contentIntent = Intent(this, MainActivity::class.java)
        val contentIntent = Intent(this, VideoPlayerActivity::class.java)
        val contentPendingIntent = PendingIntent.getActivity(
            this, 0, contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Tạo các action buttons

        // Play/Pause Action
        val playPauseIntent = Intent(this, NotificationReceiver::class.java).apply {
            action = if (player.isPlaying) {
                NotificationReceiver.ACTION_PAUSE
            } else {
                NotificationReceiver.ACTION_PLAY
            }
        }
        val playPausePendingIntent = PendingIntent.getBroadcast(
            this, 0, playPauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Previous Action
        val previousIntent = Intent(this, NotificationReceiver::class.java).apply {
            action = NotificationReceiver.ACTION_PREVIOUS
        }
        val previousPendingIntent = PendingIntent.getBroadcast(
            this, 0, previousIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Next Action
        val nextIntent = Intent(this, NotificationReceiver::class.java).apply {
            action = NotificationReceiver.ACTION_NEXT
        }
        val nextPendingIntent = PendingIntent.getBroadcast(
            this, 0, nextIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Toggle PiP Action
        val pipIntent = Intent(this, NotificationReceiver::class.java).apply {
            action = ACTION_TOGGLE_PIP
        }
        val pipPendingIntent = PendingIntent.getBroadcast(
            this, 0, pipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Exit Action
        val exitIntent = Intent(this, NotificationReceiver::class.java).apply {
            action = ACTION_EXIT
        }
        val exitPendingIntent = PendingIntent.getBroadcast(
            this, 0, exitIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Build notification
        val notificationBuilder = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle(metadata.getString(MediaMetadataCompat.METADATA_KEY_TITLE))
            .setContentText(metadata.getString(MediaMetadataCompat.METADATA_KEY_ARTIST))
            .setSubText(metadata.getString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE))
            .setLargeIcon(metadata.getBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART))
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(exitPendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSmallIcon(R.drawable.ic_video) // Thay bằng icon thực tế
            .setColorized(true)
            .setColor(ContextCompat.getColor(this, R.color.white)) // Thay bằng màu thực tế
            .setOnlyAlertOnce(true)
            .setShowWhen(false)

        // Thêm các action vào notification
        if (player.hasPreviousMediaItem()) {
            notificationBuilder.addAction(
                R.drawable.ic_next, "Previous", previousPendingIntent
            )
        }

        notificationBuilder.addAction(
            if (player.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
            if (player.isPlaying) "Pause" else "Play",
            playPausePendingIntent
        )

        if (player.hasNextMediaItem()) {
            notificationBuilder.addAction(
                R.drawable.ic_next, "Next", nextPendingIntent
            )
        }

        // Thêm action PiP
        notificationBuilder.addAction(
            R.drawable.ic_next, "PiP Mode", pipPendingIntent
        )

        // Thêm action Exit
        notificationBuilder.addAction(
            R.drawable.ic_close, "Exit", exitPendingIntent
        )

        // Thiết lập style cho notification
        val style = androidx.media.app.NotificationCompat.MediaStyle()
            .setShowActionsInCompactView(0, 1, 2,4,5) // Hiển thị 3 actions chính trong chế độ compact
            .setMediaSession(MediaSessionCompat.Token.fromToken(mediaSession.platformToken))

        notificationBuilder.setStyle(style)

        return notificationBuilder.build()
    }


    /**
     * Player event listener
     */
    private inner class PlayerEventListener : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_IDLE -> _playerState.value = PlayerState.Idle
                Player.STATE_BUFFERING -> _playerState.value = PlayerState.Buffering
                Player.STATE_READY -> {
                    _playerState.value = if (player.isPlaying) {
                        PlayerState.Playing
                    } else {
                        PlayerState.Paused
                    }
                    updateNotification()
                }

                Player.STATE_ENDED -> {
                    _playerState.value = PlayerState.Ended
                    updateNotification()
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playerState.value = if (isPlaying) {
                PlayerState.Playing
            } else {
                PlayerState.Paused
            }
            updateNotification()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mediaItem?.let { item ->
                val videoItem = _playlist.value.find { it.id == item.mediaId }
                videoItem?.let {
                    _currentVideo.value = it
                    updateNotification()
                }
            }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _playerState.value = PlayerState.Error(error.message ?: "Unknown error")
            Log.e(TAG, "Player error", error)
        }
    }
}

/**
 * Sealed class đại diện cho trạng thái của player
 */
sealed class PlayerState {
    object Idle : PlayerState()
    object Loading : PlayerState()
    object Buffering : PlayerState()
    object Playing : PlayerState()
    object Paused : PlayerState()
    object Ended : PlayerState()
    data class Error(val message: String) : PlayerState()
}