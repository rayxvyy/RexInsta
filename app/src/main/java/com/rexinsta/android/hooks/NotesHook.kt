package com.rexinsta.android.hooks

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.TextView
import com.rexinsta.android.core.prefs.RexPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Wave A: Notes tray hide & custom note bubble themes.
 */
object NotesHook {

    fun install(cl: ClassLoader) {
        val hideTray = RexPrefs.getBool(RexPrefs.HIDE_NOTES_TRAY, false)
        val customTheme = RexPrefs.getBool("custom_note_theme_enabled", false)
        if (!hideTray && !customTheme) return

        try {
            XposedHelpers.findAndHookMethod(
                View::class.java,
                "onAttachedToWindow",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val v = param.thisObject as? View ?: return
                        val clsName = v.javaClass.name
                        if (hideTray && (clsName.contains("NotesTray", ignoreCase = true) ||
                                clsName.contains("FriendMap", ignoreCase = true))
                        ) {
                            v.visibility = View.GONE
                            return
                        }
                        if (customTheme && clsName.contains("NoteBubble", ignoreCase = true)) {
                            val bgHex = RexPrefs.getString("note_theme_bg", "#1E1B2E")
                            val fgHex = RexPrefs.getString("note_theme_fg", "#FFFFFF")
                            try {
                                v.background = GradientDrawable().apply {
                                    setColor(Color.parseColor(bgHex))
                                    cornerRadius = 36f
                                }
                                if (v is TextView) v.setTextColor(Color.parseColor(fgHex))
                            } catch (_: Throwable) {
                            }
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][Notes] skip: ${t.message}")
        }
    }
}
