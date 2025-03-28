package com.example.appmedia3.data.impl

import com.example.appmedia3.data.repo.VideoRepository
import com.example.appmedia3.domain.model.MockDataProvider
import com.example.appmedia3.domain.model.Video
import javax.inject.Inject

class VideoRepositoryImpl @Inject constructor() : VideoRepository {
    override fun getAllVideos(): List<Video> {
        return MockDataProvider.getVideos()
    }

    override fun getVideoById(videoId: String): Video? {
        return MockDataProvider.getVideoById(videoId)
    }
}