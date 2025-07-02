package com.sonpxp.appmedia3.tube.ui.tube

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.viewModels
import com.pierfrancescosoffritti.androidyoutubeplayer.core.customui.DefaultPlayerUiController
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.FullscreenListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.utils.YouTubePlayerTracker
import com.sonpxp.appmedia3.databinding.FragmentTubeBinding
import com.sonpxp.appmedia3.ui.base.BaseFragment

class TubeFragment : BaseFragment<FragmentTubeBinding>(FragmentTubeBinding::inflate) {

    companion object {
        fun newInstance() = TubeFragment()
        private const val KEY_VIDEO_ID = "video_id"
        private const val KEY_POSITION = "current_position"
        private const val DEFAULT_VIDEO_ID = "knW7-x7Y7RE"
    }

    private val viewModel: TubeViewModel by viewModels()

    // Player state
    private var player: YouTubePlayer? = null
    private var tracker: YouTubePlayerTracker? = null
    private var currentVideoId = DEFAULT_VIDEO_ID
    private var currentPosition = 0f

    // Fullscreen state
    private var isFullscreen = false
    private var fullscreenContainer: ViewGroup? = null
    private var exitFullscreenCallback: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.apply {
            currentVideoId = getString(KEY_VIDEO_ID, DEFAULT_VIDEO_ID)
            currentPosition = getFloat(KEY_POSITION, 0f)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupYouTubePlayer()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (isFullscreen) {
            fullscreenContainer?.post { updateSystemUI(show = false) }
        }
    }

    private fun setupYouTubePlayer() {
        with(binding.youtubePlayerView) {
            lifecycle.addObserver(this)

            val options = IFramePlayerOptions.Builder()
                .controls(1)
                .rel(0)
                .ivLoadPolicy(3)
                .ccLoadPolicy(1)
                .autoplay(0)
                .fullscreen(1)
                .build()

            initialize(createPlayerListener(), options)
            addFullscreenListener(createFullscreenListener())
        }

        binding.btnFullscreen.setOnClickListener {
            player?.toggleFullscreen()
        }
    }

    private fun createPlayerListener() = object : AbstractYouTubePlayerListener() {
        override fun onReady(youTubePlayer: YouTubePlayer) {

            player = youTubePlayer
            tracker = YouTubePlayerTracker().also(youTubePlayer::addListener)

            if (currentPosition > 0) {
                youTubePlayer.loadVideo(currentVideoId, currentPosition)
            } else {
                youTubePlayer.cueVideo(currentVideoId, 0f)
            }
        }

        override fun onStateChange(
            youTubePlayer: YouTubePlayer,
            state: PlayerConstants.PlayerState
        ) {
            // State handling is managed by tracker
            when (state) {
                PlayerConstants.PlayerState.ENDED,
                PlayerConstants.PlayerState.PAUSED,
                PlayerConstants.PlayerState.VIDEO_CUED -> {
                    // Handle pause states if needed
                }

                PlayerConstants.PlayerState.PLAYING -> {
                    // Handle play state if needed
                }

                PlayerConstants.PlayerState.BUFFERING -> {
                    // Handle buffering if needed
                }

                else -> {}
            }
        }

        override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) {
            currentPosition = second
        }

        override fun onError(
            youTubePlayer: YouTubePlayer,
            error: PlayerConstants.PlayerError
        ) {
            // Handle errors - could emit to viewModel or show toast
            val message = when (error) {
                PlayerConstants.PlayerError.VIDEO_NOT_FOUND -> "Video not found"
                PlayerConstants.PlayerError.VIDEO_NOT_PLAYABLE_IN_EMBEDDED_PLAYER ->
                    "Video cannot be played in embedded player"

                else -> "An error occurred"
            }
            // TODO: Show error to user
        }
    }

    private fun createFullscreenListener() = object : FullscreenListener {
        override fun onEnterFullscreen(fullscreenView: View, exitFullscreen: () -> Unit) {
            enterFullscreenMode(fullscreenView, exitFullscreen)
        }

        override fun onExitFullscreen() {
            exitFullscreenMode()
        }
    }

    private fun enterFullscreenMode(fullscreenView: View, exitFullscreen: () -> Unit) {
        isFullscreen = true
        exitFullscreenCallback = exitFullscreen

        with(requireActivity()) {
            updateSystemUI(show = false)
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            (this as? AppCompatActivity)?.supportActionBar?.hide()

            fullscreenContainer = FrameLayout(this).apply {
                setBackgroundColor(Color.BLACK)
                addView(
                    fullscreenView, ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            findViewById<ViewGroup>(android.R.id.content).addView(fullscreenContainer)
        }
    }

    private fun exitFullscreenMode() {
        isFullscreen = false

        with(requireActivity()) {
            updateSystemUI(show = true)
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            (this as? AppCompatActivity)?.supportActionBar?.show()

            fullscreenContainer?.let {
                findViewById<ViewGroup>(android.R.id.content).removeView(it)
            }
        }

        fullscreenContainer = null
        exitFullscreenCallback = null
    }

    private fun updateSystemUI(show: Boolean) {
        requireActivity().window.let { window ->
            WindowCompat.setDecorFitsSystemWindows(window, show)

            WindowInsetsControllerCompat(window, window.decorView).apply {
                if (show) {
                    show(WindowInsetsCompat.Type.systemBars())
                } else {
                    hide(WindowInsetsCompat.Type.systemBars())
                    systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            }
        }
    }

    // Public API methods
    fun loadVideo(videoId: String, startTime: Float = 0f) {
        currentVideoId = videoId
        currentPosition = startTime
        player?.loadVideo(videoId, startTime)
    }

    fun cueVideo(videoId: String, startTime: Float = 0f) {
        currentVideoId = videoId
        currentPosition = startTime
        player?.cueVideo(videoId, startTime)
    }

    fun seekTo(seconds: Float) = player?.seekTo(seconds)
    fun play() = player?.play()
    fun pause() = player?.pause()
    fun mute() = player?.mute()
    fun unMute() = player?.unMute()
    fun setVolume(percent: Int) = player?.setVolume(percent)

    // Player info getters
    fun getPlayerInfo() = PlayerInfo(
        videoId = tracker?.videoId,
        currentPosition = tracker?.currentSecond ?: currentPosition,
        duration = tracker?.videoDuration ?: 0f,
        isPlaying = tracker?.state == PlayerConstants.PlayerState.PLAYING,
        playerState = tracker?.state,
        isFullscreen = isFullscreen
    )

    fun onBackPressed(): Boolean {
        if (isFullscreen) {
            exitFullscreenCallback?.invoke()
            return true
        }
        return false
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.apply {
            putString(KEY_VIDEO_ID, tracker?.videoId ?: currentVideoId)
            putFloat(KEY_POSITION, tracker?.currentSecond ?: currentPosition)
        }
    }

    override fun onPause() {
        super.onPause()
        player?.pause()
    }

    override fun onDestroyView() {
        super.onDestroyView()

        if (isFullscreen) {
            exitFullscreenCallback?.invoke()
        }

        tracker?.let { player?.removeListener(it) }
        lifecycle.removeObserver(binding.youtubePlayerView)

        player = null
        tracker = null
        fullscreenContainer = null
        exitFullscreenCallback = null
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFullscreen) {
            requireActivity().requestedOrientation =
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    data class PlayerInfo(
        val videoId: String?,
        val currentPosition: Float,
        val duration: Float,
        val isPlaying: Boolean,
        val playerState: PlayerConstants.PlayerState?,
        val isFullscreen: Boolean
    ) {
        val progress: Float
            get() = if (duration > 0) (currentPosition / duration) * 100f else 0f
    }
}