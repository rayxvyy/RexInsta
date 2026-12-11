package com.rexinsta.android.core.stories

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local Story Watch History & Own-Story Viewer Archive (supports search, viewer ranking, and likes).
 */
object StoryArchiveStore {
    data class WatchedStory(
        val storyId: String,
        val username: String,
        val watchedAtMs: Long,
        val liked: Boolean
    )

    private fun historyFile(context: Context): File = File(context.filesDir, "rex_story_history.json")

    fun recordWatched(context: Context, entry: WatchedStory) {
        val list = getWatchedHistory(context).filterNot { it.storyId == entry.storyId }.toMutableList()
        list.add(0, entry)
        val trimmed = list.take(1000)
        val arr = JSONArray()
        for (e in trimmed) {
            arr.put(JSONObject().apply {
                put("storyId", e.storyId)
                put("username", e.username)
                put("watchedAtMs", e.watchedAtMs)
                put("liked", e.liked)
            })
        }
        historyFile(context).writeText(arr.toString())
    }

    fun getWatchedHistory(context: Context, filterUser: String = ""): List<WatchedStory> {
        val f = historyFile(context)
        if (!f.exists()) return emptyList()
        return try {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                WatchedStory(
                    storyId = o.getString("storyId"),
                    username = o.getString("username"),
                    watchedAtMs = o.optLong("watchedAtMs", 0L),
                    liked = o.optBoolean("liked", false)
                )
            }.filter { filterUser.isBlank() || it.username.contains(filterUser, ignoreCase = true) }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
