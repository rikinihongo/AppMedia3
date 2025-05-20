package com.example.appmedia3.extension

import android.content.res.Resources
import androidx.core.util.TypedValueCompat

/**
 * Convert dp to pixels
 */
fun Float.dpToPx(): Int {
    return (TypedValueCompat.dpToPx(this, Resources.getSystem().displayMetrics) + 0.5f).toInt()
}
