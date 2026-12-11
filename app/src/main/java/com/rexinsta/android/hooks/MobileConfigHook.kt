package com.rexinsta.android.hooks

import android.content.Context
import com.rexinsta.android.core.prefs.RexPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import org.json.JSONObject

/**
 * RexInsta Feature Lab — MobileConfig native overrides bridge.
 * Hooks Instagram's un-obfuscated `com.facebook.mobileconfig.MobileConfigManagerHolderImpl`
 * and writes user-defined bool/int/double/string overrides into `MobileConfigOverridesTableHolder`.
 */
object MobileConfigHook {
    private const val MC_MANAGER_CLASS = "com.facebook.mobileconfig.MobileConfigManagerHolderImpl"

    @Volatile
    private var overridesTable: Any? = null

    fun install(cl: ClassLoader, context: Context) {
        if (!RexPrefs.getBool(RexPrefs.FEATURE_LAB_ENABLED, false)) return

        try {
            val managerCls = XposedHelpers.findClass(MC_MANAGER_CLASS, cl)
            XposedBridge.hookAllMethods(managerCls, "getOrCreateOverridesTableHolder", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val table = param.result ?: return
                    overridesTable = table
                    applySavedOverrides(table)
                }
            })

            XposedBridge.hookAllConstructors(managerCls, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val table = XposedHelpers.callMethod(param.thisObject, "getOrCreateOverridesTableHolder")
                        if (table != null) {
                            overridesTable = table
                            applySavedOverrides(table)
                        }
                    } catch (_: Throwable) {
                        // Manager not yet finalized
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][MobileConfig] Hook failed: ${t.message}")
        }
    }

    private fun applySavedOverrides(table: Any) {
        val raw = RexPrefs.getString(RexPrefs.FEATURE_LAB_OVERRIDES_JSON, "")
        if (raw.isBlank()) return
        try {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            var applied = 0
            while (keys.hasNext()) {
                val pidStr = keys.next()
                val pid = pidStr.toLongOrNull() ?: continue
                when (val v = obj.get(pidStr)) {
                    is Boolean -> {
                        XposedHelpers.callMethod(table, "updateOverrideForBool", pid, v)
                        applied++
                    }
                    is Int -> {
                        XposedHelpers.callMethod(table, "updateOverrideForInt", pid, v.toLong())
                        applied++
                    }
                    is Long -> {
                        XposedHelpers.callMethod(table, "updateOverrideForInt", pid, v)
                        applied++
                    }
                    is Double -> {
                        XposedHelpers.callMethod(table, "updateOverrideForDouble", pid, v)
                        applied++
                    }
                    is String -> {
                        XposedHelpers.callMethod(table, "updateOverrideForString", pid, v)
                        applied++
                    }
                }
            }
            XposedBridge.log("[RexInsta][MobileConfig] Applied $applied Feature Lab overrides")
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][MobileConfig] Apply error: ${t.message}")
        }
    }
}
