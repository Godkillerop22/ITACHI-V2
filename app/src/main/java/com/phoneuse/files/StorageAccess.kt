package com.phoneuse.files

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment

/** "All files access": MANAGE_EXTERNAL_STORAGE on Android 11+, WRITE_EXTERNAL_STORAGE on Android 9-10. */
object StorageAccess {
    fun hasAllFiles(context: Context): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }
}
