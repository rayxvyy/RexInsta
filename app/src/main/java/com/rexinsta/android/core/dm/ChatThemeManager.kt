package com.rexinsta.android.core.dm

import android.content.Context
import android.graphics.Color
import com.rexinsta.android.core.prefs.RexPrefs
import org.json.JSONObject
import java.util.Calendar

/**
 * Per-chat and global DM theme manager:
 * wallpaper path, incoming/outgoing bubble colors, text color, bar color, and day/night schedule.
 */
object ChatThemeManager {
    data class ChatTheme(
        val name: String,
        val wallpaperPath: String = "",
        val backgroundColor: Int = Color.BLACK,
        val outgoingBubbleColor: Int = Color.parseColor("#6750A4"),
        val incomingBubbleColor: Int = Color.parseColor("#23232A"),
        val textColor: Int = Color.WHITE
    )

    private const val KEY_THEMES = "rex_chat_themes_json"
    private const val KEY_NIGHT_START_HOUR = "rex_chat_night_start_hour"
    private const val KEY_NIGHT_END_HOUR = "rex_chat_night_end_hour"

    fun isNightScheduleActive(): Boolean {
        val start = RexPrefs.getInt(KEY_NIGHT_START_HOUR, 20)
        val end = RexPrefs.getInt(KEY_NIGHT_END_HOUR, 7)
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return if (start > end) (hour >= start || hour < end) else (hour in start until end)
    }

    fun saveThemeForThread(context: Context, threadId: String, theme: ChatTheme) {
        val prefs = RexPrefs.modulePrefs(context)
        val root = try { JSONObject(prefs.getString(KEY_THEMES, "{}") ?: "{}") } catch (_: Throwable) { JSONObject() }
        root.put(threadId, JSONObject().apply {
            put("name", theme.name)
            put("wallpaperPath", theme.wallpaperPath)
            put("backgroundColor", theme.backgroundColor)
            put("outgoingBubbleColor", theme.outgoingBubbleColor)
            put("incomingBubbleColor", theme.incomingBubbleColor)
            put("textColor", theme.textColor)
        })
        prefs.edit().putString(KEY_THEMES, root.toString()).apply()
    }

    fun getThemeForThread(threadId: String): ChatTheme? {
        val raw = RexPrefs.getString(KEY_THEMES, "")
        if (raw.isBlank()) return null
        return try {
            val root = JSONObject(raw)
            val o = root.optJSONObject(threadId) ?: root.optJSONObject("global") ?: return null
            ChatTheme(
                name = o.optString("name", "Custom"),
                wallpaperPath = o.optString("wallpaperPath"),
                backgroundColor = o.optInt("backgroundColor", Color.BLACK),
                outgoingBubbleColor = o.optInt("outgoingBubbleColor", Color.parseColor("#6750A4")),
                incomingBubbleColor = o.optInt("incomingBubbleColor", Color.parseColor("#23232A")),
                textColor = o.optInt("textColor", Color.WHITE)
            )
        } catch (_: Throwable) {
            null
        }
    }
}
