package com.sonpxp.appmedia3.util

/**
 * Created by Sonpx on 14/06/2024
 * Copyright(©)Cloudxanh. All rights reserved.
 */

import com.orhanobut.logger.AndroidLogAdapter
import com.orhanobut.logger.FormatStrategy
import com.orhanobut.logger.Logger
import com.orhanobut.logger.PrettyFormatStrategy
import timber.log.Timber

object AppLogger {
    private const val METHOD_COUNT = 0
    private const val METHOD_OFFSET = 3

    fun initialize() {
        val formatStrategy: FormatStrategy = PrettyFormatStrategy.newBuilder()
            .showThreadInfo(false)
            .methodCount(METHOD_COUNT)
            .methodOffset(METHOD_OFFSET)
            .tag("")
            .build()

        // Logger.addLogAdapter(AndroidLogAdapter(formatStrategy))

        Logger.addLogAdapter(object : AndroidLogAdapter(formatStrategy) {
            override fun isLoggable(priority: Int, tag: String?): Boolean {
                return true//!BuildConfig.DEBUG
            }
        })

        Timber.plant(object : Timber.DebugTree() {
            override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
                Logger.log(priority, "pvp~$tag\uD83D\uDCE2:", message, t)
            }

            override fun createStackElementTag(element: StackTraceElement): String {
                return "\uD83D\uDCC2${element.fileName}:${element.lineNumber}\uD83D\uDCCC${element.methodName}"
            }
        })
    }
}

/** Custom Timber's stack element tag */
class CustomDebugTree : Timber.DebugTree() {
    override fun createStackElementTag(element: StackTraceElement): String {
        return "msg 📂 📌 📢: "
    }
}

