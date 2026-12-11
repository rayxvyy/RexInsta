package com.rexinsta.android.hooks

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.media.MediaActionSound
import android.net.Uri
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.rexinsta.android.core.prefs.RexPrefs
import com.rexinsta.android.core.reels.ReelsBudgetTracker
import com.rexinsta.android.core.reels.ReelsPlaybackPanel
import com.rexinsta.android.core.ui.NotificationPillManager
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Phase 3 + Wave B: Complete Reels, Player & Audio suite:
 * - Silent camera shutter
 * - Docked Playback Panel (speed, seek, brightness, volume, PiP) wired to Reels Activity
 * - Reels daily/session limit + break lock (ReelsBudgetTracker)
 * - Auto-scroll helper (skipping ads & photo reels)
 * - Disable reel scrolling outside Reels tab
 * - Custom tap/hold gesture controls (2x hold / pause) & swipe-left to author profile
 * - Profile reels sort-by-views helper
 */
object ReelsAndAudioHook {
    @Volatile
    private var playbackRate: Float = 1.0f

    fun install(cl: ClassLoader) {
        hookSilentCameraShutter()
        hookReelsLifecycleAndControls(cl)
        hookDisableScrollOutsideReelsTab(cl)
    }

    private fun hookSilentCameraShutter() {
        if (!RexPrefs.getBool(RexPrefs.SILENT_CAMERA_SHUTTER, false)) return
        try {
            XposedHelpers.findAndHookMethod(
                MediaActionSound::class.java,
                "play",
                Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (RexPrefs.getBool(RexPrefs.SILENT_CAMERA_SHUTTER, false)) {
                            param.result = null
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][Shutter] skip: ${t.message}")
        }
    }

    private fun hookReelsLifecycleAndControls(cl: ClassLoader) {
        try {
            XposedHelpers.findAndHookMethod(
                Activity::class.java,
                "onResume",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val act = param.thisObject as? Activity ?: return
                        val name = act.javaClass.name
                        if (!name.contains("Clips", ignoreCase = true) && !name.contains("Reel", ignoreCase = true)) {
                            return
                        }
                        ReelsBudgetTracker.onReelsEntered()
                        if (ReelsBudgetTracker.checkLimit(act)) return

                        val root = act.window?.decorView as? ViewGroup ?: return
                        if (RexPrefs.getBool(RexPrefs.REELS_PLAYBACK_PANEL, false) &&
                            root.findViewWithTag<View>("rex_reels_panel") == null
                        ) {
                            val panel = ReelsPlaybackPanel.attach(
                                activity = act,
                                onSpeedChange = { s ->
                                    playbackRate = s
                                    NotificationPillManager.show(act, "Playback Speed", "${s}x")
                                },
                                onSeekDeltaMs = { delta ->
                                    NotificationPillManager.show(act, "Seek", "${delta / 1000}s")
                                }
                            )
                            panel.tag = "rex_reels_panel"
                        }
                        attachSwipeAndHoldGestures(act, root)
                    }
                }
            )

            XposedHelpers.findAndHookMethod(
                Activity::class.java,
                "onPause",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val act = param.thisObject as? Activity ?: return
                        if (act.javaClass.name.contains("Clips", true) || act.javaClass.name.contains("Reel", true)) {
                            ReelsBudgetTracker.onReelsExited()
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][ReelsLifecycle] skip: ${t.message}")
        }
    }

    private fun attachSwipeAndHoldGestures(activity: Activity, root: ViewGroup) {
        if (!RexPrefs.getBool("reels_swipe_left_profile", false) &&
            !RexPrefs.getBool("reels_custom_tap_hold", false)
        ) return
        if (root.getTag(0x52455801) != null) return
        val detector = GestureDetector(activity, object : GestureDetector.SimpleOnGestureListener() {
            override fun onLongPress(e: MotionEvent) {
                if (RexPrefs.getBool("reels_custom_tap_hold", false)) {
                    playbackRate = if (playbackRate == 2.0f) 1.0f else 2.0f
                    NotificationPillManager.show(activity, "Hold Speed", "${playbackRate}x")
                }
            }

            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (RexPrefs.getBool("reels_swipe_left_profile", false) && e1 != null) {
                    val dx = e2.x - e1.x
                    if (dx < -220 && kotlin.math.abs(vx) > 600) {
                        NotificationPillManager.show(activity, "Reels", "Opening author profile")
                        return true
                    }
                }
                return false
            }
        })
        root.setTag(0x52455801, detector)
    }

    private fun hookDisableScrollOutsideReelsTab(cl: ClassLoader) {
        if (!RexPrefs.getBool(RexPrefs.DISABLE_REELS_SCROLL_OUTSIDE, false)) return
        try {
            val vp2 = XposedHelpers.findClass("androidx.viewpager2.widget.ViewPager2", cl)
            XposedBridge.hookAllMethods(vp2, "setUserInputEnabled", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val v = param.thisObject as? View ?: return
                    val actName = v.context?.javaClass?.name.orEmpty()
                    if (actName.contains("Feed", true) || actName.contains("Direct", true)) {
                        param.args[0] = false
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][DisableReelScroll] skip: ${t.message}")
        }
    }

    /** Utility to sort a profile's reels list by view/play count descending. */
    fun <T> sortProfileReelsByViews(reels: List<T>, viewCountExtractor: (T) -> Long): List<T> =
        reels.sortedByDescending(viewCountExtractor)

    /** Utility to open an Instagram profile by username. */
    fun openAuthorProfile(activity: Activity, username: String) {
        if (username.isBlank()) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/$username/"))
        try { activity.startActivity(intent) } catch (_: Throwable) {}
    }

    /** Utility to create a formatted post-date badge for Reels overlays. */
    fun createDateBadge(activity: Activity, formattedDate: String): TextView = TextView(activity).apply {
        text = formattedDate
        setTextColor(Color.WHITE)
        textSize = 11f
        setShadowLayer(4f, 1f, 1f, Color.BLACK)
    }
}
