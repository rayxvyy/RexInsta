package com.rexinsta.android.core.dm

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.rexinsta.android.hooks.ActionButtonsAndDownloadHook
import java.io.File

/**
 * Wave C: Voice Note converter (audio/video -> AAC .m4a voice note via Media3) & downloader.
 */
object VoiceNoteHelper {

    fun convertToVoiceNote(
        context: Context,
        sourceUri: Uri,
        outputFile: File,
        onDone: (Boolean, String?) -> Unit
    ) {
        val edited = EditedMediaItem.Builder(MediaItem.fromUri(sourceUri))
            .setRemoveVideo(true)
            .build()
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

    fun downloadVoiceNote(context: Context, voiceNoteUrl: String, senderUsername: String): Long =
        ActionButtonsAndDownloadHook.saveAudioTrack(context, voiceNoteUrl, senderUsername, "dm_voicenote")
}
