package com.rexinsta.android.hooks

import com.rexinsta.android.core.dex.DexAnchorResolver
import com.rexinsta.android.core.prefs.RexPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.util.concurrent.atomic.AtomicInteger

/**
 * Feed, Reels, Story & Explore Ad/Declutter Filter Engine for RexInsta.
 */
object FeedAndAdsHook {
    val hiddenAdsToday = AtomicInteger(0)
    val hiddenSuggestedToday = AtomicInteger(0)

    fun install(cl: ClassLoader) {
        val anchor = DexAnchorResolver.get("ad_checker") ?: return
        if (!(RexPrefs.getBool(RexPrefs.HIDE_FEED_ADS, false) ||
                RexPrefs.getBool(RexPrefs.HIDE_REELS_ADS, false) ||
                RexPrefs.getBool(RexPrefs.HIDE_STORY_ADS, false) ||
                RexPrefs.getBool(RexPrefs.HIDE_EXPLORE_ADS, false) ||
                RexPrefs.getBool(RexPrefs.HIDE_SUGGESTED_POSTS, false) ||
                RexPrefs.getBool(RexPrefs.HIDE_META_AI, false))
        ) return

        try {
            val cls = XposedHelpers.findClass(anchor.className, cl)
            XposedBridge.hookAllMethods(cls, anchor.methodName, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val items = param.result as? MutableList<*> ?: return
                    val hiddenWords = parseCommaList(RexPrefs.getString(RexPrefs.FILTER_HIDDEN_WORDS))
                    val hiddenUsers = parseCommaList(RexPrefs.getString(RexPrefs.FILTER_HIDDEN_ACCOUNTS))
                    val iter = items.iterator()
                    while (iter.hasNext()) {
                        val item = iter.next() ?: continue
                        if (shouldFilterItem(item, hiddenWords, hiddenUsers)) {
                            iter.remove()
                        }
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][FeedAds] Hook skip: ${t.message}")
        }
    }

    private fun shouldFilterItem(item: Any, hiddenWords: Set<String>, hiddenUsers: Set<String>): Boolean {
        val repr = item.toString()
        if (RexPrefs.getBool(RexPrefs.HIDE_FEED_ADS, false) &&
            (repr.contains("Sponsored", ignoreCase = true) || repr.contains("ad_id="))
        ) {
            hiddenAdsToday.incrementAndGet()
            return true
        }
        if (RexPrefs.getBool(RexPrefs.HIDE_SUGGESTED_POSTS, false) &&
            repr.contains("suggested", ignoreCase = true)
        ) {
            hiddenSuggestedToday.incrementAndGet()
            return true
        }
        if (RexPrefs.getBool(RexPrefs.HIDE_META_AI, false) &&
            (repr.contains("MetaAI", ignoreCase = true) || repr.contains("GenAI", ignoreCase = true))
        ) {
            return true
        }
        if (hiddenWords.isNotEmpty()) {
            val lower = repr.lowercase()
            if (hiddenWords.any { w -> Regex("\\b${Regex.escape(w)}\\b").containsMatchIn(lower) }) {
                return true
            }
        }
        if (hiddenUsers.isNotEmpty()) {
            val lower = repr.lowercase()
            if (hiddenUsers.any { u -> lower.contains(u) }) {
                return true
            }
        }
        return false
    }

    private fun parseCommaList(raw: String): Set<String> =
        raw.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
}
