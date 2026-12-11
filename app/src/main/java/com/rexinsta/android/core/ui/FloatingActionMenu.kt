package com.rexinsta.android.core.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.Gravity
import android.widget.TextView
import com.rexinsta.android.core.prefs.RexPrefs
import com.rexinsta.android.hooks.ActionButtonsAndDownloadHook
import com.rexinsta.android.hooks.StoriesAndMessagesHook

/**
 * Customizable overlay action button (Solid / Blurred / Invisible) with tap & hold menu:
 * Download HD, Copy Clean Link, Open in External Player (VLC / MX Player), Share.
 */
object FloatingActionMenu {

    fun createButton(
        activity: Activity,
        mediaUrl: String,
        username: String,
        source: String,
        extension: String
    ): TextView {
        val style = RexPrefs.getString(RexPrefs.ACTION_BUTTON_STYLE, "solid")
        return TextView(activity).apply {
            text = if (style == "invisible") "" else "⬇"
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            textSize = 15f
            setPadding(24, 16, 24, 16)
            background = GradientDrawable().apply {
                cornerRadius = 48f
                when (style) {
                    "invisible" -> setColor(Color.TRANSPARENT)
                    "blurred" -> {
                        setColor(Color.argb(115, 30, 30, 36))
                        setStroke(1, Color.argb(95, 255, 255, 255))
                    }
                    else -> setColor(Color.argb(220, 24, 24, 30))
                }
            }
            setOnClickListener {
                ActionButtonsAndDownloadHook.enqueueDownload(activity, mediaUrl, username, source, extension)
                NotificationPillManager.show(activity, "Downloading", "$username ($source)")
            }
            setOnLongClickListener {
                showMenu(activity, mediaUrl, username, source, extension)
                true
            }
        }
    }

    private fun showMenu(
        activity: Activity,
        mediaUrl: String,
        username: String,
        source: String,
        extension: String
    ) {
        val actions = arrayOf(
            "Download HD",
            "Copy Clean Link",
            "Open in External Player (VLC / MX)",
            "Share Media URL"
        )
        AlertDialog.Builder(activity)
            .setTitle("RexInsta Actions · @$username")
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> {
                        ActionButtonsAndDownloadHook.enqueueDownload(activity, mediaUrl, username, source, extension)
                        NotificationPillManager.show(activity, "Downloading", "$username ($source)")
                    }
                    1 -> {
                        val clean = StoriesAndMessagesHook.cleanUrl(mediaUrl)
                        val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("RexInsta Link", clean))
                        NotificationPillManager.show(activity, "Copied Clean Link", clean.take(40))
                    }
                    2 -> {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(Uri.parse(mediaUrl), if (extension == "mp4") "video/*" else "image/*")
                        }
                        try { activity.startActivity(intent) } catch (_: Throwable) {}
                    }
                    3 -> {
                        val clean = StoriesAndMessagesHook.cleanUrl(mediaUrl)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, clean)
                        }
                        activity.startActivity(Intent.createChooser(intent, "Share via"))
                    }
                }
            }
            .show()
    }
}
