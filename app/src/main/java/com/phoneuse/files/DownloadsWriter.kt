package com.phoneuse.files

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.OutputStream

/**
 * Writes an export into Downloads: MediaStore on Android 10+, and on Android 9 either public Downloads
 * (when WRITE_EXTERNAL_STORAGE is granted) or the app's own external Downloads directory.
 */
object DownloadsWriter {
    fun write(context: Context, name: String, mime: String, write: (OutputStream) -> Unit) {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("Downloads unavailable")
            try {
                resolver.openOutputStream(uri)?.buffered()?.use(write) ?: error("cannot write")
                resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            return
        }
        val legacyDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val writablePublic = context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        val dir = if (writablePublic) legacyDir else (context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: File(context.filesDir, "downloads"))
        if (!dir.exists() && !dir.mkdirs()) error("Downloads unavailable")
        File(dir, name).outputStream().buffered().use(write)
    }
}
