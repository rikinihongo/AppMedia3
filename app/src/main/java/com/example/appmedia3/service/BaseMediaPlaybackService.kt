package com.example.appmedia3.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.appmedia3.R
import com.example.appmedia3.ui.MainActivity
import com.example.appmedia3.util.Constants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Inject

@UnstableApi
abstract class BaseMediaPlaybackService : LifecycleService() {

    @Inject
    lateinit var mediaPlayerController: MediaPlayerController

    private val serviceJob = SupervisorJob()
    protected val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        initMediaSession()
    }

    abstract fun initMediaSession()

    protected fun createMediaSession(callback: MediaSession.Callback): MediaSession {
        return MediaSession.Builder(this, mediaPlayerController.player)
            .setCallback(callback)
            .setSessionActivity(createSessionActivityPendingIntent())
            .build()
    }

    abstract fun startPlayback(mediaId: String? = null)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val mediaId = intent?.getStringExtra(EXTRA_MEDIA_ID)
        startPlayback(mediaId)
        startForeground(Constants.NOTIFICATION_ID, createNotification())
        return super.onStartCommand(intent, flags, startId)
    }

    protected fun createNotification(): Notification {
        val currentItem = mediaPlayerController.player.currentMediaItem
        val title = currentItem?.mediaMetadata?.title ?: "Playing media"
        val artist = currentItem?.mediaMetadata?.artist ?: "Unknown artist"

        val builder = NotificationCompat.Builder(this, Constants.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_music)
            .setContentTitle(title)
            .setContentText(artist)
            .setContentIntent(createSessionActivityPendingIntent())
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        return builder.build()
    }

    private fun createSessionActivityPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP

        return PendingIntent.getActivity(
            this,
            Constants.REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                Constants.NOTIFICATION_CHANNEL_ID,
                "Media Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Media playback controls"
                setShowBadge(false)
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        serviceJob.cancel()
        mediaPlayerController.release()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_MEDIA_ID = "extra_media_id"
    }
}