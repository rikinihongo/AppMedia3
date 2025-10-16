package com.sonpxp.appmedia3.ui.simple

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.activity.OnBackPressedCallback
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.Fragment
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import com.sonpxp.appmedia3.databinding.FragmentSimpleVideoBinding


class SimpleVideoFragment : Fragment() {

    private var _binding: FragmentSimpleVideoBinding? = null
    private val binding get() = _binding!!
    private var player: ExoPlayer? = null
    private var isFullScreen = false
    private var videoUrl: String? = null
    private var originalOrientation: Int = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        videoUrl = arguments?.getString("video_url")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSimpleVideoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Lưu hướng màn hình ban đầu
        originalOrientation = requireActivity().requestedOrientation
        setupBackPressHandler()
        // Thiết lập toolbar
        binding.toolbar.setNavigationOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }

        // Khởi tạo ExoPlayer
        initializePlayer()

        // Xử lý sự kiện nút toàn màn hình
        binding.playerView.setFullscreenButtonClickListener { isFullScreenClicked ->
            isFullScreen = isFullScreenClicked
            toggleFullScreen()
        }

        // Đảm bảo tỷ lệ 16:9
        binding.videoContainer.setAspectRatio(16f / 9f)
    }

    private fun setupBackPressHandler() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (isFullScreen) {
                        isFullScreen = false
                        // Thoát chế độ toàn màn hình khi nhấn back
                        toggleFullScreen()
                    } else {
                        // Thoát fragment
                        isEnabled = false
                        requireActivity().onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        )
    }

    private fun initializePlayer() {
        player = ExoPlayer.Builder(requireContext()).build().apply {
            binding.playerView.player = this
            val mediaItem = MediaItem.fromUri(videoUrl ?: return@apply)
            setMediaItem(mediaItem)
            prepare()
            playWhenReady = true
        }
    }

    private fun toggleFullScreen() {
        val activity = requireActivity()
        val window = activity.window

        if (isFullScreen) {
            // Fullscreen mode
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            configureSystemBars(window, hide = true)
            configureLayout(
                appBarVisible = false,
                containerHeight = ViewGroup.LayoutParams.MATCH_PARENT,
                playerResize = AspectRatioFrameLayout.RESIZE_MODE_FIT,
                containerResize = AspectRatioFrameLayout.RESIZE_MODE_FILL
            )
        } else {
            // Normal mode - restore original state
            activity.requestedOrientation = originalOrientation
            configureSystemBars(window, hide = false)
            configureLayout(
                appBarVisible = true,
                containerHeight = ViewGroup.LayoutParams.WRAP_CONTENT,
                playerResize = AspectRatioFrameLayout.RESIZE_MODE_FIT,
                containerResize = AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
            )
        }
    }

    private fun configureSystemBars(window: Window, hide: Boolean) {
        WindowCompat.setDecorFitsSystemWindows(window, !hide)
        WindowInsetsControllerCompat(window, binding.playerView).apply {
            if (hide) {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    private fun configureLayout(
        appBarVisible: Boolean,
        containerHeight: Int,
        playerResize: Int,
        containerResize: Int
    ) {
        binding.appBarLayout.visibility = if (appBarVisible) View.VISIBLE else View.GONE
        binding.videoContainer.layoutParams = binding.videoContainer.layoutParams.apply {
            height = containerHeight
        }
        binding.playerView.resizeMode = playerResize
        binding.videoContainer.resizeMode = containerResize
    }

    /*private fun toggleFullScreen() {
        val activity = requireActivity()
        if (isFullScreen) {
            // Chuyển sang chế độ toàn màn hình (landscape)
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            WindowCompat.setDecorFitsSystemWindows(activity.window, false)
            WindowInsetsControllerCompat(activity.window, binding.playerView).let { controller ->
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
            binding.appBarLayout.visibility = View.GONE
            binding.videoContainer.layoutParams = binding.videoContainer.layoutParams.apply {
                height = ViewGroup.LayoutParams.MATCH_PARENT
            }
            // Thay đổi resize_mode để lấp đầy màn hình
            binding.playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            binding.videoContainer.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
        } else {
            // Thoát chế độ toàn màn hình (khôi phục orientation ban đầu)
            activity.requestedOrientation = originalOrientation
            WindowCompat.setDecorFitsSystemWindows(activity.window, true)
            WindowInsetsControllerCompat(activity.window, binding.playerView).show(
                WindowInsetsCompat.Type.systemBars()
            )
            binding.appBarLayout.visibility = View.VISIBLE
            binding.videoContainer.layoutParams = binding.videoContainer.layoutParams.apply {
                height = ViewGroup.LayoutParams.WRAP_CONTENT
            }
            // Khôi phục resize_mode về fit để giữ tỷ lệ 16:9
            binding.playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            binding.videoContainer.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
        }
    }*/

    override fun onPause() {
        super.onPause()
        player?.pause()
    }

    override fun onResume() {
        super.onResume()
        player?.play()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        player?.release()
        player = null
        _binding = null
        // Khôi phục orientation khi Fragment bị hủy
        requireActivity().requestedOrientation = originalOrientation
    }

    companion object {
        fun newInstance(videoUrl: String): SimpleVideoFragment {
            return SimpleVideoFragment().apply {
                arguments = Bundle().apply {
                    putString("video_url", videoUrl)
                }
            }
        }
    }
}