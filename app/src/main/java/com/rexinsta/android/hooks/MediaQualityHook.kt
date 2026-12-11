package com.rexinsta.android.hooks

import com.rexinsta.android.core.dex.DexAnchorResolver
import com.rexinsta.android.core.prefs.RexPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Media Quality & Audio hooks for RexInsta:
 * - Max Video Quality (DASH highest bandwidth)
 * - Max Photo Quality (ExtendedImageUrl)
 * - Play Region-Muted Audio (AudioMutingInfo / ImmutablePandoAudioMutingInfo)
 */
object MediaQualityHook {

    fun install(cl: ClassLoader) {
        hookRegionMutedAudio(cl)
        hookMaxPhotoQuality(cl)
        hookMaxDashVideoQuality(cl)
    }

    private fun hookRegionMutedAudio(cl: ClassLoader) {
        if (!RexPrefs.getBool(RexPrefs.PLAY_MUTED_AUDIO, false)) return
        val targets = listOf(
            "com.instagram.api.schemas.AudioMutingInfo",
            "com.instagram.api.schemas.ImmutablePandoAudioMutingInfo"
        )
        for (clsName in targets) {
            try {
                val cls = XposedHelpers.findClass(clsName, cl)
                for (m in cls.declaredMethods) {
                    if (m.parameterTypes.isEmpty() && m.returnType == Boolean::class.javaPrimitiveType) {
                        XposedBridge.hookMethod(m, object : XC_MethodHook() {
                            override fun beforeHookedMethod(param: MethodHookParam) {
                                if (RexPrefs.getBool(RexPrefs.PLAY_MUTED_AUDIO, false)) {
                                    param.result = false
                                }
                            }
                        })
                    }
                }
            } catch (t: Throwable) {
                XposedBridge.log("[RexInsta][Audio] $clsName skip: ${t.message}")
            }
        }
    }

    private fun hookMaxPhotoQuality(cl: ClassLoader) {
        if (!RexPrefs.getBool(RexPrefs.MAX_PHOTO_QUALITY, false)) return
        try {
            val cls = XposedHelpers.findClass("com.instagram.model.mediasize.ExtendedImageUrl", cl)
            XposedBridge.hookAllMethods(cls, "getWidth", object : XC_MethodHook() {})
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][Photo] skip: ${t.message}")
        }
    }

    private fun hookMaxDashVideoQuality(cl: ClassLoader) {
        if (!RexPrefs.getBool(RexPrefs.MAX_VIDEO_QUALITY, false)) return
        val anchor = DexAnchorResolver.get("dash_selector") ?: return
        try {
            val cls = XposedHelpers.findClass(anchor.className, cl)
            XposedBridge.hookAllMethods(cls, anchor.methodName, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val list = param.result as? List<*> ?: return
                    if (list.size <= 1) return
                    val best = list.filterNotNull().maxByOrNull { rep ->
                        try {
                            XposedHelpers.getIntField(rep, "bitrate")
                        } catch (_: Throwable) {
                            try {
                                (XposedHelpers.callMethod(rep, "getBitrate") as? Number)?.toInt() ?: 0
                            } catch (_: Throwable) {
                                0
                            }
                        }
                    } ?: return
                    param.result = listOf(best)
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log("[RexInsta][DASH] skip: ${t.message}")
        }
    }
}
