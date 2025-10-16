package com.sonpxp.appmedia3.youtube

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import com.sonpxp.appmedia3.R
import com.sonpxp.appmedia3.youtube.ui.tube.TubeFragment

class TubeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tube)
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.container, TubeFragment.newInstance())
                .commitNow()
        }
    }
}