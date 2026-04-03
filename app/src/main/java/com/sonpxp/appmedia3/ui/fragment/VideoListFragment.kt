package com.sonpxp.appmedia3.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import com.sonpxp.appmedia3.databinding.FragmentVideoListBinding
import com.sonpxp.appmedia3.domain.model.VideoDataSource
import com.sonpxp.appmedia3.ui.adapter.VideoAdapter
import com.sonpxp.appmedia3.ui.base.BaseFragment
import com.sonpxp.appmedia3.ui.ima.SimpleAdPlayerActivity
import com.sonpxp.appmedia3.ui.playback.VideoPlaybackFragment
import com.sonpxp.appmedia3.extension.replaceFragment
import com.sonpxp.appmedia3.ui.simple.SimpleVideoFragment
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
                replaceFragment(SimpleVideoFragment.newInstance(video.videoUrl))
                //replaceFragment(VideoPlaybackFragment.newInstance(videoUrl))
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

    companion object {
        @JvmStatic
        fun newInstance() = VideoListFragment().apply {
            arguments = Bundle().apply {}
        }
    }
}