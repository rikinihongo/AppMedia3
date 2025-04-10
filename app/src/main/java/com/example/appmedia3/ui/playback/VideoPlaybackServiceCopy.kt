package com.example.appmedia3.ui.playback

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.ui.PlayerNotificationManager
import com.example.appmedia3.BuildConfig
import com.example.appmedia3.R
import com.example.appmedia3.ui.MainActivity
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import java.io.File

// VideoPlaybackService.kt
class VideoPlaybackServiceCopy : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private lateinit var exoPlayer: ExoPlayer
    private lateinit var notificationManager: PlayerNotificationManager

    override fun onCreate() {
        super.onCreate()
        initializePlayer()
        setupMediaSession()
        setupNotification()
    }

    // Khởi tạo ExoPlayer với cấu hình linh hoạt
    private fun initializePlayer() {
        exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(buildMediaSourceFactory())
            .setRenderersFactory(DefaultRenderersFactory(this).setEnableDecoderFallback(true))
            .setLoadControl(buildLoadControl())
            .build()

        // Thêm listener để debug lỗi
        exoPlayer.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Log.e("VideoPlaybackService", "Player error: ${error.message}", error)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                Log.d("VideoPlaybackService", "Playback state: $playbackState")
            }
        })
    }

    // Xây dựng MediaSourceFactory hỗ trợ cả online và offline
    private fun buildMediaSourceFactory(): MediaSource.Factory {
        val dataSourceFactory = DefaultDataSource.Factory(
            this,
            DefaultHttpDataSource.Factory()
                .setUserAgent("VideoPlayerApp/${BuildConfig.VERSION_NAME}")
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(15_000)
                .setAllowCrossProtocolRedirects(true)
        )
        return DefaultMediaSourceFactory(dataSourceFactory)
            .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(3)) // Retry 3 lần
    }

    // Cấu hình LoadControl để tối ưu hóa buffer
    private fun buildLoadControl(): LoadControl {
        return DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                10_000,  // Min buffer
                30_000,  // Max buffer
                2_000,   // Buffer for playback
                5_000    // Buffer for playback after rebuffer
            )
            .build()
    }

    // Thiết lập MediaSession để điều khiển playback
    private fun setupMediaSession() {
        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setId("VideoPlaybackSession")
            .setCallback(object : MediaSession.Callback {
                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    return when (customCommand.customAction) {
                        "play" -> {
                            exoPlayer.play()
                            Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                        }
                        "pause" -> {
                            exoPlayer.pause()
                            Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                        }
                        "stop" -> {
                            exoPlayer.stop()
                            stopSelf()
                            Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                        }
                        else -> super.onCustomCommand(session, controller, customCommand, args)
                    }
                }

                override fun onAddMediaItems(
                    mediaSession: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    mediaItems: MutableList<MediaItem>
                ): ListenableFuture<MutableList<MediaItem>> {
                    val updatedItems = mediaItems.map { it.buildUpon().setUri(it.mediaId).build() }
                        .toMutableList()
                    return Futures.immediateFuture(updatedItems)
                }
            })
            .build()
    }

    // Thiết lập thông báo để hỗ trợ phát background
    private fun setupNotification() {
        notificationManager = PlayerNotificationManager.Builder(
            this,
            NOTIFICATION_ID,
            CHANNEL_ID
        )
            .setChannelNameResourceId(R.string.channel_name)
            .setChannelDescriptionResourceId(R.string.channel_description)
            .setMediaDescriptionAdapter(object : PlayerNotificationManager.MediaDescriptionAdapter {
                override fun getCurrentContentTitle(player: Player): CharSequence = "Video Playback"

                override fun createCurrentContentIntent(player: Player): PendingIntent? =
                    PendingIntent.getActivity(
                        this@VideoPlaybackServiceCopy,
                        0,
                        Intent(this@VideoPlaybackServiceCopy, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                override fun getCurrentContentText(player: Player): CharSequence? = null
                override fun getCurrentLargeIcon(
                    player: Player,
                    callback: PlayerNotificationManager.BitmapCallback
                ): Bitmap? = null
            })
            .setNotificationListener(object : PlayerNotificationManager.NotificationListener {
                override fun onNotificationPosted(
                    notificationId: Int,
                    notification: Notification,
                    ongoing: Boolean
                ) {
                    startForeground(notificationId, notification)
                }

                override fun onNotificationCancelled(notificationId: Int, dismissedByUser: Boolean) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            })
            .build()

        notificationManager.setPlayer(exoPlayer)
        notificationManager.setMediaSessionToken(mediaSession!!.platformToken)
    }

    // Hàm phát video, hỗ trợ cả online (MP4/M3U8) và offline
    fun playVideo(url: String, isOnline: Boolean) {
        Log.d("VideoPlaybackService", "Playing video: $url, isOnline: $isOnline")
        try {
            val mediaSource = if (isOnline) {
                when {
                    url.endsWith(".m3u8") -> HlsMediaSource.Factory(
                        DefaultHttpDataSource.Factory()
                    ).createMediaSource(MediaItem.fromUri(url))
                    else -> ProgressiveMediaSource.Factory(
                        DefaultHttpDataSource.Factory()
                    ).createMediaSource(MediaItem.fromUri(url))
                }
            } else {
                val file = File(url)
                if (!file.exists()) {
                    Log.e("VideoPlaybackService", "Offline file does not exist: $url")
                    return
                }
                ProgressiveMediaSource.Factory(
                    DefaultDataSource.Factory(this)
                ).createMediaSource(MediaItem.fromUri(Uri.fromFile(file)))
            }

            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        } catch (e: Exception) {
            Log.e("VideoPlaybackService", "Error playing video: ${e.message}", e)
        }
    }

    // Trả về ExoPlayer để Fragment sử dụng
    fun getPlayer(): ExoPlayer = exoPlayer

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        notificationManager.setPlayer(null)
        exoPlayer.release()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "video_playback_channel"
    }
}