package com.example.appmedia3.ui.playback2

import android.annotation.SuppressLint
import android.app.PictureInPictureParams
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.example.appmedia3.R
import com.google.android.material.slider.Slider
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
@SuppressLint("NewApi")
class VideoPlayerActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "VideoPlayerActivity"
        private const val PIP_ACTION = "com.example.videoplayer.PIP_TOGGLE"

        // Intent extra keys
        const val EXTRA_VIDEO_ITEM = "extra_video_item"
        const val EXTRA_VIDEO_LIST = "extra_video_list"
        const val EXTRA_START_POSITION = "extra_start_position"
    }

    private val viewModel: VideoPlayerViewModel by viewModels()

    // UI Components
    private lateinit var playerView: PlayerView
    private lateinit var loadingProgressBar: ProgressBar
    private lateinit var controlsContainer: ConstraintLayout
    private lateinit var titleTextView: TextView
    private lateinit var authorTextView: TextView
    private lateinit var timePositionTextView: TextView
    private lateinit var durationTextView: TextView
    private lateinit var playPauseButton: ImageButton
    private lateinit var previousButton: ImageButton
    private lateinit var nextButton: ImageButton
    private lateinit var seekForwardButton: ImageButton
    private lateinit var seekBackwardButton: ImageButton
    private lateinit var pipButton: ImageButton
    private lateinit var fullscreenButton: ImageButton
    private lateinit var backButton: ImageButton
    private lateinit var progressSlider: Slider

    // Service
    private var videoPlayerService: VideoPlayerService? = null
    private var isBound = false

    // Video data
    private var videoItem: VideoItem? = null
    private var videoList: ArrayList<VideoItem>? = null
    private var startPosition: Int = 0
    private var wasPlayingBeforePip = true

    // Broadcast receiver for PiP toggle
    private val pipReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == PIP_ACTION) {
                enterPictureInPictureMode()
            }
        }
    }

    // Service connection
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as VideoPlayerService.LocalBinder
            videoPlayerService = binder.getService()
            isBound = true

            // Kết nối PlayerView với player từ service
            setupPlayerView()

            // Bắt đầu phát video
            playVideo()

            // Bắt đầu theo dõi trạng thái player
            observePlayerState()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            videoPlayerService = null
            isBound = false
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_video_player)
        // Cài đặt full screen
        setupFullScreen()

        // Khởi tạo UI components
        initializeViews()

        // Lấy dữ liệu từ intent
        //processIntent()

        // Khởi động và kết nối với service
        startAndBindService()

        // Đăng ký broadcast receiver cho PiP
        registerReceiver(pipReceiver, IntentFilter(PIP_ACTION), RECEIVER_EXPORTED)
    }

    override fun onStart() {
        super.onStart()
        videoItem = VideoItem(
            id = "1",
            title = "Big Buck Bunny",
            description = "Big Buck Bunny movie from the Blender Foundation",
            author = "Blender Foundation",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            thumbnailUrl = "https://peach.blender.org/wp-content/uploads/bbb-splash.png",
            duration = 596000
        )
        if (!isBound) {
            startAndBindService()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isInPictureInPictureMode) {
            unbindService()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(pipReceiver)
        } catch (e: Exception) {
            Log.e(TAG, "Error unregistering PiP receiver", e)
        }
        unbindService()
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)

        if (isInPictureInPictureMode) {
            // Đã vào chế độ PiP
            videoPlayerService?.onPipModeEntered()

            // Ẩn tất cả controls
            controlsContainer.visibility = View.GONE
            playerView.useController = false

            // Nhớ trạng thái playing
            wasPlayingBeforePip = videoPlayerService?.playerState?.value == PlayerState.Playing
        } else {
            // Đã thoát chế độ PiP
            videoPlayerService?.onPipModeExited()

            // Hiển thị lại controls
            controlsContainer.visibility = View.VISIBLE
            playerView.useController = true

            // Khôi phục trạng thái playing
            if (wasPlayingBeforePip) {
                videoPlayerService?.player?.play()
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Tự động vào chế độ PiP khi người dùng rời khỏi ứng dụng
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) &&
            !isInPictureInPictureMode
        ) {
            enterPictureInPictureMode()
        }
    }

    private fun setupFullScreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        window.decorView.setOnApplyWindowInsetsListener { view, windowInsets ->
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
            view.onApplyWindowInsets(windowInsets)
        }
    }

    private fun initializeViews() {
        playerView = findViewById(R.id.player_view)
        loadingProgressBar = findViewById(R.id.loading_progress)
        controlsContainer = findViewById(R.id.controls_container)
        titleTextView = findViewById(R.id.video_title)
        authorTextView = findViewById(R.id.video_author)
        timePositionTextView = findViewById(R.id.time_position)
        durationTextView = findViewById(R.id.duration)
        playPauseButton = findViewById(R.id.play_pause_button)
        previousButton = findViewById(R.id.previous_button)
        nextButton = findViewById(R.id.next_button)
        seekForwardButton = findViewById(R.id.seek_forward_button)
        seekBackwardButton = findViewById(R.id.seek_backward_button)
        pipButton = findViewById(R.id.pip_button)
        fullscreenButton = findViewById(R.id.fullscreen_button)
        backButton = findViewById(R.id.back_button)
        progressSlider = findViewById(R.id.progress_slider)

        // Thiết lập sự kiện click
        setupClickListeners()
    }

    private fun setupClickListeners() {
        playPauseButton.setOnClickListener {
            videoPlayerService?.togglePlayPause()
        }

        previousButton.setOnClickListener {
            videoPlayerService?.playPrevious()
        }

        nextButton.setOnClickListener {
            videoPlayerService?.playNext()
        }

        seekForwardButton.setOnClickListener {
            videoPlayerService?.seekForward()
        }

        seekBackwardButton.setOnClickListener {
            videoPlayerService?.seekBackward()
        }

        pipButton.setOnClickListener {
            enterPictureInPictureMode()
        }

        fullscreenButton.setOnClickListener {
            toggleFullScreen()
        }

        backButton.setOnClickListener {
            onBackPressed()
        }

        // Progress slider
        progressSlider.addOnChangeListener { slider, value, fromUser ->
            if (fromUser) {
                videoPlayerService?.seekTo(value.toLong())
                updateTimePosition(value.toLong())
            }
        }
    }

    private fun processIntent() {
        intent?.let { intent ->
            videoItem = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(EXTRA_VIDEO_ITEM, VideoItem::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(EXTRA_VIDEO_ITEM)
            }
            //fake
            videoList = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayListExtra(EXTRA_VIDEO_LIST, VideoItem::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayListExtra(EXTRA_VIDEO_LIST)
            }

            startPosition = intent.getIntExtra(EXTRA_START_POSITION, 0)
        }
    }

    private fun startAndBindService() {
        // Khởi động service
        val serviceIntent = Intent(this, VideoPlayerService::class.java)
        startForegroundService(serviceIntent)

        // Kết nối với service
        bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    private fun unbindService() {
        if (isBound) {
            try {
                unbindService(serviceConnection)
            } catch (e: Exception) {
                Log.e(TAG, "Error unbinding service", e)
            }
            isBound = false
        }
    }

    private fun setupPlayerView() {
        videoPlayerService?.player?.let { player ->
            playerView.player = player

            // Thiết lập các tùy chọn cho PlayerView
            playerView.useController = true
            playerView.controllerAutoShow = true
            playerView.controllerHideOnTouch = true
            playerView.setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)

            // Lắng nghe sự kiện player
            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    updateUI(state)
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    updatePlayPauseButton(isPlaying)
                }

                override fun onPositionDiscontinuity(
                    oldPosition: Player.PositionInfo,
                    newPosition: Player.PositionInfo,
                    reason: Int
                ) {
                    updateTimeInfo()
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    updateVideoInfo()
                }
            })
        }
    }

    private fun playVideo() {
        videoPlayerService?.let { service ->
            if (videoItem != null) {
                // Phát một video
                service.playVideo(videoItem!!)
            } else if (videoList != null && videoList!!.isNotEmpty()) {
                // Phát danh sách video
                service.playVideoList(videoList!!, startPosition)
            } else {
                Toast.makeText(this, "Không có video để phát", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun observePlayerState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                videoPlayerService?.playerState?.collectLatest { state ->
                    when (state) {
                        is PlayerState.Loading, is PlayerState.Buffering -> {
                            loadingProgressBar.visibility = View.VISIBLE
                        }

                        is PlayerState.Playing -> {
                            loadingProgressBar.visibility = View.GONE
                            updatePlayPauseButton(true)
                            startProgressUpdates()
                        }

                        is PlayerState.Paused -> {
                            loadingProgressBar.visibility = View.GONE
                            updatePlayPauseButton(false)
                        }

                        is PlayerState.Error -> {
                            loadingProgressBar.visibility = View.GONE
                            Toast.makeText(
                                this@VideoPlayerActivity,
                                "Lỗi: ${(state as PlayerState.Error).message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }

                        is PlayerState.Ended -> {
                            updatePlayPauseButton(false)
                        }

                        else -> {
                            loadingProgressBar.visibility = View.GONE
                        }
                    }
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                videoPlayerService?.currentVideo?.collectLatest { video ->
                    video?.let {
                        titleTextView.text = it.title
                        authorTextView.text = it.author
                        updateTimeInfo()
                    }
                }
            }
        }
    }

    private fun startProgressUpdates() {
        lifecycleScope.launch {
            while (videoPlayerService?.playerState?.value == PlayerState.Playing) {
                videoPlayerService?.player?.let { player ->
                    updateTimeInfo()

                    // Cập nhật slider
                    progressSlider.value = player.currentPosition.toFloat()
                }
                kotlinx.coroutines.delay(1000) // Cập nhật mỗi giây
            }
        }
    }

    private fun updateUI(playbackState: Int) {
        when (playbackState) {
            Player.STATE_READY -> {
                loadingProgressBar.visibility = View.GONE
                updateTimeInfo()
                updateVideoInfo()
            }

            Player.STATE_BUFFERING -> {
                loadingProgressBar.visibility = View.VISIBLE
            }

            Player.STATE_ENDED -> {
                updatePlayPauseButton(false)
            }

            Player.STATE_IDLE -> {
                loadingProgressBar.visibility = View.GONE
            }
        }
    }

    private fun updatePlayPauseButton(isPlaying: Boolean) {
        playPauseButton.setImageResource(
            if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        )
    }

    private fun updateTimeInfo() {
        videoPlayerService?.player?.let { player ->
            val currentPosition = player.currentPosition
            val duration = player.duration

            timePositionTextView.text = formatDuration(currentPosition)
            durationTextView.text = formatDuration(duration)

            // Cập nhật giới hạn cho slider
            if (duration > 0) {
                progressSlider.valueTo = duration.toFloat()
            }
        }
    }

    private fun updateTimePosition(position: Long) {
        timePositionTextView.text = formatDuration(position)
    }

    private fun updateVideoInfo() {
        videoPlayerService?.currentVideo?.value?.let { video ->
            titleTextView.text = video.title
            authorTextView.text = video.author
        }
    }

    @SuppressLint("DefaultLocale")
    private fun formatDuration(durationMs: Long): String {
        val hours = TimeUnit.MILLISECONDS.toHours(durationMs)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(durationMs) % 60
        val seconds = TimeUnit.MILLISECONDS.toSeconds(durationMs) % 60

        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }

    override fun enterPictureInPictureMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            val params =
                videoPlayerService?.getPipParams() ?: PictureInPictureParams.Builder().build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                enterPictureInPictureMode(params)
            }
        } else {
            Toast.makeText(this, "Thiết bị không hỗ trợ chế độ PiP", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggleFullScreen() {
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)

        if (windowInsetsController.isAppearanceLightStatusBars) {
            // Đang full screen, thoát full screen
            windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
            windowInsetsController.isAppearanceLightStatusBars = false
            fullscreenButton.setImageResource(R.drawable.ic_fullscreen)
        } else {
            // Không full screen, vào full screen
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
            windowInsetsController.isAppearanceLightStatusBars = true
            fullscreenButton.setImageResource(R.drawable.ic_fullscreen_exit)
        }
    }
}