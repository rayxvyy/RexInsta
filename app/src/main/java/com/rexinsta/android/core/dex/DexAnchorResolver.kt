package com.rexinsta.android.core.dex

import android.content.Context
import de.robv.android.xposed.XposedBridge
import org.json.JSONObject
import org.luckypray.dexkit.DexKitBridge
import java.io.File

/**
 * Resolves R8/Redex-obfuscated Instagram Android classes & methods at runtime using DexKit
 * and caches results per Instagram versionCode for instant subsequent launches.
 */
object DexAnchorResolver {
    data class ResolvedMethod(val className: String, val methodName: String)

    private const val CACHE_FILE = "rexinsta_dex_anchors.json"
    private val anchors = mutableMapOf<String, ResolvedMethod>()

    fun init(context: Context, apkPath: String, versionCode: Long) {
        val cacheFile = File(context.cacheDir, CACHE_FILE)
        if (loadCache(cacheFile, versionCode)) {
            XposedBridge.log("[RexInsta] Loaded ${anchors.size} cached DexKit anchors for v$versionCode")
            return
        }

        try {
            System.loadLibrary("dexkit")
            DexKitBridge.create(apkPath).use { bridge ->
                findFirstMethod(bridge, listOf("is_sponsored", "sponsored_label"), "ad_checker")
                findFirstMethod(bridge, listOf("AdaptationSet", "Representation"), "dash_selector")
                findFirstMethod(bridge, listOf("media/seen"), "story_mark_seen")
                findFirstMethod(bridge, listOf("indicate_activity"), "dm_typing")
                findFirstMethod(bridge, listOf("mark_thread_seen"), "dm_mark_seen")
                findFirstMethod(bridge, listOf("max_account_limit"), "multi_account_limit")
                findFirstMethod(bridge, listOf("clip_duration"), "story_music_duration")
                findFirstMethod(bridge, listOf("warm_start_refresh"), "hot_start_refresh")
                findFirstMethod(bridge, listOf("is_employee", "InternalSettings"), "ig_dev_options")
                findFirstMethod(bridge, listOf("logging_client_events"), "analytics_logger")
                findFirstMethod(bridge, listOf("search_typeahead"), "search_results_adapter")
                findFirstMethod(bridge, listOf("story_tray"), "story_tray_adapter")
            }
            saveCache(cacheFile, versionCode)
            XposedBridge.log("[RexInsta] Resolved & cached ${anchors.size} DexKit anchors for v$versionCode")
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta] DexKit scan warning: ${t.message}")
        }
    }

    fun get(key: String): ResolvedMethod? = anchors[key]

    private fun findFirstMethod(bridge: DexKitBridge, strings: List<String>, key: String) {
        val found = bridge.findMethod {
            matcher {
                usingStrings = strings
            }
        }.firstOrNull() ?: return
        anchors[key] = ResolvedMethod(found.declaredClassName, found.name)
    }

    private fun loadCache(file: File, versionCode: Long): Boolean {
        if (!file.exists()) return false
        return try {
            val obj = JSONObject(file.readText())
            if (obj.optLong("versionCode", -1L) != versionCode) return false
            val map = obj.getJSONObject("anchors")
            val it = map.keys()
            while (it.hasNext()) {
                val k = it.next()
                val m = map.getJSONObject(k)
                anchors[k] = ResolvedMethod(m.getString("cls"), m.getString("mth"))
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun saveCache(file: File, versionCode: Long) {
        val map = JSONObject()
        for ((k, v) in anchors) {
            map.put(k, JSONObject().put("cls", v.className).put("mth", v.methodName))
        }
        val root = JSONObject().put("versionCode", versionCode).put("anchors", map)
        file.writeText(root.toString())
    }
}
