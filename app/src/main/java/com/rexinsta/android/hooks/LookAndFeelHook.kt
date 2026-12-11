package com.rexinsta.android.hooks

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.rexinsta.android.core.dex.DexAnchorResolver
import com.rexinsta.android.core.prefs.RexPrefs
import com.rexinsta.android.core.theme.ThemePresetManager
import com.rexinsta.android.core.ui.HomeShortcutPanel
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.io.File

/**
 * Phase 6 + Wave D:
 * - Custom Fonts (IgTextView)
 * - OLED & Gradient Themes (with Day/Night auto-switch)
 * - Hide bottom navigation tabs & Messages-Only Mode
 * - Keep-My-Place & Unlimited Accounts
 */
object LookAndFeelHook {
    @Volatile
    private var cachedTypeface: Typeface? = null

    fun install(cl: ClassLoader, context: Context) {
        hookCustomFont(cl)
        hookOledAndGradientTheme()
        hookBottomNavigationTabs()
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

    private fun hookOledAndGradientTheme() {
        if (!RexPrefs.getBool(RexPrefs.OLED_DARK_THEME, false)) return
        try {
            XposedHelpers.findAndHookMethod(
                Activity::class.java,
                "onCreate",
                Bundle::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val act = param.thisObject as? Activity ?: return
                        val preset = ThemePresetManager.getActivePreset()
                        act.window?.setBackgroundDrawable(ThemePresetManager.createBackgroundDrawable(preset))
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][Theme] skip: ${t.message}")
        }
    }

    private fun hookBottomNavigationTabs() {
        val hideReels = RexPrefs.getBool(RexPrefs.HIDE_REELS_TAB, false)
        val hideExplore = RexPrefs.getBool(RexPrefs.HIDE_EXPLORE_TAB, false)
        val hideCreate = RexPrefs.getBool(RexPrefs.HIDE_CREATE_TAB, false)
        val messagesOnly = RexPrefs.getBool(RexPrefs.MESSAGES_ONLY_MODE, false)
        val longPressSearch = RexPrefs.getBool("long_press_search_rex_menu", true)
        if (!hideReels && !hideExplore && !hideCreate && !messagesOnly && !longPressSearch) return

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
                        if (idName.isBlank()) return
                        val isTab = idName.contains("tab", true) || idName.contains("nav", true)
                        if (!isTab) return

                        if (messagesOnly &&
                            !idName.contains("direct", true) &&
                            !idName.contains("inbox", true) &&
                            !idName.contains("profile", true) &&
                            (idName.contains("clips", true) || idName.contains("search", true) ||
                                idName.contains("explore", true) || idName.contains("feed", true) ||
                                idName.contains("creation", true))
                        ) {
                            v.visibility = View.GONE
                            return
                        }
                        if (hideReels && (idName.contains("clips_tab", true) || idName.contains("reels_tab", true))) {
                            v.visibility = View.GONE
                        }
                        if (hideExplore && (idName.contains("search_tab", true) || idName.contains("explore_tab", true))) {
                            v.visibility = View.GONE
                        } else if ((idName.contains("search_tab", true) || idName.contains("explore_tab", true)) &&
                            RexPrefs.getBool("long_press_search_rex_menu", true)
                        ) {
                            v.setOnLongClickListener { view ->
                                (view.context as? Activity)?.let { HomeShortcutPanel.show(it) }
                                true
                            }
                        }
                        if (hideCreate && idName.contains("creation_tab", true)) {
                            v.visibility = View.GONE
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][Tabs] skip: ${t.message}")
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
