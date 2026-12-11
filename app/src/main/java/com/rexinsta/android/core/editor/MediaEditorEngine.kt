package com.rexinsta.android.core.editor

import android.content.Context
import android.graphics.*
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File

/**
 * Built-in Photo & Video/Audio Editor for RexInsta:
 * - Photo: exposure, contrast, warmth, rotation/straighten, text overlay (Canvas + ColorMatrix)
 * - Video/Audio: trim & re-encode via AndroidX Media3 Transformer (modern FFmpegKit replacement)
 */
object MediaEditorEngine {

    data class PhotoAdjustments(
        val exposure: Float = 1.0f,
        val contrast: Float = 1.0f,
        val warmth: Float = 0.0f,
        val rotationDeg: Float = 0f,
        val overlayText: String = "",
        val textColor: Int = Color.WHITE
    )

    fun editPhoto(src: Bitmap, adj: PhotoAdjustments): Bitmap {
        val matrix = Matrix().apply { postRotate(adj.rotationDeg) }
        val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        val out = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val cm = ColorMatrix().apply {
            val scale = adj.exposure * adj.contrast
            val translate = (-0.5f * adj.contrast + 0.5f) * 255f
            set(
                floatArrayOf(
                    scale + adj.warmth * 0.1f, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, (scale - adj.warmth * 0.1f).coerceAtLeast(0.1f), 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(rotated, 0f, 0f, paint)

        if (adj.overlayText.isNotBlank()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = adj.textColor
                textSize = out.width * 0.06f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
                setShadowLayer(6f, 2f, 2f, Color.BLACK)
            }
            canvas.drawText(adj.overlayText, out.width / 2f, out.height * 0.85f, textPaint)
        }
        return out
    }

    fun trimVideo(
        context: Context,
        inputUri: Uri,
        startMs: Long,
        endMs: Long,
        outputFile: File,
        onDone: (Boolean, String?) -> Unit
    ) {
        val mediaItem = MediaItem.Builder()
            .setUri(inputUri)
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs)
                    .setEndPositionMs(endMs)
                    .build()
            )
            .build()
        val edited = EditedMediaItem.Builder(mediaItem).build()
        val transformer = Transformer.Builder(context)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    onDone(true, outputFile.absolutePath)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    onDone(false, exportException.message)
                }
            })
            .build()
        transformer.start(edited, outputFile.absolutePath)
    }
}
