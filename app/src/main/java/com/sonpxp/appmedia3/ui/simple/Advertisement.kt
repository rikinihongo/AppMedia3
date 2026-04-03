package com.sonpxp.appmedia3.ui.simple

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AdvertisementsResponse(
    // danh sách này trống khỏi check video
    @Json(name = "advertisements")
    val advertisements: List<Advertisement>? = emptyList()
)

@JsonClass(generateAdapter = true)
data class Advertisement(
    @Json(name = "id")
    val id: Int,
    @Json(name = "type")
    val type: Int?,
    @Json(name = "seen_minute")
    val seenMinute: String?,
    @Json(name = "second_convert")
    val secondConvert: Int?,
    @Json(name = "video_url")
    val videoUrl: String?, // m3u8 /mp4
)
