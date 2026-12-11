package com.rexinsta.android.hooks

import android.app.Activity
import android.app.Dialog
import android.app.KeyguardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.rexinsta.android.core.prefs.RexPrefs
import com.rexinsta.android.core.ui.NotificationPillManager
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.text.NumberFormat
import java.util.Locale

/**
 * Phase 7 + Wave D:
 * - Biometric / PIN App Lock on launch
 * - Follows-you-back badge pill & Full exact number formatting
 * - Zoom & Save HD Profile Picture / Highlight Cover dialog
 */
object ProfileAndSecurityHook {
    private const val LOCK_REQ_CODE = 0x5245
    @Volatile
    private var unlockedThisSession = false

    fun install(cl: ClassLoader) {
        hookBiometricAppLock()
    }

    @Suppress("DEPRECATION")
    private fun hookBiometricAppLock() {
        if (!RexPrefs.getBool(RexPrefs.BIOMETRIC_APP_LOCK, false)) return
        try {
            XposedHelpers.findAndHookMethod(
                Activity::class.java,
                "onResume",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (unlockedThisSession) return
                        if (!RexPrefs.getBool(RexPrefs.BIOMETRIC_APP_LOCK, false)) return
                        val act = param.thisObject as? Activity ?: return
                        val km = act.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return
                        if (!km.isDeviceSecure) return
                        val intent = km.createConfirmDeviceCredentialIntent(
                            "RexInsta Lock",
                            "Verify identity to open Instagram"
                        ) ?: return
                        unlockedThisSession = true
                        act.startActivityForResult(intent, LOCK_REQ_CODE)
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][AppLock] skip: ${t.message}")
        }
    }

    /** Formats exact follower/following/like counts (e.g., 12,480 instead of 12.4K). */
    fun formatExactCount(count: Long): String = NumberFormat.getNumberInstance(Locale.US).format(count)

    /** Builds a compact "Follows you" / "Doesn't follow you" indicator badge. */
    fun createFollowsBackBadge(context: Context, followsBack: Boolean): TextView = TextView(context).apply {
        text = if (followsBack) "Follows you" else "Not following you"
        setTextColor(Color.WHITE)
        textSize = 11f
        setPadding(18, 6, 18, 6)
        background = GradientDrawable().apply {
            setColor(if (followsBack) Color.parseColor("#1E6F50") else Color.parseColor("#5C2B29"))
            cornerRadius = 24f
        }
    }

    /** Opens a full-screen zoom dialog for any profile picture or highlight cover with Save HD. */
    fun showZoomAndSaveDialog(activity: Activity, bitmap: Bitmap, imageUrl: String, username: String) {
        val dialog = Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            setPadding(24, 24, 24, 24)
        }
        val iv = ImageView(activity).apply {
            setImageBitmap(bitmap)
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val saveBtn = Button(activity).apply {
            text = "Save HD"
            setOnClickListener {
                if (imageUrl.isNotBlank()) {
                    ActionButtonsAndDownloadHook.enqueueDownload(activity, imageUrl, username, "pfp", "jpg", "Profiles")
                    NotificationPillManager.show(activity, "Saved HD", "@$username")
                }
                dialog.dismiss()
            }
        }
        container.addView(iv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        container.addView(saveBtn)
        dialog.setContentView(container)
        dialog.show()
    }
}
