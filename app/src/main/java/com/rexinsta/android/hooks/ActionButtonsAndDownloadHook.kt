package com.rexinsta.android.hooks

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import com.rexinsta.android.core.gallery.PrivateGalleryStore
import com.rexinsta.android.core.prefs.RexPrefs
import com.rexinsta.android.core.ui.NotificationPillManager
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Phase 4 + Wave B:
 * - HD Media Downloader with custom filename templates
 * - Bulk carousel / story / series episode downloader
 * - Audio track & sticker saver
 * - Records every download in PrivateGalleryStore for history, smart folders & ZIP export
 */
object ActionButtonsAndDownloadHook {

    fun install(cl: ClassLoader, context: Context) {
        // Overlay buttons attach via FloatingActionMenu when viewing media surfaces.
    }

    fun enqueueDownload(
        context: Context,
        mediaUrl: String,
        username: String,
        source: String,
        extension: String,
        folder: String = "Default"
    ): Long {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val safeName = buildFilename(username, source, extension)
        val req = DownloadManager.Request(Uri.parse(mediaUrl))
            .setTitle(safeName)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "RexInsta/$safeName")
        val id = dm.enqueue(req)

        val destPath = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "RexInsta/$safeName"
        ).absolutePath
        PrivateGalleryStore.addItem(
            context,
            PrivateGalleryStore.MediaItem(
                id = UUID.randomUUID().toString(),
                filePath = destPath,
                sourceUrl = mediaUrl,
                username = username,
                source = source,
                mediaType = when (extension.lowercase()) {
                    "mp4", "mkv" -> "video"
                    "m4a", "mp3", "aac" -> "audio"
                    "gif" -> "gif"
                    else -> "photo"
                },
                folder = folder,
                savedAtMs = System.currentTimeMillis(),
                sizeBytes = 0L
            )
        )
        return id
    }

    fun enqueueBulkDownload(
        context: Context,
        urls: List<Pair<String, String>>, // (url, ext)
        username: String,
        source: String,
        folder: String = "Bulk"
    ): List<Long> {
        val ids = urls.mapIndexed { idx, (url, ext) ->
            enqueueDownload(context, url, "${username}_${idx + 1}", source, ext, folder)
        }
        NotificationPillManager.show(context as? Activity, "Bulk Download", "Queued ${ids.size} items from @$username")
        return ids
    }

    fun enqueueSeriesDownload(
        context: Context,
        seriesTitle: String,
        episodeUrls: List<String>,
        username: String
    ): List<Long> {
        val ids = episodeUrls.mapIndexed { idx, url ->
            enqueueDownload(context, url, "${username}_ep${idx + 1}", "series", "mp4", seriesTitle)
        }
        NotificationPillManager.show(context as? Activity, "Series Download", "Queued ${ids.size} episodes of $seriesTitle")
        return ids
    }

    fun saveAudioTrack(context: Context, audioUrl: String, username: String, source: String): Long =
        enqueueDownload(context, audioUrl, username, "${source}_audio", "m4a", "Audio")

    fun saveStickerBitmap(context: Context, bitmap: Bitmap, label: String): File {
        val dir = File(PrivateGalleryStore.galleryDir(context), "stickers").apply { mkdirs() }
        val out = File(dir, "sticker_${label}_${System.currentTimeMillis()}.png")
        FileOutputStream(out).use { fos -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos) }
        PrivateGalleryStore.addItem(
            context,
            PrivateGalleryStore.MediaItem(
                id = UUID.randomUUID().toString(),
                filePath = out.absolutePath,
                sourceUrl = "",
                username = label,
                source = "sticker",
                mediaType = "photo",
                folder = "Stickers",
                savedAtMs = System.currentTimeMillis(),
                sizeBytes = out.length()
            )
        )
        return out
    }

    private fun buildFilename(username: String, source: String, extension: String): String {
        val template = RexPrefs.getString(
            RexPrefs.CUSTOM_FILENAME_TEMPLATE,
            "RexInsta_{username}_{source}_{date}"
        )
        val dateStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return template
            .replace("{username}", username.replace(Regex("[^A-Za-z0-9_.-]"), "_"))
            .replace("{source}", source)
            .replace("{date}", dateStr) + ".$extension"
    }
}
