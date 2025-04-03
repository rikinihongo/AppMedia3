package com.example.appmedia3.ui.ima

import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.appmedia3.databinding.ActivityPlayerBinding
import androidx.core.view.isVisible
import org.json.JSONArray
import org.json.JSONException
import java.util.PriorityQueue
import java.util.Comparator

class SimpleAdPlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPlayerBinding
    private lateinit var player: ExoPlayer

    // Định nghĩa lớp AdItem để lưu thông tin quảng cáo
    data class AdItem(
        val id: String,
        val link: String,
        val startTime: Long,
        var played: Boolean = false
    )

    // Queue cho các quảng cáo, sắp xếp theo thời gian bắt đầu
    private val adQueue = PriorityQueue<AdItem>(Comparator<AdItem> { a1, a2 ->
        a1.startTime.compareTo(a2.startTime)
    })

    // Biến theo dõi trạng thái
    private var contentUri: String? = null
    private var currentAdItem: AdItem? = null
    private var positionBeforeAd: Long = 0L
    private var canSkipAd = false
    private var skipTimer: CountDownTimer? = null
    private val skipDelay = 5000L // 5 giây trước khi có thể bỏ qua
    private val TAG = "AdvancedAdPlayerActivity"
    private var isPlayingAd = false // Biến để theo dõi đang phát quảng cáo hay không
    private lateinit var positionTrackingHandler: Handler
    private lateinit var positionTrackingRunnable: Runnable
    private var contentMediaItem: MediaItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Lấy đường dẫn nội dung chính từ Intent
        contentUri = intent.getStringExtra("CONTENT_URI")
        if (contentUri.isNullOrEmpty()) {
            Log.e(TAG, "No content URI provided")
            finish()
            return
        }

        // Khởi tạo handler để theo dõi vị trí
        positionTrackingHandler = Handler(Looper.getMainLooper())

        // Lấy danh sách quảng cáo từ Intent
        val adsJsonArray = intent.getStringExtra("ADS_JSON_ARRAY")
        if (!adsJsonArray.isNullOrEmpty()) {
            try {
                parseAdsFromJson(adsJsonArray)
            } catch (e: JSONException) {
                Log.e(TAG, "Error parsing ads JSON: ${e.message}")
            }
        }

        // Khởi tạo player
        player = ExoPlayer.Builder(this).build()
        binding.playerView.player = player

        // Thiết lập ban đầu cho PlayerView - hiển thị controls cho video chính
        showPlayerControls(true)

        // Ẩn nút bỏ qua ban đầu
        binding.customSkipContainer.visibility = View.GONE

        // Thiết lập sự kiện click cho nút bỏ qua quảng cáo
        binding.skipButton.setOnClickListener {
            if (canSkipAd) {
                Log.d(TAG, "Skip button clicked - skipping ad")
                skipAdAndResumeContent()
            } else {
                Log.d(TAG, "Skip button clicked but not yet skippable")
            }
        }

        // Bắt đầu phát nội dung
        if (hasPreRollAd()) {
            // Nếu có preroll ad (quảng cáo ở giây 0), phát quảng cáo trước
            Log.d(TAG, "Playing pre-roll ad first, then content")
            playPreRollAdThenContent()
        } else {
            // Ngược lại, phát nội dung chính và theo dõi để chèn quảng cáo sau
            Log.d(TAG, "Playing content first, will insert ads later")
            playContentAndMonitorForAds()
        }
    }

    private fun parseAdsFromJson(jsonArrayString: String) {
        try {
            val jsonArray = JSONArray(jsonArrayString)
            for (i in 0 until jsonArray.length()) {
                val adJson = jsonArray.getJSONObject(i)
                val id = adJson.getString("id")
                val link = adJson.getString("link")
                val startTime = adJson.getLong("startTime")

                adQueue.add(AdItem(id, link, startTime))
                Log.d(TAG, "Added ad: id=$id, link=$link, startTime=$startTime")
            }

            Log.d(TAG, "Total ads queued: ${adQueue.size}")
        } catch (e: JSONException) {
            Log.e(TAG, "Error parsing JSON: ${e.message}")
        }
    }

    private fun hasPreRollAd(): Boolean {
        // Kiểm tra nếu có quảng cáo bắt đầu ở giây 0
        adQueue.peek()?.let {
            return it.startTime == 0L
        }
        return false
    }

    private fun showPlayerControls(show: Boolean) {
        if (show) {
            // Hiển thị controls cho video chính
            binding.playerView.useController = true
            binding.playerView.controllerAutoShow = true
            binding.playerView.controllerShowTimeoutMs = 5000 // 5 giây trước khi ẩn controls
            binding.playerView.showController()
        } else {
            // Ẩn controls cho quảng cáo
            binding.playerView.useController = false
            binding.playerView.controllerAutoShow = false
            binding.playerView.hideController()
        }
    }

    private fun playPreRollAdThenContent() {
        // Lấy quảng cáo preroll (giây 0) từ queue
        val adItem = adQueue.poll()
        if (adItem == null || adItem.link.isNullOrEmpty() || contentUri.isNullOrEmpty()) {
            // Nếu không có quảng cáo hoặc link không hợp lệ, chuyển sang phát nội dung chính
            playContentAndMonitorForAds()
            return
        }

        currentAdItem = adItem

        // Đánh dấu đang phát quảng cáo
        isPlayingAd = true

        // Đánh dấu quảng cáo đã được phát
        currentAdItem?.played = true

        // Ẩn controls cho quảng cáo
        showPlayerControls(false)

        // Chuẩn bị nút bỏ qua
        prepareSkipButton()

        // Phát quảng cáo
        val adMediaItem = MediaItem.Builder()
            .setUri(adItem.link)
            .setMimeType(getMimeType(adItem.link))
            .build()

        player.setMediaItem(adMediaItem)
        player.prepare()
        player.play()

        // Theo dõi sự kiện player để bắt đầu đếm ngược khi quảng cáo bắt đầu phát
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY && player.isPlaying) {
                    // Quảng cáo bắt đầu phát, bắt đầu đếm ngược
                    Log.d(TAG, "Ad playback started, starting countdown")
                    startSkipCountdown()

                    // Xóa listener này để tránh kích hoạt nhiều lần
                    player.removeListener(this)

                    // Thêm listener mới để theo dõi khi quảng cáo kết thúc
                    player.addListener(object : Player.Listener {
                        override fun onPlaybackStateChanged(state: Int) {
                            if (state == Player.STATE_ENDED) {
                                // Quảng cáo đã kết thúc, phát nội dung chính
                                Log.d(TAG, "Ad finished, playing main content")
                                hideSkipButton()

                                // Đánh dấu không còn phát quảng cáo
                                isPlayingAd = false

                                // Hiển thị controls cho video chính
                                showPlayerControls(true)

                                // Xóa listener này để tránh gọi lại
                                player.removeListener(this)

                                // Chuyển sang phát nội dung chính và theo dõi các quảng cáo còn lại
                                playContentAndMonitorForAds()
                            }
                        }
                    })
                }
            }
        })
    }

    private fun playContentAndMonitorForAds() {
        if (contentUri.isNullOrEmpty()) return

        // Đánh dấu không đang phát quảng cáo
        isPlayingAd = false

        // Hiển thị controls cho video chính
        showPlayerControls(true)

        // Phát nội dung chính
        contentMediaItem = MediaItem.Builder()
            .setUri(contentUri)
            .setMimeType(getMimeType(contentUri!!))
            .build()

        player.setMediaItem(contentMediaItem!!)
        player.prepare()
        player.play()

        // Nếu còn quảng cáo trong queue, bắt đầu theo dõi vị trí
        if (adQueue.isNotEmpty()) {
            startPositionTracking()
        }
    }

    private fun startPositionTracking() {
        // Dừng theo dõi hiện tại nếu có
        stopPositionTracking()

        // Tạo runnable mới để theo dõi vị trí phát
        positionTrackingRunnable = object : Runnable {
            override fun run() {
                if (player.isPlaying && !isPlayingAd) {
                    val currentPos = player.currentPosition
                    checkForAdInsertion(currentPos)
                }

                // Tiếp tục kiểm tra mỗi 500ms
                positionTrackingHandler.postDelayed(this, 500)
            }
        }

        // Bắt đầu theo dõi
        positionTrackingHandler.post(positionTrackingRunnable)
    }

    private fun stopPositionTracking() {
        if (::positionTrackingRunnable.isInitialized) {
            positionTrackingHandler.removeCallbacks(positionTrackingRunnable)
        }
    }

    private fun checkForAdInsertion(currentPosition: Long) {
        // Kiểm tra xem có quảng cáo nào cần chèn không
        while (adQueue.isNotEmpty() && adQueue.peek().startTime <= currentPosition) {
            val nextAd = adQueue.poll()

            // Bỏ qua quảng cáo đã phát
            if (nextAd.played) continue

            Log.d(TAG, "Time to insert ad: id=${nextAd.id}, at position $currentPosition")

            // Lưu vị trí hiện tại để quay lại sau khi phát quảng cáo
            positionBeforeAd = currentPosition

            // Dừng theo dõi trong khi phát quảng cáo
            stopPositionTracking()

            // Chèn quảng cáo
            insertAd(nextAd)

            // Dừng vòng lặp sau khi chèn một quảng cáo
            break
        }
    }

    private fun insertAd(adItem: AdItem) {
        currentAdItem = adItem

        // Đánh dấu quảng cáo đã được phát
        adItem.played = true

        // Tạm dừng nội dung chính
        player.pause()

        // Đánh dấu đang phát quảng cáo
        isPlayingAd = true

        // Ẩn controls cho quảng cáo
        showPlayerControls(false)

        // Chuẩn bị nút bỏ qua
        prepareSkipButton()

        // Phát quảng cáo
        val adMediaItem = MediaItem.Builder()
            .setUri(adItem.link)
            .setMimeType(getMimeType(adItem.link))
            .build()

        player.setMediaItem(adMediaItem)
        player.prepare()
        player.play()

        // Theo dõi khi quảng cáo bắt đầu phát để bắt đầu đếm ngược
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY && player.isPlaying) {
                    // Quảng cáo bắt đầu phát, bắt đầu đếm ngược
                    Log.d(TAG, "Mid-roll ad playback started, starting countdown")
                    startSkipCountdown()

                    // Xóa listener này để tránh kích hoạt nhiều lần
                    player.removeListener(this)

                    // Thêm listener mới để theo dõi khi quảng cáo kết thúc
                    player.addListener(object : Player.Listener {
                        override fun onPlaybackStateChanged(state: Int) {
                            if (state == Player.STATE_ENDED) {
                                // Quảng cáo đã kết thúc, quay lại nội dung chính
                                Log.d(TAG, "Mid-roll ad finished, resuming main content")
                                hideSkipButton()

                                // Đánh dấu không còn phát quảng cáo
                                isPlayingAd = false

                                // Hiển thị controls cho video chính
                                showPlayerControls(true)

                                // Xóa listener này để tránh gọi lại
                                player.removeListener(this)

                                // Khôi phục phát lại nội dung chính từ vị trí đã lưu
                                resumeContentFromSavedPosition()
                            }
                        }
                    })
                }
            }
        })
    }

    private fun resumeContentFromSavedPosition() {
        if (contentMediaItem == null) return

        player.setMediaItem(contentMediaItem!!)
        player.prepare()
        player.seekTo(positionBeforeAd)
        player.play()

        // Tiếp tục theo dõi các quảng cáo còn lại
        if (adQueue.isNotEmpty()) {
            startPositionTracking()
        }
    }

    private fun skipAdAndResumeContent() {
        // Đánh dấu quảng cáo đã được phát (đã bỏ qua)
        currentAdItem?.played = true

        // Đánh dấu không còn phát quảng cáo
        isPlayingAd = false

        // Hiển thị controls cho video chính
        showPlayerControls(true)

        // Quay lại phát nội dung chính
        resumeContentFromSavedPosition()

        hideSkipButton()
        skipTimer?.cancel()
    }

    private fun prepareSkipButton() {
        // Hiển thị nút bỏ qua với trạng thái ban đầu
        binding.customSkipContainer.visibility = View.VISIBLE
        binding.skipButton.text = "Đang tải..."
        canSkipAd = false
    }

    private fun startSkipCountdown() {
        // Hủy timer cũ nếu có
        skipTimer?.cancel()

        // Thiết lập trạng thái ban đầu
        canSkipAd = false

        // Tạo đếm ngược mới
        skipTimer = object : CountDownTimer(skipDelay, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                // Cập nhật text của nút bỏ qua
                val secondsLeft = millisUntilFinished / 1000 + 1
                binding.skipButton.text = "Bỏ qua sau ${secondsLeft}s"
                Log.d(TAG, "Skip countdown: ${secondsLeft}s remaining")
            }

            override fun onFinish() {
                // Timer kết thúc, cho phép bỏ qua quảng cáo
                canSkipAd = true
                binding.skipButton.text = "Bỏ qua"
                Log.d(TAG, "Skip countdown finished, ad can now be skipped")
            }
        }.start()
    }

    private fun hideSkipButton() {
        binding.customSkipContainer.visibility = View.GONE
        skipTimer?.cancel()
        skipTimer = null
    }

    private fun getMimeType(url: String): String {
        return when {
            url.endsWith(".mp4", ignoreCase = true) -> MimeTypes.APPLICATION_MP4
            url.endsWith(".m3u8", ignoreCase = true) -> MimeTypes.APPLICATION_M3U8
            else -> MimeTypes.APPLICATION_MP4
        }
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "Activity paused")
        skipTimer?.cancel()
        stopPositionTracking()
        player.pause()
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "Activity resumed")

        // Nếu đang phát quảng cáo, ẩn controls
        if (isPlayingAd) {
            showPlayerControls(false)
        } else {
            showPlayerControls(true)

            // Nếu còn quảng cáo trong queue, tiếp tục theo dõi
            if (adQueue.isNotEmpty() && !isPlayingAd) {
                startPositionTracking()
            }
        }

        // Nếu đang phát quảng cáo và đã hiển thị nút bỏ qua, tiếp tục đếm ngược
        if (binding.customSkipContainer.visibility == View.VISIBLE &&
            player.isPlaying &&
            !canSkipAd) {
            startSkipCountdown()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "Activity destroyed")
        skipTimer?.cancel()
        stopPositionTracking()
        player.release()
    }
}