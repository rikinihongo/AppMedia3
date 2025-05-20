package com.example.appmedia3.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.appmedia3.databinding.ItemVideoBinding
import com.example.appmedia3.domain.model.Video
import com.example.appmedia3.extension.formatYoutubeTime
import com.example.appmedia3.extension.loadImage

class VideoAdapter(
    private val onVideoClicked: (Video) -> Unit
) : ListAdapter<Video, VideoAdapter.OnboardingViewHolder>(VideoDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OnboardingViewHolder {
        val binding = ItemVideoBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return OnboardingViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OnboardingViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class OnboardingViewHolder(private val binding: ItemVideoBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(video: Video) {
            binding.thumbnailImageView.loadImage(video.thumbnailUrl)
            binding.titleTextView.text = video.title
            binding.descriptionTextView.text = video.description
            binding.durationTextView.text = video.duration.formatYoutubeTime()
            binding.root.setOnClickListener {
                onVideoClicked.invoke(video)
            }
        }
    }

    private class VideoDiffCallback : DiffUtil.ItemCallback<Video>() {
        override fun areItemsTheSame(oldItem: Video, newItem: Video): Boolean {
            return oldItem == newItem
        }

        override fun areContentsTheSame(oldItem: Video, newItem: Video): Boolean {
            return oldItem == newItem
        }
    }
}