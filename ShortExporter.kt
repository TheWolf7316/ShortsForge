package com.shortsforge.app.service

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.shortsforge.app.model.ShortClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Trims a clip from a long source video and center-crops it to vertical 9:16 (1080x1920)
 * on-device using Android Media3 Transformer.
 */
object ShortExporter {

    @OptIn(UnstableApi::class)
    suspend fun exportVerticalShort(
        context: Context,
        sourceUri: Uri,
        clip: ShortClip
    ): Result<String> = withContext(Dispatchers.Main) {
        runCatching {
            val outDir = File(context.getExternalFilesDir("shorts"), "exports").apply {
                if (!exists()) mkdirs()
            }
            val outputFile = File(outDir, "short_${clip.index}_${clip.id.take(8)}.mp4")
            if (outputFile.exists()) {
                outputFile.delete()
            }

            val mediaItem = MediaItem.Builder()
                .setUri(sourceUri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.startMs)
                        .setEndPositionMs(clip.endMs)
                        .build()
                )
                .build()

            val verticalCrop = Presentation.createForAspectRatio(
                9f / 16f,
                Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
            )
            val resize1080p = Presentation.createForHeight(1920)

            val editedMediaItem = EditedMediaItem.Builder(mediaItem)
                .setEffects(
                    Effects(
                        emptyList(),
                        listOf(verticalCrop, resize1080p)
                    )
                )
                .build()

            suspendCancellableCoroutine<String> { cont ->
                val transformer = Transformer.Builder(context)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(
                            composition: Composition,
                            exportResult: ExportResult
                        ) {
                            if (cont.isActive) {
                                cont.resume(outputFile.absolutePath)
                            }
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            if (cont.isActive) {
                                cont.resumeWithException(exportException)
                            }
                        }
                    })
                    .build()

                cont.invokeOnCancellation {
                    transformer.cancel()
                }
                transformer.start(editedMediaItem, outputFile.absolutePath)
            }
        }
    }
}
