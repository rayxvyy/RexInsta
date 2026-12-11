package com.rexinsta.android.core.gallery

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Private Gallery Library for RexInsta:
 * - Tracks every saved photo, video, audio & GIF with username, source, date, size & folder
 * - Smart folders (dynamic filter predicates) & Locked folders (biometric/PIN gated)
 * - Repost directly to Instagram Stories, Feed, or Reels
 * - Bulk ZIP export for profiles or folders
 */
object PrivateGalleryStore {
    data class MediaItem(
        val id: String,
        val filePath: String,
        val sourceUrl: String,
        val username: String,
        val source: String,
        val mediaType: String,
        val folder: String,
        val savedAtMs: Long,
        val sizeBytes: Long,
        val isLocked: Boolean = false
    )

    data class SmartFolderRule(
        val name: String,
        val mediaType: String? = null,
        val source: String? = null,
        val username: String? = null
    )

    enum class RepostTarget { STORY, FEED, REEL }

    private fun indexFile(context: Context): File = File(galleryDir(context), "index.json")

    fun galleryDir(context: Context): File =
        File(context.filesDir, "rex_gallery").apply { mkdirs() }

    fun addItem(context: Context, item: MediaItem) {
        val list = listItems(context, includeLocked = true).toMutableList()
        list.add(0, item)
        saveIndex(context, list)
    }

    fun setFolderLocked(context: Context, folderName: String, locked: Boolean) {
        val updated = listItems(context, includeLocked = true).map { item ->
            if (item.folder.equals(folderName, ignoreCase = true)) item.copy(isLocked = locked) else item
        }
        saveIndex(context, updated)
    }

    fun listItems(context: Context, includeLocked: Boolean = false): List<MediaItem> {
        val f = indexFile(context)
        if (!f.exists()) return emptyList()
        return try {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                MediaItem(
                    id = o.getString("id"),
                    filePath = o.getString("filePath"),
                    sourceUrl = o.optString("sourceUrl"),
                    username = o.optString("username"),
                    source = o.optString("source", "feed"),
                    mediaType = o.optString("mediaType", "photo"),
                    folder = o.optString("folder", "Default"),
                    savedAtMs = o.optLong("savedAtMs", 0L),
                    sizeBytes = o.optLong("sizeBytes", 0L),
                    isLocked = o.optBoolean("isLocked", false)
                )
            }.filter { includeLocked || !it.isLocked }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun evaluateSmartFolder(context: Context, rule: SmartFolderRule, includeLocked: Boolean = false): List<MediaItem> {
        return listItems(context, includeLocked).filter { item ->
            (rule.mediaType == null || item.mediaType.equals(rule.mediaType, ignoreCase = true)) &&
                (rule.source == null || item.source.equals(rule.source, ignoreCase = true)) &&
                (rule.username == null || item.username.equals(rule.username, ignoreCase = true))
        }
    }

    /** Creates an Intent to repost a saved photo/video straight to Instagram Stories, Feed, or Reels. */
    fun createRepostIntent(item: MediaItem, target: RepostTarget): Intent {
        val mime = if (item.mediaType == "video") "video/*" else "image/*"
        val uri = Uri.fromFile(File(item.filePath))
        return when (target) {
            RepostTarget.STORY -> Intent("com.instagram.share.ADD_TO_STORY").apply {
                setPackage("com.instagram.android")
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            RepostTarget.REEL -> Intent("com.instagram.share.ADD_TO_REEL").apply {
                setPackage("com.instagram.android")
                setDataAndType(uri, "video/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            RepostTarget.FEED -> Intent(Intent.ACTION_SEND).apply {
                setPackage("com.instagram.android")
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    fun exportToZip(items: List<MediaItem>, outZip: File): Boolean {
        return try {
            ZipOutputStream(FileOutputStream(outZip)).use { zos ->
                for (it in items) {
                    val f = File(it.filePath)
                    if (!f.exists()) continue
                    zos.putNextEntry(ZipEntry("${it.username}_${f.name}"))
                    f.inputStream().use { inp -> inp.copyTo(zos) }
                    zos.closeEntry()
                }
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun saveIndex(context: Context, items: List<MediaItem>) {
        val arr = JSONArray()
        for (it in items) {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("filePath", it.filePath)
                put("sourceUrl", it.sourceUrl)
                put("username", it.username)
                put("source", it.source)
                put("mediaType", it.mediaType)
                put("folder", it.folder)
                put("savedAtMs", it.savedAtMs)
                put("sizeBytes", it.sizeBytes)
                put("isLocked", it.isLocked)
            })
        }
        indexFile(context).writeText(arr.toString(2))
    }
}
