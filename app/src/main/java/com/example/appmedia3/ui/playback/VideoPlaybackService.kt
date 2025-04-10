package com.example.appmedia3.ui.playback

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.DatabaseProvider
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.FileDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaButtonReceiver
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaStyleNotificationHelper
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.example.appmedia3.R
import com.example.appmedia3.ui.MainActivity
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors


/**
 * Một service dựa trên MediaSessionService của Media3 để phát nội dung video
 * Hỗ trợ:
 * - Phát video online và offline
 * - Hỗ trợ các định dạng MP4 và HLS (M3U8)
 * - Chạy trong background khi ẩn app
 * - Cấu trúc có thể mở rộng cho Picture-in-Picture mode
 */
@UnstableApi
class VideoPlaybackService : MediaLibraryService() {

    companion object {
        private const val TAG = "VideoPlaybackService"
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "video_playback_channel"

        const val COMMAND_TOGGLE_PIP = "toggle_pip_mode"
        const val COMMAND_SET_QUALITY = "set_video_quality"
        const val COMMAND_REQUEST_AUDIO_FOCUS = "request_audio_focus"

        const val PARAM_VIDEO_URL = "video_url"
        const val PARAM_VIDEO_TITLE = "video_title"
        const val PARAM_IS_ONLINE = "is_online"
        const val PARAM_QUALITY_LEVEL = "quality_level"
        const val PARAM_POSITION = "position"
        const val PARAM_COMMAND = "command"

        private const val DOWNLOAD_CONTENT_DIRECTORY = "video_cache"
        private const val MAX_CACHE_SIZE = 500 * 1024 * 1024L // 500MB

        @Volatile
        private var INSTANCE: Cache? = null

        private fun getDownloadCache(context: Context): Cache {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: createCache(context).also { INSTANCE = it }
            }
        }

        private fun createCache(context: Context): Cache {
            val downloadContentDirectory = File(context.filesDir, DOWNLOAD_CONTENT_DIRECTORY).apply {
                if (!exists()) mkdirs()
            }
            return SimpleCache(
                downloadContentDirectory,
                LeastRecentlyUsedCacheEvictor(MAX_CACHE_SIZE),
                StandaloneDatabaseProvider(context)
            )
        }
    }

    private val player by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { initializePlayer() }
    private val mediaLibrarySession by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { setupMediaSession() }
    private val notificationManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var currentMediaItem: MediaItem? = null
    private var isForegroundService = false
    private var isServiceReady = false // Biến để kiểm tra trạng thái sẵn sàng

    private val offlineDataSourceFactory by lazy { FileDataSource.Factory() }
    private val onlineDataSourceFactory by lazy {
        DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(15000)
            .setReadTimeoutMs(15000)
            .setAllowCrossProtocolRedirects(true)
    }
    private val cacheDataSourceFactory by lazy {
        CacheDataSource.Factory()
            .setCache(getDownloadCache(this))
            .setUpstreamDataSourceFactory(onlineDataSourceFactory)
            .setCacheWriteDataSinkFactory(null)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }
    private val mediaSourceFactory by lazy {
        DefaultMediaSourceFactory(cacheDataSourceFactory)
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")
        serviceScope.launch {
            createNotificationChannel()
            withContext(Dispatchers.Main) {
                isServiceReady = true // Đánh dấu service đã sẵn sàng
            }
        }
    }

    private fun initializePlayer(): ExoPlayer {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        return ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                setupPlayerListeners(this)
            }
    }

    private fun setupPlayerListeners(player: ExoPlayer) {
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> Log.d(TAG, "Player state: READY")
                    Player.STATE_BUFFERING -> Log.d(TAG, "Player state: BUFFERING")
                    Player.STATE_ENDED -> {
                        Log.d(TAG, "Player state: ENDED")
                        serviceScope.launch { stopSelfSafely() }
                    }
                    Player.STATE_IDLE -> Log.d(TAG, "Player state: IDLE")
                }
                updateNotification()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                Log.d(TAG, "isPlaying changed: $isPlaying")
                serviceScope.launch {
                    withContext(Dispatchers.Main) {
                        updateForegroundState(isPlaying)
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "Player error: ${error.message}", error)
                serviceScope.launch { recoverFromError(error) }
            }
        })
    }

    private fun updateForegroundState(isPlaying: Boolean) {
        if (!isServiceReady) return
        try {
            if (isPlaying && !isForegroundService) {
                startForeground(NOTIFICATION_ID, buildNotification())
                isForegroundService = true
            } else if (!isPlaying && isForegroundService) {
                stopForeground(STOP_FOREGROUND_DETACH)
                isForegroundService = false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating foreground state", e)
        }
    }

    private suspend fun recoverFromError(error: PlaybackException) {
        withContext(Dispatchers.IO) {
            when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> {
                    delay(3000)
                    currentMediaItem?.let {
                        withContext(Dispatchers.Main) {
                            if (isServiceReady) {
                                player.setMediaItem(it)
                                player.prepare()
                            }
                        }
                    }
                }
                PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW -> {
                    withContext(Dispatchers.Main) {
                        if (isServiceReady) {
                            player.seekToDefaultPosition()
                            player.prepare()
                        }
                    }
                }
                else -> {
                    withContext(Dispatchers.Main) {
                        if (isServiceReady) player.prepare()
                    }
                }
            }
        }
    }

    private fun setupMediaSession(): MediaLibrarySession {
        val session = MediaLibrarySession.Builder(this, player, MediaSessionCallback())
            .setId("VideoPlaybackSession")
            .build()

        serviceScope.launch {
            try {
                val controllers = session.connectedControllers
                for (controller in controllers) {
                    session.setAvailableCommands(
                        controller,
                        MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                            .add(SessionCommand(COMMAND_TOGGLE_PIP, Bundle.EMPTY))
                            .add(SessionCommand(COMMAND_SET_QUALITY, Bundle.EMPTY))
                                    .add(SessionCommand(COMMAND_REQUEST_AUDIO_FOCUS, Bundle.EMPTY))
                                    .build(),
                        MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error setting up MediaSession commands", e)
            }
        }
        return session
    }

    private inner class MediaSessionCallback : MediaLibrarySession.Callback {
        override fun onAddMediaItems(
            mediaLibrarySession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val updatedMediaItems = mediaItems.map { item ->
                item.buildUpon().setUri(item.mediaId).build()
            }.toMutableList()
            return Futures.immediateFuture(updatedMediaItems)
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            val futureResult = SettableFuture.create<SessionResult>()
            serviceScope.launch {
                val result = when (customCommand.customAction) {
                    COMMAND_TOGGLE_PIP -> SessionResult(SessionResult.RESULT_SUCCESS)
                    COMMAND_SET_QUALITY -> {
                        val qualityLevel = args.getInt(PARAM_QUALITY_LEVEL, -1)
                        if (qualityLevel != -1) {
                            withContext(Dispatchers.Main) { setVideoQuality(qualityLevel) }
                        }
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }
                    COMMAND_REQUEST_AUDIO_FOCUS -> SessionResult(SessionResult.RESULT_SUCCESS)
                    else -> SessionResult(SessionError.ERROR_BAD_VALUE)
                }
                futureResult.set(result)
            }
            return futureResult
        }
    }

    private fun setVideoQuality(qualityLevel: Int) {
        try {
            Log.d(TAG, "Video quality set to level $qualityLevel")
        } catch (e: Exception) {
            Log.e(TAG, "Error setting video quality", e)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent == null || !isServiceReady) {
            return START_NOT_STICKY
        }
        serviceScope.launch {
            processIntent(intent)
        }
        return START_NOT_STICKY
    }

    private suspend fun processIntent(intent: Intent) {
        val command = intent.getStringExtra(PARAM_COMMAND)
        if (command != null) {
            withContext(Dispatchers.Main) { handleCommand(command) }
            return
        }

        val videoUrl = intent.getStringExtra(PARAM_VIDEO_URL) ?: return
        val videoTitle = intent.getStringExtra(PARAM_VIDEO_TITLE) ?: "Video"
        val isOnline = intent.getBooleanExtra(PARAM_IS_ONLINE, true)
        val position = intent.getLongExtra(PARAM_POSITION, C.TIME_UNSET)

        playVideo(videoUrl, videoTitle, isOnline, position)
    }

    private fun handleCommand(command: String) {
        if (!isServiceReady) return
        when (command) {
            "play" -> player.play()
            "pause" -> player.pause()
            "toggle_playback" -> if (player.isPlaying) player.pause() else player.play()
            "stop" -> serviceScope.launch { stopSelfSafely() }
            "next" -> player.seekToNext()
            "previous" -> player.seekToPrevious()
            "fast_forward" -> player.seekTo(player.currentPosition + 10000)
            "rewind" -> player.seekTo((player.currentPosition - 10000).coerceAtLeast(0))
        }
    }

    private suspend fun playVideo(videoUrl: String, videoTitle: String, isOnline: Boolean, position: Long) {
        withContext(Dispatchers.Main) {
            if (!isServiceReady) {
                Log.w(TAG, "Service not ready yet, delaying playback")
                return@withContext
            }
            try {
                Log.d(TAG, "Playing video: $videoUrl, isOnline: $isOnline")
                val uri = Uri.parse(videoUrl)
                val mediaItem = MediaItem.Builder()
                    .setUri(uri)
                    .setMediaId(videoUrl)
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(videoTitle).setIsPlayable(true).build())
                    .build()

                currentMediaItem = mediaItem
                val mediaSource = createMediaSource(uri, isOnline)

                player.setMediaSource(mediaSource)
                player.prepare()
                if (position != C.TIME_UNSET) player.seekTo(position)
                player.playWhenReady = true
            } catch (e: Exception) {
                Log.e(TAG, "Error playing video", e)
            }
        }
    }

    private fun createMediaSource(uri: Uri, isOnline: Boolean): MediaSource {
        val dataSourceFactory = if (isOnline) cacheDataSourceFactory else offlineDataSourceFactory
        return when {
            uri.toString().endsWith(".m3u8", ignoreCase = true) ->
                HlsMediaSource.Factory(dataSourceFactory).createMediaSource(MediaItem.fromUri(uri))
            else ->
                ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(MediaItem.fromUri(uri))
        }
    }

    private fun updateNotification() {
        serviceScope.launch {
            withContext(Dispatchers.Main) {
                if (!isForegroundService || !isServiceReady) return@withContext
                notificationManager.notify(NOTIFICATION_ID, buildNotification())
            }
        }
    }

    @SuppressLint("NewApi")
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Video Playback",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Notifications for video playback" }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val playPauseIcon = if (player.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        val pendingIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val albumArtBitmap = BitmapFactory.decodeResource(resources, R.drawable.img_album_art)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(currentMediaItem?.mediaMetadata?.title ?: "Video")
            .setContentText(currentMediaItem?.mediaMetadata?.description ?:"Đang phát")
            .setSmallIcon(R.drawable.ic_video)
            .setContentIntent(pendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(R.drawable.ic_arrow_back, "Rewind", buildMediaButtonPendingIntent(PlaybackStateCompat.ACTION_REWIND))
            .addAction(playPauseIcon, "Play/Pause", buildMediaButtonPendingIntent(PlaybackStateCompat.ACTION_PLAY_PAUSE))
            .addAction(R.drawable.ic_fast_forward, "Fast Forward", buildMediaButtonPendingIntent(PlaybackStateCompat.ACTION_FAST_FORWARD))
            .setStyle(MediaStyleNotificationHelper.MediaStyle(mediaLibrarySession).setShowActionsInCompactView(1))
            .setLargeIcon(albumArtBitmap)
            .build()
    }

    private fun buildMediaButtonPendingIntent(action: Long): PendingIntent {
        val intent = Intent(this, VideoPlaybackService::class.java).apply {
            when (action) {
                PlaybackStateCompat.ACTION_PLAY -> putExtra(PARAM_COMMAND, "play")
                PlaybackStateCompat.ACTION_PAUSE -> putExtra(PARAM_COMMAND, "pause")
                PlaybackStateCompat.ACTION_PLAY_PAUSE -> putExtra(PARAM_COMMAND, "toggle_playback")
                PlaybackStateCompat.ACTION_STOP -> putExtra(PARAM_COMMAND, "stop")
                PlaybackStateCompat.ACTION_FAST_FORWARD -> putExtra(PARAM_COMMAND, "fast_forward")
                PlaybackStateCompat.ACTION_REWIND -> putExtra(PARAM_COMMAND, "rewind")
            }
        }
        return PendingIntent.getService(this, action.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private suspend fun stopSelfSafely() {
        withContext(Dispatchers.Main) {
            if (isServiceReady) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    override fun onDestroy() {
        Log.d(TAG, "Service being destroyed")
        serviceScope.launch {
            withContext(Dispatchers.Main) {
                if (isForegroundService) stopForeground(STOP_FOREGROUND_REMOVE)
                player.release()
                mediaLibrarySession.release()
            }
            serviceScope.cancel()
        }
        super.onDestroy()
    }
}