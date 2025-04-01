package com.example.appmedia3.ui.fragment

import android.os.Bundle
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appmedia3.databinding.FragmentVideoListBinding
import com.example.appmedia3.domain.model.VideoDataSource
import com.example.appmedia3.ui.adapter.VideoAdapter
import com.example.appmedia3.ui.base.BaseFragment
import com.example.appmedia3.util.ext.replaceFragment
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class VideoListFragment :
    BaseFragment<FragmentVideoListBinding>(FragmentVideoListBinding::inflate) {

    private lateinit var videoAdapter: VideoAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
    }

    private fun setupRecyclerView() {
        videoAdapter = VideoAdapter(
            onVideoClicked = { video ->
                replaceFragment(VideoFragment.newInstance(video))
            }
        )
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = videoAdapter
        }
        videoAdapter.submitList(VideoDataSource.getMockVideos())
    }

    companion object {
        @JvmStatic
        fun newInstance() = VideoListFragment().apply {
            arguments = Bundle().apply {}
        }
    }
}