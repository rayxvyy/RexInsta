package com.rexinsta.android

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import com.rexinsta.android.core.dex.DexAnchorResolver
import com.rexinsta.android.core.prefs.RexPrefs
import com.rexinsta.android.hooks.ActionButtonsAndDownloadHook
import com.rexinsta.android.hooks.AnalyticsBlockHook
import com.rexinsta.android.hooks.DeveloperOptionsHook
import com.rexinsta.android.hooks.FeedAndAdsHook
import com.rexinsta.android.hooks.GeneralAndDeclutterHook
import com.rexinsta.android.hooks.LookAndFeelHook
import com.rexinsta.android.hooks.MediaQualityHook
import com.rexinsta.android.hooks.MobileConfigHook
import com.rexinsta.android.hooks.NotesHook
import com.rexinsta.android.hooks.ProfileAndSecurityHook
import com.rexinsta.android.hooks.ReelsAndAudioHook
import com.rexinsta.android.hooks.SearchAndExploreHook
import com.rexinsta.android.hooks.StoriesAndMessagesHook
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

/**
 * RexInsta main Xposed / LSPosed / LSPatch entry point — wires all 11 modular hook suites.
 */
class RexInstaEntry : IXposedHookLoadPackage {
    companion object {
        const val TARGET_PACKAGE = "com.instagram.android"
    }

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != TARGET_PACKAGE) return

        RexPrefs.initInHook()
        if (RexPrefs.getBool(RexPrefs.SAFE_MODE_ONCE, false)) {
            XposedBridge.log("[RexInsta] Safe-mode launch active — skipping all hooks")
            return
        }

        XposedBridge.log("[RexInsta] Initializing inside ${lpparam.packageName}")

        XposedHelpers.findAndHookMethod(
            Application::class.java,
            "attach",
            Context::class.java,
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val ctx = param.args[0] as? Context ?: return
                    val cl = lpparam.classLoader

                    RexPrefs.initInHook(ctx)

                    val versionCode = try {
                        ctx.packageManager.getPackageInfo(TARGET_PACKAGE, 0).longVersionCode
                    } catch (_: PackageManager.NameNotFoundException) {
                        0L
                    }

                    DexAnchorResolver.init(ctx, lpparam.appInfo.sourceDir, versionCode)

                    // Register all 13 RexInsta hook modules
                    MobileConfigHook.install(cl, ctx)
                    DeveloperOptionsHook.install(cl)
                    AnalyticsBlockHook.install(cl)
                    GeneralAndDeclutterHook.install(cl)
                    SearchAndExploreHook.install(cl)
                    NotesHook.install(cl)
                    MediaQualityHook.install(cl)
                    FeedAndAdsHook.install(cl)
                    ReelsAndAudioHook.install(cl)
                    StoriesAndMessagesHook.install(cl)
                    LookAndFeelHook.install(cl, ctx)
                    ActionButtonsAndDownloadHook.install(cl, ctx)
                    ProfileAndSecurityHook.install(cl)

                    XposedBridge.log("[RexInsta] All 11 hook modules active on IG versionCode=$versionCode")
                }
            }
        )
    }
}
