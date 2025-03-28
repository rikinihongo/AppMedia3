package com.example.appmedia3.data.repo

import com.example.appmedia3.domain.model.PlayerSettings
import kotlinx.coroutines.flow.Flow

interface PlayerSettingsRepository {
    fun getPlayerSettings(): PlayerSettings
    fun updatePlayerSettings(settings: PlayerSettings)
    fun getPlayerSettingsFlow(): Flow<PlayerSettings>
}