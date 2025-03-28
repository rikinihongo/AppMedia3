package com.example.appmedia3.di

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import com.example.appmedia3.data.impl.PlayerSettingsRepositoryImpl
import com.example.appmedia3.data.impl.VideoRepositoryImpl
import com.example.appmedia3.data.repo.PlayerSettingsRepository
import com.example.appmedia3.data.repo.VideoRepository
import com.example.appmedia3.domain.model.PlayerSettings
import com.example.appmedia3.service.MediaPlayerController
import com.example.appmedia3.service.MediaPlayerControllerImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/*
@Module
@InstallIn(SingletonComponent::class)
abstract class MediaModule {

    @Binds
    @Singleton
    abstract fun bindMediaRepository(
        mediaRepositoryImpl: MediaRepositoryImpl
    ): MediaRepository

    @Binds
    @Singleton
    abstract fun bindMediaDataSource(
        mediaDataSourceImpl: MediaDataSourceImpl
    ): MediaDataSource

    @Binds
    @Singleton
    abstract fun bindMediaPlayerController(
        mediaPlayerControllerImpl: MediaPlayerControllerImpl
    ): MediaPlayerController
}*/
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSharedPreferences(@ApplicationContext context: Context): SharedPreferences {
        return PreferenceManager.getDefaultSharedPreferences(context)
    }

    @Provides
    @Singleton
    fun provideVideoRepository(): VideoRepository {
        return VideoRepositoryImpl()
    }

    @Provides
    @Singleton
    fun providePlayerSettingsRepository(sharedPreferences: SharedPreferences): PlayerSettingsRepository {
        return PlayerSettingsRepositoryImpl(sharedPreferences)
    }

    @Provides
    @Singleton
    fun provideDefaultPlayerSettings(): PlayerSettings {
        return PlayerSettings()
    }
}
