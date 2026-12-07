package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import com.example.R
import com.example.data.model.MediaPhoto
import java.text.DateFormat
import java.util.Date

object ShareHelper {

    fun sharePhoto(context: Context, photo: MediaPhoto): Boolean {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = photo.mimeType.ifBlank { "image/*" }
            putExtra(Intent.EXTRA_STREAM, photo.contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            shareIntent,
            context.getString(R.string.share_chooser_title)
        )
        return try {
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return ""
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(millis))
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format("%.1f MB", mb)
            kb >= 1.0 -> String.format("%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}
