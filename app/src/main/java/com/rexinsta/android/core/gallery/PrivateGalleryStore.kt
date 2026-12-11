package com.rexinsta.android.core.gallery

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Private Gallery Library for RexInsta:
 * - Tracks every saved photo, video, audio & GIF with username, source, date, size & folder
 * - Smart folders (dynamic filter predicates)
 * - Download history + redownload URL
 * - Bulk ZIP export for profiles or folders
 */
object PrivateGalleryStore {
    data class MediaItem(
        val id: String,
        val filePath: String,
        val sourceUrl: String,
        val username: String,
        val source: String, // feed | reel | story | dm | audio
        val mediaType: String, // photo | video | audio | gif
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

    private fun indexFile(context: Context): File = File(galleryDir(context), "index.json")

    fun galleryDir(context: Context): File =
        File(context.filesDir, "rex_gallery").apply { mkdirs() }

    fun addItem(context: Context, item: MediaItem) {
        val list = listItems(context).toMutableList()
        list.add(0, item)
        saveIndex(context, list)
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

    fun evaluateSmartFolder(context: Context, rule: SmartFolderRule): List<MediaItem> {
        return listItems(context).filter { item ->
            (rule.mediaType == null || item.mediaType.equals(rule.mediaType, ignoreCase = true)) &&
                (rule.source == null || item.source.equals(rule.source, ignoreCase = true)) &&
                (rule.username == null || item.username.equals(rule.username, ignoreCase = true))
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
