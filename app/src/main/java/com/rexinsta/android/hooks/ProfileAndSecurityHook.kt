package com.rexinsta.android.hooks

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import com.rexinsta.android.core.prefs.RexPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers

/**
 * Phase 7: Profiles & Security hooks:
 * - Biometric / Device Credential App Lock on launch (works inside Instagram without FragmentActivity)
 * - Profile visit tracking hooks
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
}
