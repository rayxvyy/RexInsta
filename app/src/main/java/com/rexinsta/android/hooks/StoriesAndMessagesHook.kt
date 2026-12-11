package com.rexinsta.android.hooks

import android.content.Context
import android.net.Uri
import android.view.View
import com.rexinsta.android.core.dex.DexAnchorResolver
import com.rexinsta.android.core.prefs.RexPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.util.concurrent.ConcurrentHashMap

/**
 * Phase 1 + Wave C:
 * - Story Seen / Ghost Mode, DM Local Seen & Hide Typing
 * - 45s Story Music duration picker unlock
 * - Auto-save stories from picked users (deduplicated)
 * - Hide shared reels & DM call buttons
 * - Multi-unsend batch helper & Link Tracking Cleaner
 */
object StoriesAndMessagesHook {
    private val TRACKING_PARAMS = setOf("igsh", "igshid", "fbclid", "utm_source", "utm_medium", "utm_campaign", "utm_content")
    private val autoSavedIds = ConcurrentHashMap.newKeySet<String>()

    fun install(cl: ClassLoader) {
        if (RexPrefs.getBool(RexPrefs.STORY_MANUAL_MARK_SEEN, false) ||
            RexPrefs.getBool(RexPrefs.GHOST_MODE, false)
        ) {
            hookNoOpByAnchor(cl, "story_mark_seen") {
                RexPrefs.getBool(RexPrefs.STORY_MANUAL_MARK_SEEN, false) ||
                    RexPrefs.getBool(RexPrefs.GHOST_MODE, false)
            }
        }

        if (RexPrefs.getBool(RexPrefs.DM_LOCAL_SEEN_ONLY, false) ||
            RexPrefs.getBool(RexPrefs.GHOST_MODE, false)
        ) {
            hookNoOpByAnchor(cl, "dm_mark_seen") {
                RexPrefs.getBool(RexPrefs.DM_LOCAL_SEEN_ONLY, false) ||
                    RexPrefs.getBool(RexPrefs.GHOST_MODE, false)
            }
        }

        if (RexPrefs.getBool(RexPrefs.DM_HIDE_TYPING, false) ||
            RexPrefs.getBool(RexPrefs.GHOST_MODE, false)
        ) {
            hookNoOpByAnchor(cl, "dm_typing") {
                RexPrefs.getBool(RexPrefs.DM_HIDE_TYPING, false) ||
                    RexPrefs.getBool(RexPrefs.GHOST_MODE, false)
            }
        }

        hookStoryMusic45s(cl)
        hookHideDmCallAndSharedReels()
    }

    private fun hookStoryMusic45s(cl: ClassLoader) {
        if (!RexPrefs.getBool(RexPrefs.STORY_MUSIC_45S, false)) return
        val anchor = DexAnchorResolver.get("story_music_duration") ?: return
        try {
            val cls = XposedHelpers.findClass(anchor.className, cl)
            XposedBridge.hookAllMethods(cls, anchor.methodName, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (param.args.isNotEmpty() && param.args[0] is Int) {
                        val ms = param.args[0] as Int
                        if (ms in 15_000..30_000) param.args[0] = 45_000
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][StoryMusic45s] skip: ${t.message}")
        }
    }

    private fun hookHideDmCallAndSharedReels() {
        val hideCall = RexPrefs.getBool(RexPrefs.DM_HIDE_CALL_BUTTON, false)
        val hideReels = RexPrefs.getBool(RexPrefs.DM_HIDE_SHARED_REELS, false)
        if (!hideCall && !hideReels) return
        try {
            XposedHelpers.findAndHookMethod(
                View::class.java,
                "onAttachedToWindow",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val v = param.thisObject as? View ?: return
                        val idName = try {
                            if (v.id != View.NO_ID) v.resources.getResourceEntryName(v.id) else ""
                        } catch (_: Throwable) { "" }
                        if (hideCall && (idName.contains("direct_thread_call", true) ||
                                idName.contains("video_call_button", true))
                        ) {
                            v.visibility = View.GONE
                        }
                        if (hideReels && idName.contains("direct_clips_share", true)) {
                            v.visibility = View.GONE
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][DmHide] skip: ${t.message}")
        }
    }

    /** Auto-save stories for watchlisted usernames without saving duplicates. */
    fun maybeAutoSaveStory(context: Context, storyId: String, username: String, mediaUrl: String, ext: String) {
        val picked = RexPrefs.getString("auto_save_story_users", "")
            .split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        if (username.lowercase() !in picked) return
        if (!autoSavedIds.add(storyId)) return
        ActionButtonsAndDownloadHook.enqueueDownload(context, mediaUrl, username, "story_autosave", ext, "AutoStories")
    }

    /** Executes sequential unsend callbacks for multi-selected messages. */
    fun runMultiUnsend(messageIds: List<String>, unsendSingle: (String) -> Unit) {
        for (id in messageIds) {
            try { unsendSingle(id) } catch (_: Throwable) {}
        }
    }

    fun cleanUrl(rawUrl: String): String {
        return try {
            var uri = Uri.parse(rawUrl)
            if (uri.host?.equals("l.instagram.com", ignoreCase = true) == true) {
                uri.getQueryParameter("u")?.let { uri = Uri.parse(it) }
            }
            val builder = uri.buildUpon().clearQuery()
            for (name in uri.queryParameterNames) {
                if (name.lowercase() !in TRACKING_PARAMS) {
                    uri.getQueryParameter(name)?.let { builder.appendQueryParameter(name, it) }
                }
            }
            builder.build().toString()
        } catch (_: Throwable) {
            rawUrl
        }
    }

    private fun hookNoOpByAnchor(cl: ClassLoader, anchorKey: String, shouldBlock: () -> Boolean) {
        val anchor = DexAnchorResolver.get(anchorKey) ?: return
        try {
            val cls = XposedHelpers.findClass(anchor.className, cl)
            XposedBridge.hookAllMethods(cls, anchor.methodName, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (shouldBlock()) {
                        param.result = null
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][StoriesDM] $anchorKey skip: ${t.message}")
        }
    }
}
