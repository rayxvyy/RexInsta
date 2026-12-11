package com.rexinsta.android.core.dm

import android.content.Context
import com.rexinsta.android.core.prefs.RexPrefs
import org.json.JSONArray
import org.json.JSONObject

/**
 * Giphy URL/ID resolver & pinned favorite GIFs store.
 */
object GiphyAndGifStore {
    data class PinnedGif(val id: String, val url: String, val label: String)

    private val GIPHY_URL_REGEX = Regex("""giphy\.com/(?:gifs|media)/(?:[^/]+-)?([A-Za-z0-9]+)""")

    fun resolveGiphyInput(input: String): String? {
        val trimmed = input.trim()
        val m = GIPHY_URL_REGEX.find(trimmed)
        val id = when {
            m != null -> m.groupValues[1]
            trimmed.matches(Regex("^[A-Za-z0-9]{10,24}$")) -> trimmed
            else -> return null
        }
        return "https://media.giphy.com/media/$id/giphy.gif"
    }

    fun getPinnedGifs(): List<PinnedGif> {
        val raw = RexPrefs.getString(RexPrefs.PINNED_GIFS_JSON, "[]")
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PinnedGif(o.getString("id"), o.getString("url"), o.optString("label"))
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun pinGif(context: Context, gif: PinnedGif) {
        val list = getPinnedGifs().filterNot { it.id == gif.id }.toMutableList()
        list.add(0, gif)
        val arr = JSONArray()
        for (g in list) {
            arr.put(JSONObject().put("id", g.id).put("url", g.url).put("label", g.label))
        }
        RexPrefs.modulePrefs(context).edit().putString(RexPrefs.PINNED_GIFS_JSON, arr.toString()).apply()
    }
}
