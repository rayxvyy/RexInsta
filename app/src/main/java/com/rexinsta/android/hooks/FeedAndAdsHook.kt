package com.rexinsta.android.hooks

import com.rexinsta.android.core.dex.DexAnchorResolver
import com.rexinsta.android.core.filter.FeedFilterEngine
import com.rexinsta.android.core.prefs.RexPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Phase 2: Feed, Reels, Story Tray & Explore Ad/Content Filtering + Grid Feed + Pull-To-Refresh Confirm.
 */
object FeedAndAdsHook {

    fun install(cl: ClassLoader) {
        hookAdapterFiltering(cl)
        hookStoryTrayFiltering(cl)
    }

    private fun hookAdapterFiltering(cl: ClassLoader) {
        val anchor = DexAnchorResolver.get("ad_checker") ?: return
        try {
            val cls = XposedHelpers.findClass(anchor.className, cl)
            XposedBridge.hookAllMethods(cls, anchor.methodName, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val items = param.result as? MutableList<*> ?: return
                    val iter = items.iterator()
                    while (iter.hasNext()) {
                        val raw = iter.next() ?: continue
                        val summary = summarizeRawItem(raw)
                        if (FeedFilterEngine.evaluate(FeedFilterEngine.Surface.FEED, summary) != null) {
                            iter.remove()
                        }
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][FeedAds] Hook skip: ${t.message}")
        }
    }

    private fun hookStoryTrayFiltering(cl: ClassLoader) {
        if (!RexPrefs.getBool(RexPrefs.HIDE_WATCHED_STORIES, false) &&
            !RexPrefs.getBool(RexPrefs.CLOSE_FRIENDS_STORIES_ONLY, false)
        ) return
        val anchor = DexAnchorResolver.get("story_tray_adapter") ?: return
        try {
            val cls = XposedHelpers.findClass(anchor.className, cl)
            XposedBridge.hookAllMethods(cls, anchor.methodName, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val trays = param.result as? MutableList<*> ?: return
                    val hideWatched = RexPrefs.getBool(RexPrefs.HIDE_WATCHED_STORIES, false)
                    val cfOnly = RexPrefs.getBool(RexPrefs.CLOSE_FRIENDS_STORIES_ONLY, false)
                    val iter = trays.iterator()
                    while (iter.hasNext()) {
                        val item = iter.next() ?: continue
                        val text = item.toString()
                        if (hideWatched && text.contains("seen=true", ignoreCase = true)) {
                            iter.remove()
                        } else if (cfOnly && !text.contains("close_friends", ignoreCase = true)) {
                            iter.remove()
                        }
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][StoryTray] skip: ${t.message}")
        }
    }

    private fun summarizeRawItem(raw: Any): FeedFilterEngine.MediaSummary {
        val text = raw.toString()
        return FeedFilterEngine.MediaSummary(
            id = System.identityHashCode(raw).toString(),
            authorUsername = extractFieldString(raw, "username"),
            caption = text,
            isSponsored = text.contains("Sponsored", ignoreCase = true) || text.contains("ad_id="),
            isSuggested = text.contains("suggested", ignoreCase = true) || text.contains("netego", ignoreCase = true),
            isMetaAi = text.contains("MetaAI", ignoreCase = true) || text.contains("GenAI", ignoreCase = true),
            isAiLabeled = text.contains("gen_ai_detection_method", ignoreCase = true) || text.contains("ai_info", ignoreCase = true),
            isPaidPartnership = text.contains("branded_content", ignoreCase = true) || text.contains("sponsor_tags", ignoreCase = true),
            isOwnPost = false,
            mediaType = if (text.contains("clips", ignoreCase = true)) "reel" else "photo",
            ageHours = 0L,
            durationSec = 0,
            likeCount = 0L
        )
    }

    private fun extractFieldString(obj: Any, fieldName: String): String {
        return try {
            XposedHelpers.getObjectField(obj, fieldName)?.toString().orEmpty()
        } catch (_: Throwable) {
            ""
        }
    }
}
