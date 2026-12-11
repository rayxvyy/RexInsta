package com.rexinsta.android.hooks

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import com.rexinsta.android.core.prefs.RexPrefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * HD Media Downloader & Custom Filename Engine for RexInsta.
 */
object ActionButtonsAndDownloadHook {

    fun install(cl: ClassLoader, context: Context) {
        // Overlay buttons and Media3 editor hooks will be expanded in Phase 4.
    }

    fun enqueueDownload(
        context: Context,
        mediaUrl: String,
        username: String,
        source: String,
        extension: String
    ): Long {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val template = RexPrefs.getString(
            RexPrefs.CUSTOM_FILENAME_TEMPLATE,
            "RexInsta_{username}_{source}_{date}"
        )
        val dateStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeName = template
            .replace("{username}", username.replace(Regex("[^A-Za-z0-9_.-]"), "_"))
            .replace("{source}", source)
            .replace("{date}", dateStr) + ".$extension"

        val req = DownloadManager.Request(Uri.parse(mediaUrl))
            .setTitle(safeName)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "RexInsta/$safeName")

        return dm.enqueue(req)
    }
}
