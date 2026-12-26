package com.phoneuse.screen

import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager

/** The full display bounds, using WindowMetrics on Android 11+ and legacy display metrics on Android 9-10. */
object DisplayBounds {
    fun full(context: Context): Rect {
        val wm = context.getSystemService(WindowManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            return Rect(wm.currentWindowMetrics.bounds)
        }
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm?.defaultDisplay?.getRealMetrics(dm)
        if (dm.widthPixels > 0 && dm.heightPixels > 0) return Rect(0, 0, dm.widthPixels, dm.heightPixels)
        val fallback = context.resources.displayMetrics
        return Rect(0, 0, fallback.widthPixels, fallback.heightPixels)
    }
}
