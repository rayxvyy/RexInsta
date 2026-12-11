package com.rexinsta.android.core.stories

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local Story Watch History & Own-Story Viewer Archive:
 * - Watched & liked stories log
 * - Viewer list search, liked-only filter & top-viewer ranking
 */
object StoryArchiveStore {
    data class WatchedStory(
        val storyId: String,
        val username: String,
        val watchedAtMs: Long,
        val liked: Boolean
    )

    data class ViewerRecord(
        val username: String,
        val totalViews: Int,
        val totalLikes: Int,
        val lastReaction: String,
        val lastSeenMs: Long
    )

    private fun historyFile(context: Context): File = File(context.filesDir, "rex_story_history.json")
    private fun viewersFile(context: Context): File = File(context.filesDir, "rex_story_viewers.json")

    fun recordWatched(context: Context, entry: WatchedStory) {
        val list = getWatchedHistory(context).filterNot { it.storyId == entry.storyId }.toMutableList()
        list.add(0, entry)
        val arr = JSONArray()
        for (e in list.take(1000)) {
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

    fun recordViewer(context: Context, username: String, liked: Boolean = false, reaction: String = "") {
        val map = getRankedViewers(context).associateBy { it.username }.toMutableMap()
        val prev = map[username]
        map[username] = ViewerRecord(
            username = username,
            totalViews = (prev?.totalViews ?: 0) + 1,
            totalLikes = (prev?.totalLikes ?: 0) + if (liked) 1 else 0,
            lastReaction = reaction.ifBlank { prev?.lastReaction.orEmpty() },
            lastSeenMs = System.currentTimeMillis()
        )
        val arr = JSONArray()
        for (v in map.values) {
            arr.put(JSONObject().apply {
                put("username", v.username)
                put("totalViews", v.totalViews)
                put("totalLikes", v.totalLikes)
                put("lastReaction", v.lastReaction)
                put("lastSeenMs", v.lastSeenMs)
            })
        }
        viewersFile(context).writeText(arr.toString())
    }

    fun getRankedViewers(
        context: Context,
        query: String = "",
        likedOnly: Boolean = false
    ): List<ViewerRecord> {
        val f = viewersFile(context)
        if (!f.exists()) return emptyList()
        return try {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ViewerRecord(
                    username = o.getString("username"),
                    totalViews = o.optInt("totalViews", 1),
                    totalLikes = o.optInt("totalLikes", 0),
                    lastReaction = o.optString("lastReaction"),
                    lastSeenMs = o.optLong("lastSeenMs", 0L)
                )
            }.filter { v ->
                (query.isBlank() || v.username.contains(query, ignoreCase = true)) &&
                    (!likedOnly || v.totalLikes > 0)
            }.sortedByDescending { it.totalViews * 10 + it.totalLikes }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
