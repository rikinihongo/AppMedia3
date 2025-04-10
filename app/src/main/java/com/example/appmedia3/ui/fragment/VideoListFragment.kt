package com.example.appmedia3.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.net.toUri
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appmedia3.databinding.FragmentVideoListBinding
import com.example.appmedia3.domain.model.VideoDataSource
import com.example.appmedia3.ui.adapter.VideoAdapter
import com.example.appmedia3.ui.base.BaseFragment
import com.example.appmedia3.ui.ima.SimpleAdPlayerActivity
import com.example.appmedia3.ui.playback.VideoPlaybackFragment
import com.example.appmedia3.ui.simple.SimpleVideoFragment
import com.example.appmedia3.util.ext.replaceFragment
import dagger.hilt.android.AndroidEntryPoint
import org.json.JSONArray
import org.json.JSONObject

@AndroidEntryPoint
class VideoListFragment :
    BaseFragment<FragmentVideoListBinding>(FragmentVideoListBinding::inflate) {

    private lateinit var videoAdapter: VideoAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
    }

    private fun setupRecyclerView() {
        val videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"

        videoAdapter = VideoAdapter(
            onVideoClicked = { video ->
                //replaceFragment(VideoFragment.newInstance(video))
                //replaceFragment(SimpleVideoFragment.newInstance(videoUrl))
                replaceFragment(VideoPlaybackFragment.newInstance(videoUrl))
                //loadAds()
                //startListAds()
            }
        )
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = videoAdapter
        }
        videoAdapter.submitList(VideoDataSource.getMockVideos())
    }

    private fun loadAds() {
        val intent = Intent(requireActivity(), SimpleAdPlayerActivity::class.java).apply {
            // Đường dẫn quảng cáo
            putExtra(
                "AD_URI",
                "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4"
            )
            // Đường dẫn đến video chính
            putExtra(
                "CONTENT_URI",
                "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
            )
            // Thời điểm bắt đầu quảng cáo - 3 giây
            putExtra("AD_START_POSITION", 0L)
        }
        startActivity(intent)
    }

    private fun startListAds() {
        // Tạo mảng JSON chứa thông tin quảng cáo
        val adsArray = JSONArray().apply {
            // Quảng cáo ở đầu video (preroll) - startTime = 0
            put(JSONObject().apply {
                put("id", "ad1")
                put("link", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4")
                put("startTime", 0) // Thời điểm 0 giây
            })

            // Quảng cáo giữa video (midroll)
            put(JSONObject().apply {
                put("id", "ad2")
                put("link", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4")
                put("startTime", 30000) // Thời điểm 30 giây
            })

            // Quảng cáo cuối video (postroll)
            put(JSONObject().apply {
                put("id", "ad3")
                put("link", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4")
                put("startTime", 60000) // Thời điểm 60s
            })
        }

        // Khởi chạy player với danh sách quảng cáo
        val intent = Intent(requireActivity(), SimpleAdPlayerActivity::class.java).apply {
            // Đường dẫn video chính
            putExtra("CONTENT_URI", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4")

            // Mảng quảng cáo dưới dạng chuỗi JSON
            putExtra("ADS_JSON_ARRAY", adsArray.toString())
        }
        startActivity(intent)
    }

    companion object {
        @JvmStatic
        fun newInstance() = VideoListFragment().apply {
            arguments = Bundle().apply {}
        }
    }
}