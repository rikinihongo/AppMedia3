package com.sonpxp.appmedia3.ui.simple

import androidx.media3.common.AdPlaybackState
import androidx.media3.common.AdViewProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DataSpec
import androidx.media3.exoplayer.source.ads.AdsLoader
import androidx.media3.exoplayer.source.ads.AdsMediaSource
import java.io.IOException
import androidx.core.net.toUri

class ManualAdsLoader(
    ads: List<Advertisement>,
    videoUrl: String
) : AdsLoader {

    val provider = AdsLoader.Provider { this }

    private var eventListener: AdsLoader.EventListener? = null

    private var adPlaybackState: AdPlaybackState = run {
        val sortedAds = ads.sortedBy { it.secondConvert }
        val timesUs = LongArray(sortedAds.size) { i ->
            (sortedAds[i].secondConvert ?: 0) * 1_000_000L
        }
        var state = AdPlaybackState("ads_${videoUrl.hashCode()}", *timesUs)
        sortedAds.forEachIndexed { groupIndex, ad ->
            state = state
                .withAdCount(groupIndex, 1)
                .withAvailableAdMediaItem(
                    groupIndex, 0,
                    MediaItem.fromUri(ad.videoUrl!!.toUri())
                )
        }
        state
    }

    override fun start(
        adsMediaSource: AdsMediaSource,
        adTagDataSpec: DataSpec,
        adsId: Any,
        adViewProvider: AdViewProvider,
        eventListener: AdsLoader.EventListener
    ) {
        this.eventListener = eventListener
        eventListener.onAdPlaybackState(adPlaybackState)
    }

    override fun stop(adsMediaSource: AdsMediaSource, eventListener: AdsLoader.EventListener) {
        this.eventListener = null
    }

    override fun handlePrepareComplete(
        adsMediaSource: AdsMediaSource,
        adGroupIndex: Int,
        adIndexInAdGroup: Int
    ) {}

    override fun handlePrepareError(
        adsMediaSource: AdsMediaSource,
        adGroupIndex: Int,
        adIndexInAdGroup: Int,
        exception: IOException
    ) {
        adPlaybackState = adPlaybackState.withAdLoadError(adGroupIndex, adIndexInAdGroup)
        eventListener?.onAdPlaybackState(adPlaybackState)
    }

    override fun setPlayer(player: Player?) {}
    override fun setSupportedContentTypes(vararg contentTypes: Int) {}
    override fun release() { eventListener = null }

    fun skipAd(adGroupIndex: Int) {
        if (adGroupIndex != -1) {
            // Đánh dấu Ad Group này là SKIPPED (hoặc PLAYED)
            adPlaybackState = adPlaybackState.withSkippedAd(adGroupIndex, 0)
            eventListener?.onAdPlaybackState(adPlaybackState)
        }
    }
}

