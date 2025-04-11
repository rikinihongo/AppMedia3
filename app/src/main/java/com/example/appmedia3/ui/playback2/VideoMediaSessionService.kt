package com.example.appmedia3.ui.playback2


import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.IBinder
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.FileDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.appmedia3.R

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@UnstableApi
class VideoMediaSessionService : MediaSessionService() {

    companion object {
        private const val NOTIFICATION_ID = 1
        private const val NOTIFICATION_CHANNEL_ID = "video_player_channel"
        private const val DOWNLOAD_CACHE_SIZE = 500 * 1024 * 1024L // 500MB

        // Keys for MediaMetadata
        private const val METADATA_KEY_VIDEO_ID = "video_id"
        private const val METADATA_KEY_IS_OFFLINE = "is_offline"
        private const val METADATA_KEY_VIDEO_URL = "video_url"
    }

    // Binder for local binding
    private val binder = LocalBinder()

    // MediaSession components
    private lateinit var mediaSession: MediaSession
    private lateinit var player: ExoPlayer
    private var currentNotification: Notification? = null

    // Coroutine scope for async operations
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    // Video cache
    private lateinit var cache: Cache

    // Player listener
    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            updatePlaybackState()
            updateNotification()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updatePlaybackState()
            updateNotification()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            updateMetadata(mediaItem)
            updateNotification()
        }

        override fun onPlayerError(error: PlaybackException) {
            playerEventListener?.onError(error)
        }
    }

    // Interface for player events
    interface PlayerEventListener {
        fun onError(error: PlaybackException)
        fun onPlayerStateChanged(playbackState: Int, isPlaying: Boolean)
    }

    private var playerEventListener: PlayerEventListener? = null

    override fun onCreate() {
        super.onCreate()

        initializeCache()
        initializePlayer()
        initializeMediaSession()
        createNotificationChannel()
    }

    private fun initializeCache() {
        val cacheDir = File(getDir("media_cache", Context.MODE_PRIVATE), "video_cache")
        if (!cacheDir.exists()) {
            cacheDir.mkdirs()
        }

        cache = SimpleCache(
            cacheDir,
            NoOpCacheEvictor(),
            getStandardDatabaseProvider(this)
        )
    }

    private fun getStandardDatabaseProvider(context: Context) =
        androidx.media3.database.StandaloneDatabaseProvider(context)

    private fun initializePlayer() {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(playerListener)
        player.setWakeMode(C.WAKE_MODE_NETWORK)
        player.repeatMode = Player.REPEAT_MODE_OFF
    }

    private fun initializeMediaSession() {
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(buildSessionActivityPendingIntent())
            .build()
    }

    private fun buildSessionActivityPendingIntent(): PendingIntent {
        val intent = Intent(this, VideoPlayerActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    @SuppressLint("NewApi")
    private fun createNotificationChannel() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
        }

        notificationManager.createNotificationChannel(channel)
    }

    override fun onGetSession(controllerInfo: androidx.media3.session.MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onBind(intent: Intent?): IBinder? {
        val superBinder = super.onBind(intent)
        return superBinder ?: binder
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.isPlaying) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        serviceJob.cancel()
        releasePlayer()
        super.onDestroy()
    }

    private fun releasePlayer() {
        player.removeListener(playerListener)
        player.stop()
        player.release()

        mediaSession.release()
        cache.release()
    }

    // Update playback state based on player's state
    private fun updatePlaybackState() {
        val state = when {
            player.isPlaying -> PlaybackStateCompat.STATE_PLAYING
            player.playbackState == Player.STATE_READY -> PlaybackStateCompat.STATE_PAUSED
            player.playbackState == Player.STATE_BUFFERING -> PlaybackStateCompat.STATE_BUFFERING
            player.playbackState == Player.STATE_ENDED -> PlaybackStateCompat.STATE_STOPPED
            else -> PlaybackStateCompat.STATE_NONE
        }

        playerEventListener?.onPlayerStateChanged(player.playbackState, player.isPlaying)
    }

    // Update metadata for current media item
    private fun updateMetadata(mediaItem: MediaItem?) {
        mediaItem ?: return

        val videoId = mediaItem.mediaId
        val isOffline = mediaItem.localConfiguration?.uri?.scheme == "file"
        val videoUrl = mediaItem.localConfiguration?.uri.toString()

        // Update session with the current media item
        mediaSession.player.setMediaItems(listOf(mediaItem), player.currentMediaItemIndex, player.currentPosition)
    }

    // Load media from URL or local file
    fun loadMedia(video: Video, autoPlay: Boolean = true) {
        serviceScope.launch {
            val mediaItem = createMediaItem(video)

            if (player.currentMediaItem?.mediaId == video.id) {
                // Same video - just ensure playback state
                if (autoPlay && !player.isPlaying) {
                    player.play()
                } else if (!autoPlay && player.isPlaying) {
                    player.pause()
                }
                return@launch
            }

            // Set new media item
            player.setMediaItem(mediaItem)
            player.prepare()

            if (autoPlay) {
                player.play()
            }

            updateMetadata(mediaItem)
        }
    }

    private fun createMediaItem(video: Video): MediaItem {
        return MediaItem.Builder()
            .setMediaId(video.id)
            .setUri(video.videoUri)
            .setCustomCacheKey(video.id)
            .build()
    }

    fun play() {
        player.play()
    }

    fun pause() {
        player.pause()
    }

    fun seekTo(position: Long) {
        player.seekTo(position)
    }

    fun stop() {
        player.stop()
    }

    fun isPlaying(): Boolean = player.isPlaying

    fun getDuration(): Long = player.duration

    fun getCurrentPosition(): Long = player.currentPosition

    fun getBufferedPosition(): Long = player.bufferedPosition

    fun getPlaybackState(): Int = player.playbackState

    // Create media source factory that handles both online and offline content
    private fun createMediaSourceFactory(): MediaSource.Factory {
        val defaultDataSourceFactory = DefaultDataSource.Factory(this, createHttpDataSourceFactory())
        val cacheDataSourceFactory = createCacheDataSourceFactory(defaultDataSourceFactory)

        return DefaultMediaSourceFactory(cacheDataSourceFactory)
    }

    private fun createHttpDataSourceFactory(): DataSource.Factory {
        return DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(15000)
            .setReadTimeoutMs(15000)
            .setAllowCrossProtocolRedirects(true)
    }

    private fun createCacheDataSourceFactory(upstreamFactory: DataSource.Factory): DataSource.Factory {
        return CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setCacheWriteDataSinkFactory(null)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    // Create media source based on URI
    private fun createMediaSource(uri: Uri, mediaId: String): MediaSource {
        val dataSourceFactory = createHttpDataSourceFactory()
        val cacheDataSourceFactory = createCacheDataSourceFactory(dataSourceFactory)

        return if (uri.toString().contains(".m3u8")) {
            // HLS media source for streaming
            HlsMediaSource.Factory(cacheDataSourceFactory)
                .setAllowChunklessPreparation(true)
                .createMediaSource(MediaItem.fromUri(uri))
        } else {
            // Progressive media source for MP4 and other formats
            ProgressiveMediaSource.Factory(cacheDataSourceFactory)
                .createMediaSource(MediaItem.fromUri(uri))
        }
    }

    // Update notification with current playback state
    private fun updateNotification() {
        if (player.currentMediaItem == null) return

        val mediaItem = player.currentMediaItem ?: return
        val isPlaying = player.isPlaying

        serviceScope.launch {
            val notification = buildNotification(mediaItem, isPlaying)
            currentNotification = notification

            notification?.let {
                if (isPlaying) {
                    startForeground(NOTIFICATION_ID, it)
                } else {
                    ServiceCompat.stopForeground(this@VideoMediaSessionService, ServiceCompat.STOP_FOREGROUND_DETACH)
                    val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.notify(NOTIFICATION_ID, it)
                }
            }
        }
    }

    private suspend fun buildNotification(mediaItem: MediaItem, isPlaying: Boolean): Notification? {
        val metadata = mediaItem.mediaMetadata
        val videoTitle = metadata.title?.toString() ?: getString(R.string.unknown_video)
        val videoDescription = metadata.description?.toString() ?: ""

        // Get thumbnail bitmap for notification (if available)
        val thumbnailBitmap = BitmapFactory.decodeResource(resources, R.drawable.img_album_art)

        // Create the content intent for notification
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, VideoPlayerActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("video_id", mediaItem.mediaId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Create the notification
        val builder = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle(videoTitle)
            .setContentText(videoDescription)
            .setSmallIcon(R.drawable.ic_video)
            .setLargeIcon(thumbnailBitmap)
            .setContentIntent(contentIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setColorized(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        // Add media style
        val style = androidx.media.app.NotificationCompat.MediaStyle()
            .setShowActionsInCompactView(0, 1, 2)
            .setMediaSession(MediaSessionCompat.Token.fromToken(mediaSession.platformToken))
        builder.setStyle(style)

        // Add playback control actions
        addPlayPauseAction(builder, isPlaying)
        addPreviousAction(builder)
        addNextAction(builder)
        addStopAction(builder)

        return builder.build()
    }

    private fun addPlayPauseAction(builder: NotificationCompat.Builder, isPlaying: Boolean) {
        val iconRes = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        val titleRes = if (isPlaying) R.string.pause else R.string.play

        val pendingIntent = createPendingIntentForAction(
            if (isPlaying) PlayerActions.PAUSE else PlayerActions.PLAY
        )

        builder.addAction(
            NotificationCompat.Action.Builder(
                iconRes,
                getString(titleRes),
                pendingIntent
            ).build()
        )
    }

    private fun addPreviousAction(builder: NotificationCompat.Builder) {
        val pendingIntent = createPendingIntentForAction(PlayerActions.PREVIOUS)

        builder.addAction(
            NotificationCompat.Action.Builder(
                R.drawable.ic_next,
                getString(R.string.previous),
                pendingIntent
            ).build()
        )
    }

    private fun addNextAction(builder: NotificationCompat.Builder) {
        val pendingIntent = createPendingIntentForAction(PlayerActions.NEXT)

        builder.addAction(
            NotificationCompat.Action.Builder(
                R.drawable.ic_next,
                getString(R.string.next),
                pendingIntent
            ).build()
        )
    }

    private fun addStopAction(builder: NotificationCompat.Builder) {
        val pendingIntent = createPendingIntentForAction(PlayerActions.STOP)

        builder.addAction(
            NotificationCompat.Action.Builder(
                R.drawable.ic_stop,
                getString(R.string.stop),
                pendingIntent
            ).build()
        )
    }

    private fun createPendingIntentForAction(action: String): PendingIntent {
        val intent = Intent(action).setPackage(packageName)
        return PendingIntent.getBroadcast(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    // Player actions for notification
    object PlayerActions {
        const val PLAY = "com.example.videoplayer.action.PLAY"
        const val PAUSE = "com.example.videoplayer.action.PAUSE"
        const val PREVIOUS = "com.example.videoplayer.action.PREVIOUS"
        const val NEXT = "com.example.videoplayer.action.NEXT"
        const val STOP = "com.example.videoplayer.action.STOP"
    }

    // Attach to player view
    fun attachPlayerToView(playerView: androidx.media3.ui.PlayerView) {
        playerView.player = player
    }

    // Detach from player view
    fun detachPlayerFromView(playerView: androidx.media3.ui.PlayerView) {
        if (playerView.player === player) {
            playerView.player = null
        }
    }

    // Get current player
    fun getPlayer(): ExoPlayer = player

    // Set event listener
    fun setPlayerEventListener(listener: PlayerEventListener) {
        playerEventListener = listener
    }

    // Local binder class for service binding
    inner class LocalBinder : Binder() {
        fun getService(): VideoMediaSessionService = this@VideoMediaSessionService
    }
}