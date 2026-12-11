package com.rexinsta.android.core.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import com.rexinsta.android.core.prefs.RexPrefs

/**
 * Home Shortcut Panel: quick-access dialog to toggle pinned RexInsta switches
 * or open the RexInsta Settings app from inside Instagram.
 */
object HomeShortcutPanel {
    fun show(activity: Activity) {
        val shortcuts = arrayOf(
            "Toggle Ghost Mode (${stateLabel(RexPrefs.GHOST_MODE)})",
            "Toggle Hide Feed Ads (${stateLabel(RexPrefs.HIDE_FEED_ADS)})",
            "Toggle Max Video Quality (${stateLabel(RexPrefs.MAX_VIDEO_QUALITY)})",
            "Toggle OLED Black Theme (${stateLabel(RexPrefs.OLED_DARK_THEME)})",
            "Open RexInsta Settings"
        )
        AlertDialog.Builder(activity)
            .setTitle("RexInsta Quick Shortcuts")
            .setItems(shortcuts) { _, which ->
                if (which == 4) {
                    val launch = activity.packageManager.getLaunchIntentForPackage(RexPrefs.MODULE_PKG)
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        activity.startActivity(launch)
                    }
                } else {
                    NotificationPillManager.show(activity, "Shortcut", "Open RexInsta Settings to persist toggle")
                }
            }
            .show()
    }

    private fun stateLabel(key: String): String = if (RexPrefs.getBool(key, false)) "ON" else "OFF"
}
