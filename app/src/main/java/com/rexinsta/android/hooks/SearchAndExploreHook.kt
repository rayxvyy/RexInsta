package com.rexinsta.android.hooks

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import com.rexinsta.android.core.dex.DexAnchorResolver
import com.rexinsta.android.core.prefs.RexPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Wave A:
 * - Accounts first in search (reorders exact account results above keyword results)
 * - Hide people from search & suggestions (filters blocked usernames)
 * - Explore stat pills (overlays compact like/view count pills on Explore grid tiles)
 */
object SearchAndExploreHook {

    fun install(cl: ClassLoader) {
        hookSearchResults(cl)
        hookExploreStatPills()
    }

    private fun hookSearchResults(cl: ClassLoader) {
        val accountsFirst = RexPrefs.getBool(RexPrefs.ACCOUNTS_FIRST_SEARCH, false)
        val hiddenPeople = parseCsv(RexPrefs.getString("hide_people_search", ""))
        if (!accountsFirst && hiddenPeople.isEmpty()) return

        val anchor = DexAnchorResolver.get("search_results_adapter") ?: return
        try {
            val cls = XposedHelpers.findClass(anchor.className, cl)
            XposedBridge.hookAllMethods(cls, anchor.methodName, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val list = param.result as? MutableList<Any?> ?: return
                    if (hiddenPeople.isNotEmpty()) {
                        val iter = list.iterator()
                        while (iter.hasNext()) {
                            val item = iter.next()?.toString()?.lowercase() ?: continue
                            if (hiddenPeople.any { p -> item.contains(p) }) {
                                iter.remove()
                            }
                        }
                    }
                    if (accountsFirst && list.size > 1) {
                        val accounts = list.filter { it != null && isAccountResult(it) }
                        val others = list.filter { it == null || !isAccountResult(it) }
                        list.clear()
                        list.addAll(accounts)
                        list.addAll(others)
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][Search] skip: ${t.message}")
        }
    }

    private fun hookExploreStatPills() {
        if (!RexPrefs.getBool("explore_stat_pills", false)) return
        try {
            XposedHelpers.findAndHookMethod(
                View::class.java,
                "onAttachedToWindow",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val v = param.thisObject as? ViewGroup ?: return
                        if (!v.javaClass.name.contains("Explore", ignoreCase = true)) return
                        if (v.findViewWithTag<View>("rex_stat_pill") != null) return
                        val desc = v.contentDescription?.toString().orEmpty()
                        if (desc.isBlank()) return
                        val pill = TextView(v.context).apply {
                            tag = "rex_stat_pill"
                            text = desc.take(18)
                            setTextColor(Color.WHITE)
                            textSize = 10f
                            setPadding(12, 4, 12, 4)
                            background = GradientDrawable().apply {
                                setColor(Color.argb(175, 10, 10, 14))
                                cornerRadius = 24f
                            }
                        }
                        if (v is FrameLayout) {
                            v.addView(
                                pill,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.WRAP_CONTENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT,
                                    Gravity.BOTTOM or Gravity.START
                                ).apply { setMargins(8, 0, 0, 8) }
                            )
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][ExplorePills] skip: ${t.message}")
        }
    }

    private fun isAccountResult(item: Any): Boolean {
        val name = item.javaClass.simpleName
        return name.contains("User", ignoreCase = true) || name.contains("Account", ignoreCase = true)
    }

    private fun parseCsv(raw: String): Set<String> =
        raw.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
}
