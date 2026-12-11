package com.rexinsta.android.hooks

import com.rexinsta.android.core.dex.DexAnchorResolver
import com.rexinsta.android.core.prefs.RexPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Blocks Instagram client-side analytics & telemetry beacons (Falco, Loom, logging_client_events).
 */
object AnalyticsBlockHook {
    private val BLOCKED_ENDPOINTS = listOf(
        "logging_client_events",
        "/api/v1/loom",
        "falco",
        "graph.instagram.com/logging"
    )

    fun install(cl: ClassLoader) {
        if (!RexPrefs.getBool("block_analytics", false)) return
        val anchor = DexAnchorResolver.get("analytics_logger") ?: return
        try {
            val cls = XposedHelpers.findClass(anchor.className, cl)
            XposedBridge.hookAllMethods(cls, anchor.methodName, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!RexPrefs.getBool("block_analytics", false)) return
                    val joined = param.args.joinToString(" ") { it?.toString().orEmpty() }
                    if (BLOCKED_ENDPOINTS.any { ep -> joined.contains(ep, ignoreCase = true) }) {
                        param.result = null
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][Analytics] skip: ${t.message}")
        }
    }
}
