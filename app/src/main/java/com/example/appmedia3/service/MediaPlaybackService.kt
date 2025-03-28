package com.example.appmedia3.service

import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@UnstableApi
@AndroidEntryPoint
class MediaPlaybackService : BaseMediaPlaybackService() {

    @Inject
    lateinit var getMediaItemsUseCase: GetMediaItemsUseCase

    @Inject
    lateinit var getMediaItemByIdUseCase: GetMediaItemByIdUseCase

    override fun initMediaSession() {
        // Create and set the media session
        val mediaSession = createMediaSession(createMediaSessionCallback())
        mediaPlayerController.mediaSession = mediaSession
    }

    private fun createMediaSessionCallback(): MediaSession.Callback {
        return object : MediaSession.Callback {
            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>
            ): MutableList<MediaItem> {
                // Map the media IDs to actual media items with proper URIs
                return mediaItems.map { item ->
                    MediaItem.Builder()
                        .setMediaId(item.mediaId)
                        .setUri(item.mediaId) // In a real app, you'd map the ID to an actual URI
                        .build()
                }.toMutableList()
            }
        }
    }

    override fun startPlayback(mediaId: String?) {
        serviceScope.launch {
            val mediaItems = getMediaItemsUseCase().first()
            val exoMediaItems = mediaItems.map { item ->
                MediaItem.Builder()
                    .setMediaId(item.id)
                    .setUri(item.mediaUrl)
                    .setMediaMetadata(
                        androidx.media3.common.MediaMetadata.Builder()
                            .setTitle(item.title)
                            .setArtist(item.artist)
                            .setArtworkUri(item.artworkUrl?.let { android.net.Uri.parse(it) })
                            .build()
                    )
                    .build()
            }

            mediaPlayerController.setMediaItems(exoMediaItems)

            if (mediaId != null) {
                val index = exoMediaItems.indexOfFirst { it.mediaId == mediaId }
                if (index >= 0) {
                    mediaPlayerController.seekTo(index, 0)
                }
            }

            mediaPlayerController.play()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaPlayerController.mediaSession
    }
}