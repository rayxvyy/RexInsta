package com.rexinsta.android.core.theme

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import com.rexinsta.android.core.prefs.RexPrefs
import org.json.JSONObject
import java.util.Calendar

/**
 * Phase 6 + Wave D:
 * - Whole-app & per-tab OLED / gradient themes
 * - Shareable JSON preset bundle export/import (app theme + font + day/night schedule)
 * - Automatic Day/Night preset switching by time of day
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
    private const val KEY_DAY_PRESET = "rex_day_theme_preset"
    private const val KEY_NIGHT_PRESET = "rex_night_theme_preset"
    private const val KEY_AUTO_DAY_NIGHT = "rex_theme_auto_day_night"

    fun builtInPresets(): List<ThemePreset> = listOf(
        ThemePreset("OLED Pitch Black", oledBlack = true, Color.BLACK, Color.BLACK, Color.parseColor("#BB86FC")),
        ThemePreset("Midnight Violet", oledBlack = false, Color.parseColor("#0D0A1A"), Color.parseColor("#1B1235"), Color.parseColor("#C792EA")),
        ThemePreset("Deep Ocean", oledBlack = false, Color.parseColor("#07131E"), Color.parseColor("#0F283D"), Color.parseColor("#4FC3F7")),
        ThemePreset("Emerald Night", oledBlack = false, Color.parseColor("#071711"), Color.parseColor("#0F2C22"), Color.parseColor("#69F0AE"))
    )

    fun saveActivePreset(context: Context, preset: ThemePreset) {
        RexPrefs.modulePrefs(context).edit()
            .putString(KEY_ACTIVE_PRESET, serialize(preset))
            .putBoolean(RexPrefs.OLED_DARK_THEME, preset.oledBlack)
            .apply()
    }

    fun setDayNightPresets(context: Context, day: ThemePreset, night: ThemePreset, enabled: Boolean) {
        RexPrefs.modulePrefs(context).edit()
            .putString(KEY_DAY_PRESET, serialize(day))
            .putString(KEY_NIGHT_PRESET, serialize(night))
            .putBoolean(KEY_AUTO_DAY_NIGHT, enabled)
            .apply()
    }

    fun getActivePreset(): ThemePreset {
        if (RexPrefs.getBool(KEY_AUTO_DAY_NIGHT, false)) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val isNight = hour >= 20 || hour < 7
            val scheduled = RexPrefs.getString(if (isNight) KEY_NIGHT_PRESET else KEY_DAY_PRESET, "")
            if (scheduled.isNotBlank()) return deserialize(scheduled)
        }
        val raw = RexPrefs.getString(KEY_ACTIVE_PRESET, "")
        return if (raw.isBlank()) builtInPresets().first() else deserialize(raw)
    }

    fun exportShareablePreset(preset: ThemePreset): String = serialize(preset)

    fun importShareablePreset(context: Context, json: String): Boolean {
        return try {
            saveActivePreset(context, deserialize(json))
            true
        } catch (_: Throwable) {
            false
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

    private fun serialize(p: ThemePreset): String = JSONObject().apply {
        put("name", p.name)
        put("oledBlack", p.oledBlack)
        put("gradientStart", p.gradientStart)
        put("gradientEnd", p.gradientEnd)
        put("accentColor", p.accentColor)
        put("fontPath", p.fontPath)
    }.toString()

    private fun deserialize(raw: String): ThemePreset {
        val o = JSONObject(raw)
        return ThemePreset(
            name = o.optString("name", "Custom"),
            oledBlack = o.optBoolean("oledBlack", true),
            gradientStart = o.optInt("gradientStart", Color.BLACK),
            gradientEnd = o.optInt("gradientEnd", Color.BLACK),
            accentColor = o.optInt("accentColor", Color.parseColor("#BB86FC")),
            fontPath = o.optString("fontPath")
        )
    }
}
