package com.example.appmedia3.extension

import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import com.example.appmedia3.R
import com.google.android.material.imageview.ShapeableImageView

/**
 * Created by Sonpx on 02/04/2025
 * Copyright(©)Cloudxanh. All rights reserved.
 */
fun <T : ImageView> T.loadImage(
    source: Any?,
    @DrawableRes placeholder: Int = R.drawable.img_placeholder,
    @DrawableRes error: Int = R.drawable.img_placeholder,
    diskCacheStrategy: DiskCacheStrategy = DiskCacheStrategy.AUTOMATIC,
) {
    val requestOptions = RequestOptions()
        .placeholder(placeholder)
        .error(error)
        .diskCacheStrategy(diskCacheStrategy)

    Glide.with(context)
        .load(source)
        .apply(requestOptions)
        .into(this)
}

fun <T : AppCompatImageView> T.loadImage(
    source: Any?,
    @DrawableRes placeholder: Int = R.drawable.img_placeholder,
    @DrawableRes error: Int = R.drawable.img_placeholder,
    diskCacheStrategy: DiskCacheStrategy = DiskCacheStrategy.AUTOMATIC,
) {
    val requestOptions = RequestOptions()
        .placeholder(placeholder)
        .error(error)
        .diskCacheStrategy(diskCacheStrategy)

    Glide.with(context)
        .load(source)
        .apply(requestOptions)
        .into(this)
}

fun <T : ShapeableImageView> T.loadImage(
    source: Any?,
    @DrawableRes placeholder: Int = R.drawable.img_placeholder,
    @DrawableRes error: Int = R.drawable.img_placeholder,
    diskCacheStrategy: DiskCacheStrategy = DiskCacheStrategy.AUTOMATIC,
) {
    val requestOptions = RequestOptions()
        .placeholder(placeholder)
        .error(error)
        .diskCacheStrategy(diskCacheStrategy)

    Glide.with(context)
        .load(source)
        .apply(requestOptions)
        .into(this)
}
