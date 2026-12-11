package com.rexinsta.android.core.reels

import android.app.Activity
import android.app.AlertDialog
import com.rexinsta.android.core.prefs.RexPrefs
import com.rexinsta.android.core.ui.NotificationPillManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tracks daily Reels watch time with break reminders and strict lock mode.
 */
object ReelsBudgetTracker {
    private var lastDayKey: String = today()
    private var watchedSecondsToday: Long = 0L
    private var sessionStartMs: Long = 0L

    fun onReelsEntered() {
        val t = today()
        if (t != lastDayKey) {
            lastDayKey = t
            watchedSecondsToday = 0L
        }
        sessionStartMs = System.currentTimeMillis()
    }

    fun onReelsExited() {
        if (sessionStartMs > 0L) {
            watchedSecondsToday += (System.currentTimeMillis() - sessionStartMs) / 1000L
            sessionStartMs = 0L
        }
    }

    fun checkLimit(activity: Activity?): Boolean {
        val limitMin = RexPrefs.getInt(RexPrefs.REELS_DAILY_LIMIT_MINUTES, 0)
        if (limitMin <= 0) return false
        val elapsedSec = watchedSecondsToday + if (sessionStartMs > 0L) {
            (System.currentTimeMillis() - sessionStartMs) / 1000L
        } else 0L
        if (elapsedSec >= limitMin * 60L) {
            if (activity != null && !activity.isFinishing) {
                AlertDialog.Builder(activity)
                    .setTitle("Reels Daily Limit Reached")
                    .setMessage("You've reached your $limitMin min Reels budget for today.")
                    .setPositiveButton("Take a Break") { d, _ ->
                        d.dismiss()
                        activity.onBackPressedDispatcher.onBackPressed()
                    }
                    .setCancelable(false)
                    .show()
            } else {
                NotificationPillManager.show(activity, "Reels Limit", "$limitMin min budget reached")
            }
            return true
        }
        return false
    }

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
