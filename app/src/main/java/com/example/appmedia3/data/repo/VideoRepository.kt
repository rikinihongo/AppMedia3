package com.example.appmedia3.data.repo

import com.example.appmedia3.domain.model.Video

interface VideoRepository {
    fun getAllVideos(): List<Video>
    fun getVideoById(videoId: String): Video?
}