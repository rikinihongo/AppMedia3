package com.example.appmedia3.ui

import android.app.PictureInPictureParams
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.appmedia3.R
import com.example.appmedia3.databinding.ActivityMainBinding
import com.example.appmedia3.ui.fragment.VideoListFragment
import com.example.appmedia3.extension.replaceFragment
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        replaceFragment(VideoListFragment())
    }

    /**
     * Tạo PiP params cho PiP mode
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun getPipParams(): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()

        // Thiết lập tỷ lệ khung hình cho PiP (16:9 ratio)
        val rational = Rational(16, 9)
        builder.setAspectRatio(rational)

        // Các thiết lập khác cho PiP mode
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setSeamlessResizeEnabled(true)
        }

        return builder.build()
    }
}