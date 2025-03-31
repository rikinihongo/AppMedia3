package com.example.appmedia3.ui.video


import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.view.View
import androidx.fragment.app.Fragment
import com.example.appmedia3.service.MediaPlayerController
import com.example.appmedia3.service.MediaPlayerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow

/**
 * BaseFragment cung cấp việc kết nối đến MediaPlayerService cho các fragment khác
 */
abstract class BaseFragment : Fragment() {

    private val job = SupervisorJob()
    protected val scope = CoroutineScope(Dispatchers.Main + job)

    private var mediaPlayerService: MediaPlayerService? = null
    private var serviceBound = false

    protected val mediaController: MediaPlayerController?
        get() = mediaPlayerService

    // Kết nối đến service
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MediaPlayerService.LocalBinder
            mediaPlayerService = binder.getService()
            serviceBound = true
            onMediaServiceConnected()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            mediaPlayerService = null
            serviceBound = false
            onMediaServiceDisconnected()
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindMediaService()
    }

    override fun onStart() {
        super.onStart()
        if (!serviceBound) {
            bindMediaService()
        }
    }

    override fun onStop() {
        super.onStop()
        // Không unbind service để cho phép phát nền
    }

    override fun onDestroy() {
        super.onDestroy()
        unbindMediaService()
        job.cancel()
    }

    // Cung cấp StateFlow từ Controller cho các hàm collect của thư viện Flow
    protected fun <T> StateFlow<T>.collectInView(
        collect: (T) -> Unit
    ) {
        //scope.collectFlow(this, collect)
    }

    private fun bindMediaService() {
        Intent(requireContext(), MediaPlayerService::class.java).also { intent ->
            requireContext().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
            requireContext().startService(intent)
        }
    }

    private fun unbindMediaService() {
        if (serviceBound) {
            requireContext().unbindService(serviceConnection)
            serviceBound = false
        }
    }

    /**
     * Được gọi khi kết nối đến MediaPlayerService thành công
     */
    protected open fun onMediaServiceConnected() {}

    /**
     * Được gọi khi kết nối đến MediaPlayerService bị ngắt
     */
    protected open fun onMediaServiceDisconnected() {}
}