package com.tamixa.platform

import android.provider.Settings

actual fun isReducedMotionRequested(): Boolean {
    val context = tamixaApplicationContextOrNull() ?: return false
    return runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
        .getOrDefault(false)
}
