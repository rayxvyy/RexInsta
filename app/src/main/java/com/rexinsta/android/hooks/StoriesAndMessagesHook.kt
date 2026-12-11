package com.rexinsta.android.hooks

import android.net.Uri
import com.rexinsta.android.core.dex.DexAnchorResolver
import com.rexinsta.android.core.prefs.RexPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Story Seen / Ghost Mode, DM Local Seen & Typing, and Link Tracking Cleaner for RexInsta.
 */
object StoriesAndMessagesHook {
    private val TRACKING_PARAMS = setOf("igsh", "igshid", "fbclid", "utm_source", "utm_medium", "utm_campaign", "utm_content")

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
