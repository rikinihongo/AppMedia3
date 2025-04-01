package com.example.appmedia3.ui.fragment

import android.os.Bundle
import android.view.View
import com.example.appmedia3.databinding.FragmentVideoBinding
import com.example.appmedia3.domain.model.Video
import com.example.appmedia3.ui.base.BaseFragment
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class VideoFragment : BaseFragment<FragmentVideoBinding>(FragmentVideoBinding::inflate) {

    private var video: Video? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
    }

    companion object {
        @JvmStatic
        fun newInstance(video: Video?) =
            VideoFragment().apply {
                arguments = Bundle().apply {

                }
                this.video = video
            }
    }
}