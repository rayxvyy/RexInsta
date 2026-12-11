package com.rexinsta.android.core.theme

import android.content.Context
import com.rexinsta.android.core.prefs.RexPrefs
import java.io.File
import java.net.URL

/**
 * Downloads custom .ttf fonts from Fontsource (jsDelivr CDN) for RexInsta's IgTextView hook.
 */
object FontsourceClient {
    val POPULAR_FONTS = listOf(
        "inter" to "Inter",
        "poppins" to "Poppins",
        "montserrat" to "Montserrat",
        "space-grotesk" to "Space Grotesk",
        "jetbrains-mono" to "JetBrains Mono",
        "plus-jakarta-sans" to "Plus Jakarta Sans"
    )

    fun downloadAndActivate(context: Context, fontSlug: String, weight: Int = 400): File? {
        return try {
            val dir = File(context.filesDir, "rex_fonts").apply { mkdirs() }
            val out = File(dir, "$fontSlug-$weight.ttf")
            val url = "https://cdn.jsdelivr.net/fontsource/fonts/$fontSlug@latest/latin-$weight-normal.ttf"
            URL(url).openStream().use { inp -> out.outputStream().use { inp.copyTo(it) } }
            RexPrefs.modulePrefs(context).edit().putString(RexPrefs.CUSTOM_FONT_PATH, out.absolutePath).apply()
            out
        } catch (_: Throwable) {
            null
        }
    }
}
