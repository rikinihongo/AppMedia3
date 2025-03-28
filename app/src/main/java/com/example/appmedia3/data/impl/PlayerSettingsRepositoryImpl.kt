package com.example.appmedia3.data.impl

import android.content.SharedPreferences
import com.example.appmedia3.data.repo.PlayerSettingsRepository
import com.example.appmedia3.domain.model.PlayerSettings
import com.example.appmedia3.domain.model.VideoResolution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject


class PlayerSettingsRepositoryImpl @Inject constructor(
    private val sharedPreferences: SharedPreferences
) : PlayerSettingsRepository {

    private val _settingsFlow = MutableStateFlow(loadSettings())

    private companion object {
        const val KEY_PLAYBACK_SPEED = "playback_speed"
        const val KEY_SELECTED_RESOLUTION = "selected_resolution"
        const val KEY_AUTO_PLAY = "auto_play"
        const val KEY_SEEK_INCREMENT = "seek_increment"
        const val KEY_ENABLE_SUBTITLES = "enable_subtitles"
    }

    override fun getPlayerSettings(): PlayerSettings {
        return loadSettings()
    }

    override fun updatePlayerSettings(settings: PlayerSettings) {
        sharedPreferences.edit().apply {
            putFloat(KEY_PLAYBACK_SPEED, settings.playbackSpeed)
            putString(KEY_SELECTED_RESOLUTION, settings.selectedResolution.name)
            putBoolean(KEY_AUTO_PLAY, settings.autoPlay)
            putLong(KEY_SEEK_INCREMENT, settings.seekIncrement)
            putBoolean(KEY_ENABLE_SUBTITLES, settings.enableSubtitles)
        }.apply()

        _settingsFlow.value = settings
    }

    override fun getPlayerSettingsFlow(): Flow<PlayerSettings> {
        return _settingsFlow.asStateFlow()
    }

    private fun loadSettings(): PlayerSettings {
        val playbackSpeed = sharedPreferences.getFloat(KEY_PLAYBACK_SPEED, 1.0f)
        val resolutionString =
            sharedPreferences.getString(KEY_SELECTED_RESOLUTION, VideoResolution.HD.name)
        val selectedResolution = try {
            VideoResolution.valueOf(resolutionString!!)
        } catch (e: IllegalArgumentException) {
            VideoResolution.HD
        }
        val autoPlay = sharedPreferences.getBoolean(KEY_AUTO_PLAY, true)
        val seekIncrement = sharedPreferences.getLong(KEY_SEEK_INCREMENT, 10000)
        val enableSubtitles = sharedPreferences.getBoolean(KEY_ENABLE_SUBTITLES, true)

        return PlayerSettings(
            playbackSpeed = playbackSpeed,
            selectedResolution = selectedResolution,
            autoPlay = autoPlay,
            seekIncrement = seekIncrement,
            enableSubtitles = enableSubtitles
        )
    }
}