package com.rexinsta.android.hooks

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import com.rexinsta.android.core.dex.DexAnchorResolver
import com.rexinsta.android.core.filter.FeedFilterEngine
import com.rexinsta.android.core.prefs.RexPrefs
import com.rexinsta.android.core.ui.ConfirmActionGate
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Phase 2 + Wave A:
 * - Feed, Reels, Story Tray & Explore Ad/Content Filtering
 * - Grid feed layout toggle (converts home feed RecyclerView to multi-column grid)
 * - Confirm pull-to-refresh (SwipeRefreshLayout gate via ConfirmActionGate)
 * - Reorder / hide post buttons & counts (UFI bar customization)
 */
object FeedAndAdsHook {

    fun install(cl: ClassLoader) {
        hookAdapterFiltering(cl)
        hookStoryTrayFiltering(cl)
        hookConfirmPullToRefresh(cl)
        hookGridFeedLayout(cl)
        hookPostButtonsAndCounts()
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

    private fun hookConfirmPullToRefresh(cl: ClassLoader) {
        if (!RexPrefs.getBool("confirm_pull_to_refresh", false)) return
        try {
            val srl = XposedHelpers.findClass("androidx.swiperefreshlayout.widget.SwipeRefreshLayout", cl)
            XposedBridge.hookAllMethods(srl, "setRefreshing", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val refreshing = param.args.firstOrNull() as? Boolean ?: return
                    if (!refreshing) return
                    val view = param.thisObject as? View ?: return
                    val act = view.context as? Activity ?: return
                    param.result = null
                    ConfirmActionGate.gate(act, "confirm_pull_to_refresh", "Refresh Feed?") {
                        XposedBridge.invokeOriginalMethod(param.method, param.thisObject, param.args)
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][PTR] skip: ${t.message}")
        }
    }

    private fun hookGridFeedLayout(cl: ClassLoader) {
        if (!RexPrefs.getBool(RexPrefs.GRID_FEED_ENABLED, false)) return
        try {
            val rv = XposedHelpers.findClass("androidx.recyclerview.widget.RecyclerView", cl)
            val glm = XposedHelpers.findClass("androidx.recyclerview.widget.GridLayoutManager", cl)
            val spans = RexPrefs.getInt("grid_feed_columns", 2).coerceIn(2, 3)
            XposedBridge.hookAllMethods(rv, "setLayoutManager", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as? View ?: return
                    val resName = try { view.resources.getResourceEntryName(view.id) } catch (_: Throwable) { "" }
                    if (resName.contains("feed", ignoreCase = true) && param.args[0]?.javaClass != glm) {
                        val gridLm = XposedHelpers.newInstance(glm, view.context, spans)
                        param.args[0] = gridLm
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][GridFeed] skip: ${t.message}")
        }
    }

    private fun hookPostButtonsAndCounts() {
        val hideCounts = RexPrefs.getBool("hide_post_counts", false)
        val hideShare = RexPrefs.getBool("hide_post_share_btn", false)
        val hideRepost = RexPrefs.getBool("hide_post_repost_btn", false)
        if (!hideCounts && !hideShare && !hideRepost) return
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
                        if (hideCounts && (idName.contains("like_count", true) || idName.contains("comment_count", true))) {
                            v.visibility = View.GONE
                        }
                        if (hideShare && idName.contains("row_feed_button_share", true)) {
                            v.visibility = View.GONE
                        }
                        if (hideRepost && idName.contains("row_feed_button_repost", true)) {
                            v.visibility = View.GONE
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][PostButtons] skip: ${t.message}")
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
