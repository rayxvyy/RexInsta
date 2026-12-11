package com.rexinsta.android.core.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import com.rexinsta.android.core.prefs.RexPrefs
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Floating customizable Notification Pill with in-memory history (up to 500 entries).
 */
object NotificationPillManager {
    data class PillEvent(val timestampMs: Long, val title: String, val message: String)

    private const val MAX_HISTORY = 500
    private val mainHandler = Handler(Looper.getMainLooper())
    val history = CopyOnWriteArrayList<PillEvent>()

    fun show(activity: Activity?, title: String, message: String, durationMs: Long = 2600L) {
        history.add(0, PillEvent(System.currentTimeMillis(), title, message))
        while (history.size > MAX_HISTORY) {
            history.removeAt(history.lastIndex)
        }
        if (activity == null || activity.isFinishing) return
        if (!RexPrefs.getBool(RexPrefs.NOTIFICATION_PILL_ENABLED, true)) return

        mainHandler.post {
            val root = activity.window?.decorView as? ViewGroup ?: return@post
            val pill = TextView(activity).apply {
                text = "$title · $message"
                setTextColor(Color.WHITE)
                textSize = 13f
                setPadding(40, 22, 40, 22)
                background = GradientDrawable().apply {
                    setColor(Color.argb(235, 22, 22, 26))
                    cornerRadius = 64f
                    setStroke(2, Color.argb(90, 255, 255, 255))
                }
                elevation = 16f
                alpha = 0f
            }
            val lp = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                topMargin = 120
            }
            root.addView(pill, lp)
            pill.animate().alpha(1f).translationY(12f).setDuration(180L).start()
            mainHandler.postDelayed({
                pill.animate().alpha(0f).translationY(-12f).setDuration(180L).withEndAction {
                    root.removeView(pill)
                }.start()
            }, durationMs)
        }
    }
}
