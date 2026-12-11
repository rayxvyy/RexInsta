package com.rexinsta.android.core.stories

import android.content.Context
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import android.net.Uri
import android.widget.TextView
import com.rexinsta.android.core.editor.MediaEditorEngine
import java.io.File

/**
 * Wave C: Story creative tools:
 * - Custom sticker color swatches & gradient text shader
 * - Split long videos into back-to-back story parts via Media3 Transformer
 */
object StoryStyleHelper {
    val SAVED_SWATCHES = intArrayOf(
        Color.parseColor("#FF5E7E"),
        Color.parseColor("#7C4DFF"),
        Color.parseColor("#00E5FF"),
        Color.parseColor("#69F0AE"),
        Color.parseColor("#FFD740"),
        Color.parseColor("#121218")
    )

    fun applyGradientText(tv: TextView, startColor: Int, endColor: Int) {
        val width = tv.paint.measureText(tv.text?.toString().orEmpty()).coerceAtLeast(100f)
        tv.paint.shader = LinearGradient(0f, 0f, width, tv.textSize, startColor, endColor, Shader.TileMode.CLAMP)
        tv.invalidate()
    }

    fun splitLongVideoForStories(
        context: Context,
        inputUri: Uri,
        totalDurationMs: Long,
        partLengthMs: Long = 60_000L,
        outDir: File,
        onPartReady: (Int, File?) -> Unit
    ) {
        outDir.mkdirs()
        var start = 0L
        var index = 1
        while (start < totalDurationMs) {
            val end = (start + partLengthMs).coerceAtMost(totalDurationMs)
            val partFile = File(outDir, "story_part_${index}_${System.currentTimeMillis()}.mp4")
            val partIdx = index
            MediaEditorEngine.trimVideo(context, inputUri, start, end, partFile) { ok, _ ->
                onPartReady(partIdx, if (ok) partFile else null)
            }
            start = end
            index++
        }
    }
}
