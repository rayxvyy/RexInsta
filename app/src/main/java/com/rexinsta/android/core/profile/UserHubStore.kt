package com.rexinsta.android.core.profile

import android.content.Context
import com.rexinsta.android.core.gallery.PrivateGalleryStore
import com.rexinsta.android.core.prefs.RexPrefs
import org.json.JSONObject

/**
 * Wave D: User Hub — aggregates everything RexInsta knows about a username:
 * saved gallery items, visit count, and per-person switches (hide posts without unfollowing,
 * auto-save stories, hide typing).
 */
object UserHubStore {
    data class PersonConfig(
        val username: String,
        val hidePostsWithoutUnfollowing: Boolean = false,
        val autoSaveStories: Boolean = false,
        val hideTyping: Boolean = false
    )

    data class UserHubSnapshot(
        val config: PersonConfig,
        val visitCount: Int,
        val savedMediaCount: Int
    )

    private const val KEY_HUB = "rex_user_hub_json"

    fun savePersonConfig(context: Context, cfg: PersonConfig) {
        val prefs = RexPrefs.modulePrefs(context)
        val root = try { JSONObject(prefs.getString(KEY_HUB, "{}") ?: "{}") } catch (_: Throwable) { JSONObject() }
        root.put(cfg.username.lowercase(), JSONObject().apply {
            put("hidePosts", cfg.hidePostsWithoutUnfollowing)
            put("autoSaveStories", cfg.autoSaveStories)
            put("hideTyping", cfg.hideTyping)
        })
        prefs.edit().putString(KEY_HUB, root.toString()).apply()
    }

    fun getPersonConfig(username: String): PersonConfig {
        val raw = RexPrefs.getString(KEY_HUB, "")
        if (raw.isBlank()) return PersonConfig(username)
        return try {
            val o = JSONObject(raw).optJSONObject(username.lowercase()) ?: return PersonConfig(username)
            PersonConfig(
                username = username,
                hidePostsWithoutUnfollowing = o.optBoolean("hidePosts", false),
                autoSaveStories = o.optBoolean("autoSaveStories", false),
                hideTyping = o.optBoolean("hideTyping", false)
            )
        } catch (_: Throwable) {
            PersonConfig(username)
        }
    }

    fun buildSnapshot(context: Context, username: String): UserHubSnapshot {
        val media = PrivateGalleryStore.evaluateSmartFolder(
            context,
            PrivateGalleryStore.SmartFolderRule("user", username = username),
            includeLocked = false
        )
        return UserHubSnapshot(
            config = getPersonConfig(username),
            visitCount = ProfileVisitStore.getVisitCount(context, username),
            savedMediaCount = media.size
        )
    }
}
