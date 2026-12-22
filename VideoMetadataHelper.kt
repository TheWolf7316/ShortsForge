package com.shortsforge.app.service

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.shortsforge.app.model.VideoSourceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object VideoMetadataHelper {

    suspend fun inspectVideo(context: Context, uri: Uri): Result<VideoSourceInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                var displayName = "Selected Video"
                var sizeBytes = 0L

                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (cursor.moveToFirst()) {
                        if (nameIdx >= 0) {
                            displayName = cursor.getString(nameIdx) ?: displayName
                        }
                        if (sizeIdx >= 0) {
                            sizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                }

                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val durationMs = retriever
                        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 0L
                    val width = retriever
                        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                        ?.toIntOrNull() ?: 1920
                    val height = retriever
                        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                        ?.toIntOrNull() ?: 1080

                    VideoSourceInfo(
                        uriString = uri.toString(),
                        displayName = displayName,
                        durationMs = durationMs,
                        width = width,
                        height = height,
                        sizeBytes = sizeBytes
                    )
                } finally {
                    retriever.release()
                }
            }
        }
}
