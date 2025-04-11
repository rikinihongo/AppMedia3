package com.example.appmedia3.ui.playback2

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Broadcast receiver để xử lý các sự kiện từ notification
 */
class NotificationReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "NotificationReceiver"

        // Các action cho notification controls
        const val ACTION_PLAY = "com.example.videoplayer.ACTION_PLAY"
        const val ACTION_PAUSE = "com.example.videoplayer.ACTION_PAUSE"
        const val ACTION_PREVIOUS = "com.example.videoplayer.ACTION_PREVIOUS"
        const val ACTION_NEXT = "com.example.videoplayer.ACTION_NEXT"
        const val ACTION_TOGGLE_PIP = "com.example.videoplayer.TOGGLE_PIP"
        const val ACTION_EXIT = "com.example.videoplayer.EXIT"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controllerFuture: ListenableFuture<MediaController>? = null

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return

        Log.d(TAG, "Received action: $action")

        scope.launch {
            try {
                when (action) {
                    // Xử lý các action thông qua MediaController
                    ACTION_PLAY, ACTION_PAUSE, ACTION_PREVIOUS, ACTION_NEXT -> {
                        handleMediaAction(context, action)
                    }

                    // Xử lý các action custom
                    ACTION_TOGGLE_PIP -> {
                        // Gửi broadcast để MainActivity bắt và xử lý
                        val pipIntent = Intent("com.example.videoplayer.PIP_TOGGLE")
                        context.sendBroadcast(pipIntent)
                    }

                    ACTION_EXIT -> {
                        // Dừng service
                        val serviceIntent = Intent(context, VideoPlayerService::class.java)
                        context.stopService(serviceIntent)

                        // Đóng controller nếu đang mở
                        releaseController()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error handling notification action", e)
            }
        }
    }

    private fun handleMediaAction(context: Context, action: String) {
        // Tạo và kết nối đến MediaController
        val sessionToken = SessionToken(context, ComponentName(context, VideoPlayerService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()

        controllerFuture?.addListener({
            try {
                val controller = controllerFuture?.get() ?: return@addListener

                when (action) {
                    ACTION_PLAY -> controller.play()
                    ACTION_PAUSE -> controller.pause()
                    ACTION_PREVIOUS -> {
                        if (controller.hasPreviousMediaItem()) {
                            controller.seekToPreviousMediaItem()
                        }
                    }
                    ACTION_NEXT -> {
                        if (controller.hasNextMediaItem()) {
                            controller.seekToNextMediaItem()
                        }
                    }
                }

                // Giải phóng controller sau khi sử dụng
                scope.launch {
                    releaseController()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error controlling media", e)
            }
        }, MoreExecutors.directExecutor())
    }

    private fun releaseController() {
        controllerFuture?.let { future ->
            MediaController.releaseFuture(future)
            controllerFuture = null
        }
    }
}