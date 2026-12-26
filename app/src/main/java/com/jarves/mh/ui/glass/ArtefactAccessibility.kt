package com.jarves.mh.ui.glass

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import android.provider.Settings

object SystemAccessibility {
    fun animationsOff(context: Context): Boolean =
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)

    fun highContrast(context: Context): Boolean {
        val text = runCatching {
            Settings.Secure.getInt(context.contentResolver, "high_text_contrast_enabled", 0) == 1
        }.getOrDefault(false)
        if (text) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val ui = context.getSystemService(UiModeManager::class.java)
            if (ui != null && runCatching { ui.contrast }.getOrDefault(0f) >= 0.5f) return true
        }
        return false
    }
}
