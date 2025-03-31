package com.example.appmedia3.ui.fragment

import android.os.Bundle
import com.example.appmedia3.ui.base.BaseFragment
import com.example.appmedia3.databinding.FragmentVideoListBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class VideoListFragment :
    BaseFragment<FragmentVideoListBinding>(FragmentVideoListBinding::inflate) {

    companion object {
        @JvmStatic
        fun newInstance() = VideoListFragment().apply {
            arguments = Bundle().apply {

            }
        }
    }
}