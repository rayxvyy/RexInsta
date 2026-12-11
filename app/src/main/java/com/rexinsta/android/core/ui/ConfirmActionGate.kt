package com.rexinsta.android.core.ui

import android.app.Activity
import android.app.AlertDialog
import android.os.Handler
import android.os.Looper
import com.rexinsta.android.core.prefs.RexPrefs

/**
 * Wraps any hooked tap (like, follow, repost, call) in either a confirmation alert
 * or a 3-second countdown undo timer before executing the original action.
 */
object ConfirmActionGate {
    private val mainHandler = Handler(Looper.getMainLooper())

    fun gate(
        activity: Activity?,
        prefKey: String,
        title: String,
        action: () -> Unit
    ) {
        if (!RexPrefs.getBool(prefKey, false) || activity == null || activity.isFinishing) {
            action()
            return
        }

        if (RexPrefs.getBool(RexPrefs.CONFIRM_USE_UNDO_TIMER, false)) {
            var cancelled = false
            val dialog = AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage("Performing in 3 seconds…")
                .setNegativeButton("Undo") { d, _ ->
                    cancelled = true
                    d.dismiss()
                }
                .create()
            dialog.show()
            mainHandler.postDelayed({
                if (!cancelled) {
                    if (dialog.isShowing) dialog.dismiss()
                    action()
                }
            }, 3000L)
        } else {
            AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage("Are you sure?")
                .setPositiveButton("Confirm") { _, _ -> action() }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }
}
