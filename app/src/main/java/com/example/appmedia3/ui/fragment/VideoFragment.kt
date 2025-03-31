package com.example.appmedia3.ui.fragment

import android.os.Bundle
import com.example.appmedia3.ui.base.BaseFragment
import com.example.appmedia3.databinding.FragmentVideoBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class VideoFragment : BaseFragment<FragmentVideoBinding>(FragmentVideoBinding::inflate) {

    companion object {
        @JvmStatic
        fun newInstance(param1: String, param2: String) =
            VideoFragment().apply {
                arguments = Bundle().apply {

                }
            }
    }
}