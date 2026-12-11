package com.rexinsta.android.core.prefs

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.util.Base64
import de.robv.android.xposed.XSharedPreferences
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Dual-mode preferences bridge for RexInsta:
 * - Root (LSPosed): reads via XSharedPreferences.
 * - Non-Root (LSPatch): syncs via RexPrefsProvider ContentProvider.
 * Includes AES-256-GCM password-protected JSON backup/restore.
 */
object RexPrefs {
    const val MODULE_PKG = "com.rexinsta.android"
    const val PREFS_NAME = "rexinsta_prefs"
    val PROVIDER_URI: Uri = Uri.parse("content://$MODULE_PKG.prefs/all")

    // General & Declutter
    const val SAFE_MODE_ONCE = "safe_mode_once"
    const val HIDE_FEED_ADS = "hide_feed_ads"
    const val HIDE_STORY_ADS = "hide_story_ads"
    const val HIDE_REELS_ADS = "hide_reels_ads"
    const val HIDE_EXPLORE_ADS = "hide_explore_ads"
    const val HIDE_SUGGESTED_POSTS = "hide_suggested_posts"
    const val HIDE_META_AI = "hide_meta_ai"
    const val HIDE_SURVEYS_UPSELLS = "hide_surveys_upsells"
    const val KEEP_MY_PLACE = "keep_my_place"
    const val CLEAN_SHARED_LINKS = "clean_shared_links"
    const val UNLIMITED_ACCOUNTS = "unlimited_accounts"
    const val ACCOUNTS_FIRST_SEARCH = "accounts_first_search"
    const val HIDE_NOTES_TRAY = "hide_notes_tray"

    // Media Quality & Playback
    const val MAX_VIDEO_QUALITY = "max_video_quality"
    const val MAX_PHOTO_QUALITY = "max_photo_quality"
    const val PLAY_MUTED_AUDIO = "play_muted_audio"
    const val HIDE_MUTED_AUDIO_TOAST = "hide_muted_audio_toast"
    const val START_VIDEOS_WITH_SOUND = "start_videos_with_sound"
    const val SILENT_CAMERA_SHUTTER = "silent_camera_shutter"
    const val DISABLE_AUTOPLAY = "disable_autoplay"

    // Feed & Filters
    const val FILTER_AI_POSTS = "filter_ai_posts"
    const val FILTER_PAID_PARTNERSHIPS = "filter_paid_partnerships"
    const val FILTER_HIDDEN_WORDS = "filter_hidden_words"
    const val FILTER_HIDDEN_ACCOUNTS = "filter_hidden_accounts"
    const val GRID_FEED_ENABLED = "grid_feed_enabled"
    const val HIDE_WATCHED_STORIES = "hide_watched_stories"
    const val CLOSE_FRIENDS_STORIES_ONLY = "close_friends_stories_only"

    // Reels
    const val REELS_AUTO_SCROLL = "reels_auto_scroll"
    const val REELS_SKIP_PHOTO_ADS = "reels_skip_photo_ads"
    const val REELS_PLAYBACK_PANEL = "reels_playback_panel"
    const val REELS_DAILY_LIMIT_MINUTES = "reels_daily_limit_minutes"
    const val DISABLE_REELS_SCROLL_OUTSIDE = "disable_reels_scroll_outside"

    // Action Buttons & Saving
    const val ACTION_BUTTON_STYLE = "action_button_style" // solid | blurred | invisible
    const val CUSTOM_FILENAME_TEMPLATE = "custom_filename_template"
    const val GALLERY_PRIVATE_MODE = "gallery_private_mode"

    // Stories & Messages
    const val STORY_MANUAL_MARK_SEEN = "story_manual_mark_seen"
    const val STORY_MUSIC_45S = "story_music_45s"
    const val DM_LOCAL_SEEN_ONLY = "dm_local_seen_only"
    const val DM_HIDE_TYPING = "dm_hide_typing"
    const val DM_CHAT_THEMES = "dm_chat_themes"
    const val DM_HIDE_SHARED_REELS = "dm_hide_shared_reels"
    const val DM_HIDE_CALL_BUTTON = "dm_hide_call_button"
    const val GIPHY_LINK_PASTE = "giphy_link_paste"
    const val PINNED_GIFS_JSON = "pinned_gifs_json"

    // Look & Feel
    const val OLED_DARK_THEME = "oled_dark_theme"
    const val CUSTOM_FONT_PATH = "custom_font_path"
    const val HIDE_REELS_TAB = "hide_reels_tab"
    const val HIDE_EXPLORE_TAB = "hide_explore_tab"
    const val HIDE_CREATE_TAB = "hide_create_tab"
    const val CONFIRM_LIKES = "confirm_likes"
    const val CONFIRM_FOLLOWS = "confirm_follows"
    const val CONFIRM_REPOSTS = "confirm_reposts"
    const val CONFIRM_USE_UNDO_TIMER = "confirm_use_undo_timer"
    const val NOTIFICATION_PILL_ENABLED = "notification_pill_enabled"

    // Profiles, Security & Feature Lab
    const val FOLLOWS_YOU_BACK_BADGE = "follows_you_back_badge"
    const val FULL_EXACT_COUNTS = "full_exact_counts"
    const val PROFILE_VISIT_LOG = "profile_visit_log"
    const val GHOST_MODE = "ghost_mode"
    const val BIOMETRIC_APP_LOCK = "biometric_app_lock"
    const val MESSAGES_ONLY_MODE = "messages_only_mode"
    const val FEATURE_LAB_ENABLED = "feature_lab_enabled"
    const val FEATURE_LAB_OVERRIDES_JSON = "feature_lab_overrides_json"

    @Volatile
    private var xPrefs: XSharedPreferences? = null
    private val cache = mutableMapOf<String, Any?>()

    fun initInHook(context: Context? = null) {
        try {
            val xp = XSharedPreferences(MODULE_PKG, PREFS_NAME)
            if (xp.file.canRead()) {
                xp.reload()
                xPrefs = xp
            }
        } catch (_: Throwable) {
            // Non-root LSPatch path falls through to ContentProvider
        }
        if (context != null) {
            syncFromProvider(context)
        }
    }

    fun syncFromProvider(context: Context) {
        try {
            context.contentResolver.query(PROVIDER_URI, null, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val k = c.getString(0)
                    val t = c.getString(1)
                    val v = c.getString(2)
                    cache[k] = when (t) {
                        "bool" -> v.toBoolean()
                        "int" -> v.toIntOrNull() ?: 0
                        "long" -> v.toLongOrNull() ?: 0L
                        else -> v
                    }
                }
            }
        } catch (_: Throwable) {
            // Provider unavailable before app starts
        }
    }

    fun getBool(key: String, default: Boolean = false): Boolean {
        xPrefs?.let {
            it.reload()
            if (it.contains(key)) return it.getBoolean(key, default)
        }
        return (cache[key] as? Boolean) ?: default
    }

    fun getInt(key: String, default: Int = 0): Int {
        xPrefs?.let {
            it.reload()
            if (it.contains(key)) return it.getInt(key, default)
        }
        return (cache[key] as? Int) ?: default
    }

    fun getString(key: String, default: String = ""): String {
        xPrefs?.let {
            it.reload()
            if (it.contains(key)) return it.getString(key, default) ?: default
        }
        return (cache[key] as? String) ?: default
    }

    @Suppress("DEPRECATION")
    fun modulePrefs(context: Context): SharedPreferences {
        return try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_WORLD_READABLE)
        } catch (_: SecurityException) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    fun exportBackup(context: Context, password: String? = null): String {
        val obj = JSONObject()
        for ((k, v) in modulePrefs(context).all) {
            obj.put(k, v)
        }
        val plain = obj.toString(2).toByteArray(Charsets.UTF_8)
        if (password.isNullOrEmpty()) return String(plain, Charsets.UTF_8)

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ct = cipher.doFinal(plain)
        return JSONObject().apply {
            put("rexinsta_backup_enc", "AES-256-GCM")
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("data", Base64.encodeToString(ct, Base64.NO_WRAP))
        }.toString()
    }

    fun importBackup(context: Context, payload: String, password: String? = null): Boolean {
        val root = JSONObject(payload)
        val json = if (root.has("rexinsta_backup_enc")) {
            if (password.isNullOrEmpty()) return false
            val salt = Base64.decode(root.getString("salt"), Base64.NO_WRAP)
            val iv = Base64.decode(root.getString("iv"), Base64.NO_WRAP)
            val ct = Base64.decode(root.getString("data"), Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
            JSONObject(String(cipher.doFinal(ct), Charsets.UTF_8))
        } else root

        val ed = modulePrefs(context).edit()
        val keys = json.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            when (val v = json.get(k)) {
                is Boolean -> ed.putBoolean(k, v)
                is Int -> ed.putInt(k, v)
                is Long -> ed.putLong(k, v)
                is String -> ed.putString(k, v)
            }
        }
        return ed.commit()
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, 100_000, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }
}

class RexPrefsProvider : ContentProvider() {
    override fun onCreate(): Boolean = true
    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val cursor = MatrixCursor(arrayOf("key", "type", "value"))
        val ctx = context ?: return cursor
        for ((k, v) in RexPrefs.modulePrefs(ctx).all) {
            val type = when (v) {
                is Boolean -> "bool"
                is Int -> "int"
                is Long -> "long"
                else -> "string"
            }
            cursor.addRow(arrayOf(k, type, v?.toString() ?: ""))
        }
        return cursor
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.dir/vnd.com.rexinsta.prefs"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
