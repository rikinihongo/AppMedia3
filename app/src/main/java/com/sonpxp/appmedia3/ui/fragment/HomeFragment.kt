package com.sonpxp.appmedia3.ui.fragment

import android.os.Bundle
import com.sonpxp.appmedia3.ui.base.BaseFragment
import com.sonpxp.appmedia3.databinding.FragmentHomeBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeFragment : BaseFragment<FragmentHomeBinding>(FragmentHomeBinding::inflate) {

    companion object {
        @JvmStatic
        fun newInstance(param1: String, param2: String) =
            HomeFragment().apply {
                arguments = Bundle().apply {

                }
            }
    }
}