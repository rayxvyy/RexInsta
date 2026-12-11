package com.rexinsta.android.core.theme

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import com.rexinsta.android.core.prefs.RexPrefs
import org.json.JSONObject

/**
 * Whole-app & per-tab Theme Preset engine:
 * OLED pure black, vertical gradients, accent color, font path, and shareable JSON presets.
 */
object ThemePresetManager {
    data class ThemePreset(
        val name: String,
        val oledBlack: Boolean = true,
        val gradientStart: Int = Color.BLACK,
        val gradientEnd: Int = Color.parseColor("#121218"),
        val accentColor: Int = Color.parseColor("#BB86FC"),
        val fontPath: String = ""
    )

    private const val KEY_ACTIVE_PRESET = "rex_active_theme_preset"

    fun builtInPresets(): List<ThemePreset> = listOf(
        ThemePreset("OLED Pitch Black", oledBlack = true, Color.BLACK, Color.BLACK, Color.parseColor("#BB86FC")),
        ThemePreset("Midnight Violet", oledBlack = false, Color.parseColor("#0D0A1A"), Color.parseColor("#1B1235"), Color.parseColor("#C792EA")),
        ThemePreset("Deep Ocean", oledBlack = false, Color.parseColor("#07131E"), Color.parseColor("#0F283D"), Color.parseColor("#4FC3F7")),
        ThemePreset("Emerald Night", oledBlack = false, Color.parseColor("#071711"), Color.parseColor("#0F2C22"), Color.parseColor("#69F0AE"))
    )

    fun saveActivePreset(context: Context, preset: ThemePreset) {
        val json = JSONObject().apply {
            put("name", preset.name)
            put("oledBlack", preset.oledBlack)
            put("gradientStart", preset.gradientStart)
            put("gradientEnd", preset.gradientEnd)
            put("accentColor", preset.accentColor)
            put("fontPath", preset.fontPath)
        }.toString()
        RexPrefs.modulePrefs(context).edit()
            .putString(KEY_ACTIVE_PRESET, json)
            .putBoolean(RexPrefs.OLED_DARK_THEME, preset.oledBlack)
            .apply()
    }

    fun getActivePreset(): ThemePreset {
        val raw = RexPrefs.getString(KEY_ACTIVE_PRESET, "")
        if (raw.isBlank()) return builtInPresets().first()
        return try {
            val o = JSONObject(raw)
            ThemePreset(
                name = o.optString("name", "Custom"),
                oledBlack = o.optBoolean("oledBlack", true),
                gradientStart = o.optInt("gradientStart", Color.BLACK),
                gradientEnd = o.optInt("gradientEnd", Color.BLACK),
                accentColor = o.optInt("accentColor", Color.parseColor("#BB86FC")),
                fontPath = o.optString("fontPath")
            )
        } catch (_: Throwable) {
            builtInPresets().first()
        }
    }

    fun createBackgroundDrawable(preset: ThemePreset): GradientDrawable {
        return if (preset.oledBlack) {
            GradientDrawable().apply { setColor(Color.BLACK) }
        } else {
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(preset.gradientStart, preset.gradientEnd)
            )
        }
    }
}
