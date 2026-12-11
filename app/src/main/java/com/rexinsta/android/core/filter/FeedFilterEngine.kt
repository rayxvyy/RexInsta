package com.rexinsta.android.core.filter

import android.content.Context
import com.rexinsta.android.core.prefs.RexPrefs
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Unified per-place & shared feed filter engine for RexInsta.
 * Supports Feed, Reels, Stories, Explore, and Profile grids with:
 * - Ads, Suggested, Meta AI, Paid Partnerships, AI-labeled posts
 * - Post age, media type, video length, engagement thresholds
 * - Whole-word hidden words & hidden accounts ("Hide like this" + undo)
 * - Daily Declutter stats persisted for charts in the UI
 */
object FeedFilterEngine {
    enum class Surface { FEED, REELS, STORIES, EXPLORE, PROFILE }

    data class MediaSummary(
        val id: String,
        val authorUsername: String,
        val caption: String,
        val isSponsored: Boolean,
        val isSuggested: Boolean,
        val isMetaAi: Boolean,
        val isAiLabeled: Boolean,
        val isPaidPartnership: Boolean,
        val isOwnPost: Boolean,
        val mediaType: String, // photo | video | carousel | reel
        val ageHours: Long,
        val durationSec: Int,
        val likeCount: Long
    )

    data class FilterRuleSet(
        val hideAds: Boolean,
        val hideSuggested: Boolean,
        val hideMetaAi: Boolean,
        val hideAiLabeled: Boolean,
        val hidePaidPartnerships: Boolean,
        val maxAgeHours: Long,
        val maxDurationSec: Int,
        val minLikes: Long,
        val hiddenWords: Set<String>,
        val hiddenAccounts: Set<String>
    )

    private val dailyCounts = ConcurrentHashMap<String, AtomicInteger>()
    private val runtimeHiddenWords = ConcurrentHashMap.newKeySet<String>()
    private val runtimeHiddenAccounts = ConcurrentHashMap.newKeySet<String>()

    fun currentRules(surface: Surface): FilterRuleSet {
        val hideAds = when (surface) {
            Surface.FEED -> RexPrefs.getBool(RexPrefs.HIDE_FEED_ADS, false)
            Surface.REELS -> RexPrefs.getBool(RexPrefs.HIDE_REELS_ADS, false)
            Surface.STORIES -> RexPrefs.getBool(RexPrefs.HIDE_STORY_ADS, false)
            Surface.EXPLORE -> RexPrefs.getBool(RexPrefs.HIDE_EXPLORE_ADS, false)
            Surface.PROFILE -> false
        }
        val words = parseCsv(RexPrefs.getString(RexPrefs.FILTER_HIDDEN_WORDS)) + runtimeHiddenWords
        val accounts = parseCsv(RexPrefs.getString(RexPrefs.FILTER_HIDDEN_ACCOUNTS)) + runtimeHiddenAccounts
        return FilterRuleSet(
            hideAds = hideAds,
            hideSuggested = RexPrefs.getBool(RexPrefs.HIDE_SUGGESTED_POSTS, false),
            hideMetaAi = RexPrefs.getBool(RexPrefs.HIDE_META_AI, false),
            hideAiLabeled = RexPrefs.getBool(RexPrefs.FILTER_AI_POSTS, false),
            hidePaidPartnerships = RexPrefs.getBool(RexPrefs.FILTER_PAID_PARTNERSHIPS, false),
            maxAgeHours = RexPrefs.getInt("filter_max_age_hours", 0).toLong(),
            maxDurationSec = RexPrefs.getInt("filter_max_duration_sec", 0),
            minLikes = RexPrefs.getInt("filter_min_likes", 0).toLong(),
            hiddenWords = words,
            hiddenAccounts = accounts
        )
    }

    /** Returns reason string if item should be hidden, or null to keep. Never hides user's own posts. */
    fun evaluate(surface: Surface, item: MediaSummary): String? {
        if (item.isOwnPost) return null
        val r = currentRules(surface)
        if (r.hideAds && item.isSponsored) return record("ads")
        if (r.hideSuggested && item.isSuggested) return record("suggested")
        if (r.hideMetaAi && item.isMetaAi) return record("meta_ai")
        if (r.hideAiLabeled && item.isAiLabeled) return record("ai_labeled")
        if (r.hidePaidPartnerships && item.isPaidPartnership) return record("partnership")
        if (r.maxAgeHours > 0 && item.ageHours > r.maxAgeHours) return record("age")
        if (r.maxDurationSec > 0 && item.durationSec > r.maxDurationSec) return record("duration")
        if (r.minLikes > 0 && item.likeCount in 1 until r.minLikes) return record("engagement")

        if (r.hiddenAccounts.isNotEmpty() && item.authorUsername.lowercase() in r.hiddenAccounts) {
            return record("account")
        }
        if (r.hiddenWords.isNotEmpty() && item.caption.isNotBlank()) {
            val lower = item.caption.lowercase()
            if (r.hiddenWords.any { w -> Regex("\\b${Regex.escape(w)}\\b").containsMatchIn(lower) }) {
                return record("word")
            }
        }
        return null
    }

    /** "Hide like this" quick action with undo support. */
    fun hideAccountTemporarily(username: String): () -> Unit {
        val norm = username.trim().lowercase()
        runtimeHiddenAccounts.add(norm)
        return { runtimeHiddenAccounts.remove(norm) }
    }

    fun hideWordTemporarily(word: String): () -> Unit {
        val norm = word.trim().lowercase()
        runtimeHiddenWords.add(norm)
        return { runtimeHiddenWords.remove(norm) }
    }

    fun getTodayStats(): Map<String, Int> {
        val prefix = todayKey() + ":"
        return dailyCounts.entries
            .filter { it.key.startsWith(prefix) }
            .associate { it.key.removePrefix(prefix) to it.value.get() }
    }

    fun persistStats(context: Context) {
        val obj = JSONObject()
        for ((k, v) in dailyCounts) obj.put(k, v.get())
        RexPrefs.modulePrefs(context).edit().putString("declutter_stats_json", obj.toString()).apply()
    }

    private fun record(category: String): String {
        val key = "${todayKey()}:$category"
        dailyCounts.computeIfAbsent(key) { AtomicInteger(0) }.incrementAndGet()
        return category
    }

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun parseCsv(raw: String): Set<String> =
        raw.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
}
