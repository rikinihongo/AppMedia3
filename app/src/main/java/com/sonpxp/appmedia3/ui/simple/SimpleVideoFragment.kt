package com.sonpxp.appmedia3.ui.simple

import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ads.AdsMediaSource
import com.sonpxp.appmedia3.databinding.FragmentSimpleVideoBinding

/**
 * Fragment phát video với hỗ trợ mid-roll ads từ server.
 *
 * Luồng hoạt động:
 * - Nếu [advertisements] rỗng → player thuần, không ads
 * - Nếu có ads → dùng [ManualAdsLoader] + [DefaultMediaSourceFactory.setLocalAdInsertionComponents]
 *
 * Usage: SimpleVideoFragment.newInstance(videoUrl)
 */
@UnstableApi
class SimpleVideoFragment : Fragment() {

    private var _binding: FragmentSimpleVideoBinding? = null
    private val binding get() = _binding!!

    private var player: ExoPlayer? = null
    private var adsLoader: ManualAdsLoader? = null
    private var videoUrl: String? = null

    private var isAdPlaying = false
    private var skipTimer: CountDownTimer? = null

    /** Tự động skip ad sau khi đếm ngược xong */
    var autoSkipEnabled = false

    // TODO: thay bằng data từ API response
    private val advertisements = listOf(
        Advertisement(
            id = 101, type = 1, seenMinute = "2", secondConvert = 5,
            videoUrl = "https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/720/Big_Buck_Bunny_720_10s_1MB.mp4"
        ),
        Advertisement(
            id = 102, type = 1, seenMinute = "5", secondConvert = 12,
            videoUrl = "https://test-videos.co.uk/vids/sintel/mp4/av1/720/Sintel_720_10s_1MB.mp4"
        ),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        videoUrl = arguments?.getString(ARG_VIDEO_URL)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSimpleVideoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.videoContainer.setAspectRatio(16f / 9f)

        if (advertisements.isEmpty()) initPlayerOnly() else initPlayerWithAds()
    }

    override fun onStart() {
        super.onStart()
        player?.playWhenReady = true
    }

    override fun onStop() {
        super.onStop()
        player?.playWhenReady = false
    }

    override fun onDestroyView() {
        releasePlayer()
        _binding = null
        super.onDestroyView()
    }

    /** Khởi tạo player không có ads. */
    private fun initPlayerOnly() {
        player = ExoPlayer.Builder(requireContext()).build()
        binding.playerView.player = player
        player?.setMediaItem(MediaItem.fromUri(videoUrl ?: return))
        player?.prepare()
        player?.playWhenReady = true
    }

    /**
     * Khởi tạo player với ads.
     *
     * [ManualAdsLoader] cung cấp [AdPlaybackState] cho [DefaultMediaSourceFactory]
     * thông qua [AdsLoader.Provider], factory tự wrap content thành [AdsMediaSource].
     * [MediaItem] phải có [MediaItem.AdsConfiguration] để factory nhận biết cần chèn ads.
     */
    private fun initPlayerWithAds() {
        val url = videoUrl ?: return

        adsLoader = ManualAdsLoader(advertisements, url)

        val mediaSourceFactory = DefaultMediaSourceFactory(DefaultDataSource.Factory(requireContext()))
            .setLocalAdInsertionComponents(adsLoader!!.provider, binding.playerView)

        player = ExoPlayer.Builder(requireContext())
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .also {
                it.addListener(playerListener)
                binding.playerView.player = it
                adsLoader!!.setPlayer(it)
            }

        val adsId = "ads_${url.hashCode()}"
        player?.setMediaItem(
            MediaItem.Builder()
                .setUri(url)
                .setAdsConfiguration(
                    MediaItem.AdsConfiguration.Builder(Uri.parse("ads://manual/$adsId"))
                        .setAdsId(adsId)
                        .build()
                )
                .build()
        )
        player?.prepare()
        player?.playWhenReady = true
    }

    private fun releasePlayer() {
        skipTimer?.cancel()
        skipTimer = null
        player?.removeListener(playerListener)
        adsLoader?.setPlayer(null)
        player?.release()
        player = null
        adsLoader?.release()
        adsLoader = null
    }

    private val playerListener = object : Player.Listener {

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            val nowPlayingAd = player?.isPlayingAd ?: false
            when {
                nowPlayingAd && !isAdPlaying -> onAdStarted()
                !nowPlayingAd && isAdPlaying -> onAdEnded(oldPosition.adGroupIndex)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            // Edge case: STATE_ENDED xảy ra trong khi ad đang chạy
            if (playbackState == Player.STATE_ENDED && isAdPlaying) {
                onAdEnded(C.INDEX_UNSET)
            }
        }
    }

    private fun onAdStarted() {
        isAdPlaying = true
        showSkipButton()
    }

    /**
     * Gọi khi ad kết thúc tự nhiên (không phải do user skip).
     * Thông báo cho [ManualAdsLoader] để đánh dấu ad đã xem,
     * tránh load lại ad khi người dùng tua ngược.
     */
    private fun onAdEnded(adGroupIndex: Int) {
        if (adGroupIndex != C.INDEX_UNSET) {
            //adsLoader?.markAdCompleted(adGroupIndex)
            adsLoader?.skipAd(adGroupIndex)
        }
        isAdPlaying = false
        hideSkipButton()
    }

    private fun showSkipButton() {
        binding.btnSkipAd.apply {
            visibility = View.VISIBLE
            isEnabled = false
            text = "Bỏ qua sau 5s"
            setOnClickListener { skipCurrentAd() }
        }

        skipTimer?.cancel()
        skipTimer = object : CountDownTimer(SKIP_DELAY_MS, 1_000) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = (millisUntilFinished / 1000) + 1
                binding.btnSkipAd.text = "Bỏ qua sau ${sec}s"
            }
            override fun onFinish() {
                binding.btnSkipAd.isEnabled = true
                binding.btnSkipAd.text = "Bỏ qua"
                if (autoSkipEnabled) skipCurrentAd()
            }
        }.start()
    }

    private fun hideSkipButton() {
        skipTimer?.cancel()
        binding.btnSkipAd.apply {
            visibility = View.GONE
            setOnClickListener(null)
        }
        isAdPlaying = false
    }

    /**
     * Skip ad hiện tại:
     * 1. Báo [ManualAdsLoader] đánh dấu ad là SKIPPED → player không load lại khi tua
     * 2. Cập nhật [AdPlaybackState] → [AdsMediaSource] tự chuyển về content
     */
    private fun skipCurrentAd() {
        val p = player ?: return
        val adGroupIndex = p.currentAdGroupIndex
        if (adGroupIndex != C.INDEX_UNSET && p.isPlayingAd) {
            adsLoader?.skipAd(adGroupIndex)
        }
        hideSkipButton()
    }

    companion object {
        private const val ARG_VIDEO_URL = "video_url"
        private const val SKIP_DELAY_MS = 5_000L

        fun newInstance(videoUrl: String) = SimpleVideoFragment().apply {
            arguments = Bundle().apply { putString(ARG_VIDEO_URL, videoUrl) }
        }
    }
}
