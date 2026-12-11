package com.rexinsta.android.hooks

import android.content.Context
import android.graphics.Typeface
import android.widget.TextView
import com.rexinsta.android.core.dex.DexAnchorResolver
import com.rexinsta.android.core.prefs.RexPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.io.File

/**
 * Custom Fonts (IgTextView), Keep-My-Place, and Unlimited Accounts for RexInsta.
 */
object LookAndFeelHook {
    @Volatile
    private var cachedTypeface: Typeface? = null

    fun install(cl: ClassLoader, context: Context) {
        hookCustomFont(cl)
        hookKeepMyPlace(cl)
        hookUnlimitedAccounts(cl)
    }

    private fun hookCustomFont(cl: ClassLoader) {
        val fontPath = RexPrefs.getString(RexPrefs.CUSTOM_FONT_PATH)
        if (fontPath.isBlank()) return
        val fontFile = File(fontPath)
        if (!fontFile.exists()) return
        cachedTypeface = try {
            Typeface.createFromFile(fontFile)
        } catch (_: Throwable) {
            null
        } ?: return

        try {
            val igTextView = XposedHelpers.findClass("com.instagram.common.ui.base.IgTextView", cl)
            XposedBridge.hookAllConstructors(igTextView, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val tv = param.thisObject as? TextView ?: return
                    cachedTypeface?.let { tv.typeface = it }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][Font] skip: ${t.message}")
        }
    }

    private fun hookKeepMyPlace(cl: ClassLoader) {
        if (!RexPrefs.getBool(RexPrefs.KEEP_MY_PLACE, false)) return
        val anchor = DexAnchorResolver.get("hot_start_refresh") ?: return
        try {
            val cls = XposedHelpers.findClass(anchor.className, cl)
            XposedBridge.hookAllMethods(cls, anchor.methodName, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (RexPrefs.getBool(RexPrefs.KEEP_MY_PLACE, false)) {
                        param.result = null
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][KeepMyPlace] skip: ${t.message}")
        }
    }

    private fun hookUnlimitedAccounts(cl: ClassLoader) {
        if (!RexPrefs.getBool(RexPrefs.UNLIMITED_ACCOUNTS, false)) return
        val anchor = DexAnchorResolver.get("multi_account_limit") ?: return
        try {
            val cls = XposedHelpers.findClass(anchor.className, cl)
            XposedBridge.hookAllMethods(cls, anchor.methodName, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (RexPrefs.getBool(RexPrefs.UNLIMITED_ACCOUNTS, false)) {
                        param.result = false
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][Accounts] skip: ${t.message}")
        }
    }
}
