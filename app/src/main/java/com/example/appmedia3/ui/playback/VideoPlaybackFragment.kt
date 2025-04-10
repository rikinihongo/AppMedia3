package com.example.appmedia3.ui.playback

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.example.appmedia3.R
import com.example.appmedia3.databinding.FragmentVideoPlaybackBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Fragment chính để phát video, xử lý tương tác người dùng và hỗ trợ các tính năng UI nâng cao
 * - Phát video online/offline
 * - Xử lý toàn màn hình
 * - Hỗ trợ xoay màn hình
 * - Cấu trúc sẵn sàng cho Picture-in-Picture
 * - Tự động ẩn/hiện controls
 */
class VideoPlaybackFragment : Fragment() {

    companion object {
        private const val TAG = "VideoPlaybackFragment"
        private const val ARG_VIDEO_URL = "video_url"
        private const val ARG_VIDEO_TITLE = "video_title"
        private const val ARG_IS_ONLINE = "is_online"
        private const val CONTROLS_HIDE_TIMEOUT_MS = 3500L

        @JvmStatic
        fun newInstance(videoUrl: String, videoTitle: String = "", isOnline: Boolean = true) =
            VideoPlaybackFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_VIDEO_URL, videoUrl)
                    putString(ARG_VIDEO_TITLE, videoTitle)
                    putBoolean(ARG_IS_ONLINE, isOnline)
                }
            }
    }

    private var _binding: FragmentVideoPlaybackBinding? = null
    private val binding get() = _binding!!
    private lateinit var playerManager: VideoPlayerManager
    private var videoUrl: String? = null
    private var videoTitle: String? = null
    private var isOnline: Boolean = true
    private var isFullScreen = false
    private var hideControlsJob: Job? = null

    private val backPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            //if (isFullScreen) toggleFullScreen() else findNavController().navigateUp()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            videoUrl = it.getString(ARG_VIDEO_URL)
            videoTitle = it.getString(ARG_VIDEO_TITLE)
            isOnline = it.getBoolean(ARG_IS_ONLINE, true)
        }
        if (videoUrl.isNullOrEmpty()) {
            Log.e(TAG, "No video URL provided")
            Toast.makeText(context, "Video URL không hợp lệ", Toast.LENGTH_SHORT).show()
            //findNavController().navigateUp()
        }
        requireActivity().onBackPressedDispatcher.addCallback(this, backPressedCallback)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVideoPlaybackBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.videoContainer.setAspectRatio(16f / 9f)
        setupToolbar()
        setupVideoPlayer()
        setupPlayerControls()
        startPlayback()
    }

    private fun setupToolbar() {
        binding.toolbar.apply {
            title = videoTitle ?: "Video"
            setNavigationOnClickListener {
                //findNavController().navigateUp()
            }
        }
    }

    private fun setupVideoPlayer() {
        playerManager = VideoPlayerManager(requireContext(), binding.playerView).apply {
            lifecycle.addObserver(this)
            setPlaybackStateListener(object : VideoPlayerManager.PlaybackStateListener {
                override fun onPlaybackStateChanged(state: Int) {
                    when (state) {
                        Player.STATE_READY -> hideControlsWithDelay()
                        Player.STATE_BUFFERING -> showControls(true)
                        Player.STATE_ENDED -> showControls(true)
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying) hideControlsWithDelay() else showControls(true)
                    updatePlayPauseButton(isPlaying)
                }

                override fun onPlaybackError(errorMessage: String) {
                    Toast.makeText(context, "Lỗi phát: $errorMessage", Toast.LENGTH_SHORT).show()
                    showControls(true)
                }

                override fun onPlaybackEnded() {
                    showControls(true)
                }

                override fun onVideoSizeChanged(width: Int, height: Int) {
                    if (width > 0 && height > 0) {
                        binding.videoContainer.setAspectRatio(width.toFloat() / height)
                    }
                }
            })
            initialize()
        }
    }

    private fun setupPlayerControls() {
        binding.playerView.findViewById<View>(R.id.exo_play_pause)?.setOnClickListener {
            playerManager.togglePlayPause()
        }
        binding.playerView.findViewById<View>(R.id.exo_fullscreen)?.setOnClickListener {
            toggleFullScreen()
        }
    }

    private fun startPlayback() {
        videoUrl?.let { url ->
            playerManager.playVideo(url, videoTitle ?: "Video", isOnline)
        }
    }

    private fun toggleFullScreen() {
        isFullScreen = !isFullScreen
        val window = requireActivity().window
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        if (isFullScreen) {
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
            insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            binding.appBarLayout.visibility = View.GONE
            requireActivity().requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        } else {
            insetsController.show(WindowInsetsCompat.Type.systemBars())
            binding.appBarLayout.visibility = View.VISIBLE
            requireActivity().requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        updateFullscreenButton()
    }

    private fun showControls(show: Boolean) {
        if (show) binding.playerView.showController() else binding.playerView.hideController()
    }

    private fun hideControlsWithDelay() {
        hideControlsJob?.cancel()
        hideControlsJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(CONTROLS_HIDE_TIMEOUT_MS)
            if (isActive && playerManager.isPlaying()) showControls(false)
        }
    }

    private fun updatePlayPauseButton(isPlaying: Boolean) {
        val playPauseButton = binding.playerView.findViewById<View>(R.id.exo_play_pause)
        playPauseButton?.setBackgroundResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play)
    }

    private fun updateFullscreenButton() {
        val fullscreenButton = binding.playerView.findViewById<View>(R.id.exo_fullscreen)
        fullscreenButton?.setBackgroundResource(if (isFullScreen) R.drawable.ic_fullscreen_exit else R.drawable.ic_fullscreen)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        hideControlsJob?.cancel()
        _binding = null
    }
}