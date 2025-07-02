package com.sonpxp.appmedia3


import android.app.Application
import com.sonpxp.appmedia3.util.AppLogger
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MediaApp : Application() {

    override fun onCreate() {
        super.onCreate()
        /** Initialize logging*/
        AppLogger.initialize()
    }
}