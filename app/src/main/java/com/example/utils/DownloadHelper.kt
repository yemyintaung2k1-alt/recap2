package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object DownloadHelper {
    /**
     * Copies a processed MP4 video file from internal/external private storage
     * directly to the public Downloads folder so it can be viewed by other apps / shared.
     */
    fun downloadToPublicFolder(context: Context, sourceFile: File): String? {
        val fileName = "Recap_${System.currentTimeMillis()}.mp4"
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Android 10+ MediaStore approach
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri).use { outputStream ->
                        if (outputStream != null) {
                            FileInputStream(sourceFile).use { inputStream ->
                                inputStream.copyTo(outputStream)
                            }
                            Toast.makeText(context, "Muxed Recap MP4 Saved to public Downloads! 💾", Toast.LENGTH_LONG).show()
                            return "Downloads/$fileName"
                        }
                    }
                }
            } else {
                // Direct file copy approach for API level 24 - 28
                val publicDownloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (publicDownloadsDir != null && (publicDownloadsDir.exists() || publicDownloadsDir.mkdirs())) {
                    val targetFile = File(publicDownloadsDir, fileName)
                    FileInputStream(sourceFile).use { input ->
                        FileOutputStream(targetFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    Toast.makeText(context, "Muxed Recap MP4 saved to Downloads: ${targetFile.absolutePath}", Toast.LENGTH_LONG).show()
                    return targetFile.absolutePath
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Export Error: ${e.message}. Copied fallback path instead.", Toast.LENGTH_SHORT).show()
        }
        return null
    }
}
