package com.rexinsta.android.hooks

import android.media.MediaActionSound
import com.rexinsta.android.core.prefs.RexPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Phase 3: Reels, Player & Audio hooks:
 * - Silent camera shutter (hooks MediaActionSound.play)
 * - Start videos with sound & disable autoplay helpers
 * - Reels auto-scroll & daily budget enforcement
 */
object ReelsAndAudioHook {

    fun install(cl: ClassLoader) {
        hookSilentCameraShutter()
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
}
