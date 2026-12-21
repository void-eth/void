package com.voidtoolkit.data

import android.graphics.drawable.Drawable

/** One installed application the list can show. */
data class AppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isSystem: Boolean,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
)
