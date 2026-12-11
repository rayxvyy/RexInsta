package com.rexinsta.android.hooks

import com.rexinsta.android.core.dex.DexAnchorResolver
import com.rexinsta.android.core.prefs.RexPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Unlocks Instagram's built-in Developer Options & Quick Experiments menu on Android
 * (accessible inside Instagram by long-pressing the Home tab or via Settings -> Internal).
 */
object DeveloperOptionsHook {

    fun install(cl: ClassLoader) {
        if (!RexPrefs.getBool("unlock_ig_dev_options", false)) return
        val anchor = DexAnchorResolver.get("ig_dev_options") ?: return
        try {
            val cls = XposedHelpers.findClass(anchor.className, cl)
            XposedBridge.hookAllMethods(cls, anchor.methodName, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (RexPrefs.getBool("unlock_ig_dev_options", false)) {
                        param.result = true
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][DevOptions] skip: ${t.message}")
        }
    }
}
