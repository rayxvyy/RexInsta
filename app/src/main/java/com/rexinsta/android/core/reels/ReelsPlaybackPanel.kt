package com.rexinsta.android.core.reels

import android.app.Activity
import android.app.PictureInPictureParams
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.util.Rational
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Docked bottom playback control panel for Reels:
 * Speed cycle (0.5x / 1x / 1.5x / 2x), Seek (-10s / +10s), Brightness, Volume, and PiP.
 */
object ReelsPlaybackPanel {
    private val SPEEDS = floatArrayOf(0.5f, 1.0f, 1.5f, 2.0f)
    private var speedIndex = 1

    fun attach(
        activity: Activity,
        onSpeedChange: (Float) -> Unit,
        onSeekDeltaMs: (Long) -> Unit
    ): LinearLayout {
        val bar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(24, 14, 24, 14)
            background = GradientDrawable().apply {
                setColor(Color.argb(215, 16, 16, 20))
                cornerRadius = 48f
                setStroke(1, Color.argb(70, 255, 255, 255))
            }
            elevation = 14f
        }

        fun chip(label: String, onClick: (TextView) -> Unit): TextView = TextView(activity).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 12f
            setPadding(22, 10, 22, 10)
            setOnClickListener { onClick(this) }
        }

        bar.addView(chip("-10s") { onSeekDeltaMs(-10_000L) })
        bar.addView(chip("1.0x") { tv ->
            speedIndex = (speedIndex + 1) % SPEEDS.size
            val s = SPEEDS[speedIndex]
            tv.text = "${s}x"
            onSpeedChange(s)
        })
        bar.addView(chip("+10s") { onSeekDeltaMs(10_000L) })
        bar.addView(chip("☀") {
            val lp = activity.window.attributes
            lp.screenBrightness = if (lp.screenBrightness < 0.7f) 0.9f else 0.35f
            activity.window.attributes = lp
        })
        bar.addView(chip("🔊") {
            val am = activity.getSystemService(Activity.AUDIO_SERVICE) as? AudioManager
            am?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
        })
        bar.addView(chip("PiP") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(9, 16))
                    .build()
                try {
                    activity.enterPictureInPictureMode(params)
                } catch (_: Throwable) {
                }
            }
        })

        val root = activity.window?.decorView as? ViewGroup
        val lp = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            bottomMargin = 190
        }
        root?.addView(bar, lp)
        return bar
    }
}
