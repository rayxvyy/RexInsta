package com.rexinsta.android.hooks

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.View
import android.widget.TextView
import com.rexinsta.android.core.prefs.RexPrefs
import com.rexinsta.android.core.ui.NotificationPillManager
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Phase 2: General & Declutter hooks:
 * - Long-press to copy captions, comments, and profile bios on IgTextView
 * - Hide Meta AI / Muse / Surveys / Upsell overlays
 * - Hide Notes tray when enabled
 */
object GeneralAndDeclutterHook {

    fun install(cl: ClassLoader) {
        hookCopyableText(cl)
        hookUpsellAndMetaAiViews(cl)
    }

    private fun hookCopyableText(cl: ClassLoader) {
        if (!RexPrefs.getBool("copy_text_long_press", true)) return
        try {
            val igTextView = XposedHelpers.findClass("com.instagram.common.ui.base.IgTextView", cl)
            XposedBridge.hookAllConstructors(igTextView, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val tv = param.thisObject as? TextView ?: return
                    if (!tv.isLongClickable) {
                        tv.setOnLongClickListener { view ->
                            val text = (view as? TextView)?.text?.toString().orEmpty()
                            if (text.length >= 6) {
                                val cm = view.context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("RexInsta Copy", text))
                                NotificationPillManager.show(view.context as? android.app.Activity, "Copied", text.take(40))
                                true
                            } else false
                        }
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][CopyText] skip: ${t.message}")
        }
    }

    private fun hookUpsellAndMetaAiViews(cl: ClassLoader) {
        if (!RexPrefs.getBool(RexPrefs.HIDE_SURVEYS_UPSELLS, false) &&
            !RexPrefs.getBool(RexPrefs.HIDE_META_AI, false)
        ) return
        try {
            XposedHelpers.findAndHookMethod(
                View::class.java,
                "onAttachedToWindow",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val v = param.thisObject as? View ?: return
                        val name = v.javaClass.name
                        if (RexPrefs.getBool(RexPrefs.HIDE_META_AI, false) &&
                            (name.contains("GenAI", ignoreCase = true) || name.contains("MetaAI", ignoreCase = true))
                        ) {
                            v.visibility = View.GONE
                        }
                        if (RexPrefs.getBool(RexPrefs.HIDE_SURVEYS_UPSELLS, false) &&
                            (name.contains("Survey", ignoreCase = true) || name.contains("UpsellOverlay", ignoreCase = true))
                        ) {
                            v.visibility = View.GONE
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][Declutter] skip: ${t.message}")
        }
    }
}
