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
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.appmedia3.R
import com.example.appmedia3.domain.model.PlayerSettings
import com.example.appmedia3.domain.model.Video
import com.example.appmedia3.ui.MainActivity
import com.example.videoplayer.R
import com.example.videoplayer.data.model.PlayerSettings
import com.example.videoplayer.data.model.Video
import com.example.videoplayer.data.repository.PlayerSettingsRepository
import com.example.videoplayer.ui.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@AndroidEntryPoint
class VideoPlaybackService : MediaSessionService() {

    @Inject
    lateinit var playerSettingsRepository: PlayerSettingsRepository

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    private lateinit var player: ExoPlayer
    private lateinit var mediaSession: MediaSession

    private val binder = LocalBinder()

    private val _playerState = MutableStateFlow<PlayerState>(PlayerState.Idle)
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    // Listener for player state changes
    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_IDLE -> _playerState.value = PlayerState.Idle
                Player.STATE_BUFFERING -> _playerState.value = PlayerState.Buffering
                Player.STATE_READY -> _playerState.value = PlayerState.Ready
                Player.STATE_ENDED -> _playerState.value = PlayerState.Ended
            }
            updateCurrentPosition()
            updatePlayingState()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updatePlayingState()
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        initializePlayer()
    }

    override fun onDestroy() {
        releasePlayer()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return when (intent?.action) {
            SERVICE_INTERFACE -> super.onBind(intent)
            else -> binder
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    private fun initializePlayer() {
        player = ExoPlayer.Builder(this)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(playerListener)

        // Load settings
        val settings = playerSettingsRepository.getPlayerSettings()
        applyPlayerSettings(settings)

        mediaSession = MediaSession.Builder(this, player).build()
    }

    fun prepareMedia(video: Video) {
        val mediaItem = when (video.format) {
            com.example.videoplayer.data.model.VideoFormat.MP4 -> MediaItem.fromUri(video.videoUrl)
            com.example.videoplayer.data.model.VideoFormat.HLS -> {
                val subtitleConfiguration = MediaItem.SubtitleConfiguration.Builder(Uri.parse(""))
                    .setMimeType("application/x-mpegURL")
                    .setLanguage("en")
                    .setSelectionFlags(MediaItem.SubtitleConfiguration.SELECTION_FLAG_DEFAULT)
                    .build()

                MediaItem.Builder()
                    .setUri(video.videoUrl)
                    .setMimeType("application/x-mpegURL")
                    .setSubtitleConfigurations(listOf(subtitleConfiguration))
                    .build()
            }
        }

        player.setMediaItem(mediaItem)
        player.prepare()

        // Auto-play based on settings
        val settings = playerSettingsRepository.getPlayerSettings()
        if (settings.autoPlay) {
            player.play()
        }

        startForeground(NOTIFICATION_ID, buildNotification(video))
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

    fun seekForward() {
        val settings = playerSettingsRepository.getPlayerSettings()
        val currentPos = player.currentPosition
        val seekIncrement = settings.seekIncrement
        player.seekTo(currentPos + seekIncrement)
    }

    fun seekBackward() {
        val settings = playerSettingsRepository.getPlayerSettings()
        val currentPos = player.currentPosition
        val seekIncrement = settings.seekIncrement
        player.seekTo(Math.max(0, currentPos - seekIncrement))
    }

    fun setPlaybackSpeed(speed: Float) {
        player.setPlaybackSpeed(speed)
        val currentSettings = playerSettingsRepository.getPlayerSettings()
        playerSettingsRepository.updatePlayerSettings(currentSettings.copy(playbackSpeed = speed))
    }

    fun getPlaybackSpeed(): Float {
        return player.playbackParameters.speed
    }

    fun getDuration(): Long {
        return player.duration
    }

    fun stop() {
        player.stop()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    fun updatePlayerSettings() {
        val settings = playerSettingsRepository.getPlayerSettings()
        applyPlayerSettings(settings)
    }

    private fun applyPlayerSettings(settings: PlayerSettings) {
        player.setPlaybackSpeed(settings.playbackSpeed)
        // Apply other settings as needed
    }

    private fun updateCurrentPosition() {
        _currentPosition.value = player.currentPosition
    }

    private fun updatePlayingState() {
        _isPlaying.value = player.isPlaying
    }

    private fun releasePlayer() {
        player.removeListener(playerListener)
        mediaSession.release()
        player.release()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.channel_name)
            val descriptionText = getString(R.string.channel_description)
            val importance = NotificationManager.IMPORTANCE_LOW
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }

            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    @UnstableApi
    private fun buildNotification(video: Video): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseAction = NotificationCompat.Action.Builder(
            if (player.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
            getString(if (player.isPlaying) R.string.pause else R.string.play),
            getPendingIntent(if (player.isPlaying) ACTION_PAUSE else ACTION_PLAY)
        ).build()

        val stopAction = NotificationCompat.Action.Builder(
            R.drawable.ic_stop,
            getString(R.string.stop),
            getPendingIntent(ACTION_STOP)
        ).build()

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(video.title)
            .setContentText(video.description)
            .setSmallIcon(R.drawable.ic_video)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .addAction(playPauseAction)
            .addAction(stopAction)
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(mediaSession.token.sessionCompatToken)
                    .setShowActionsInCompactView(0, 1)
            )
            .build()
    }

    private fun getPendingIntent(action: String): PendingIntent {
        val intent = Intent(this, VideoPlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    inner class LocalBinder : Binder() {
        fun getService(): VideoPlaybackService = this@VideoPlaybackService
    }

    companion object {
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "video_playback_channel"

        const val ACTION_PLAY = "com.example.videoplayer.action.PLAY"
        const val ACTION_PAUSE = "com.example.videoplayer.action.PAUSE"
        const val ACTION_STOP = "com.example.videoplayer.action.STOP"
    }
}

enum class PlayerState {
    Idle, Buffering, Ready, Ended
}