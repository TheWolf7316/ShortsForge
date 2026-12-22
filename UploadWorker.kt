package com.shortsforge.app.service

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import com.google.gson.Gson
import com.shortsforge.app.model.ShortClip
import com.shortsforge.app.model.YouTubeHandle

/**
 * Background WorkManager task to export a Short clip to 9:16 MP4 and publish it
 * to a target YouTube handle even if the user minimizes the app.
 */
class UploadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val gson = Gson()

    override suspend fun doWork(): Result {
        val sourceUriStr = inputData.getString(KEY_SOURCE_URI) ?: return Result.failure()
        val clipJson = inputData.getString(KEY_CLIP_JSON) ?: return Result.failure()
        val handleJson = inputData.getString(KEY_HANDLE_JSON) ?: return Result.failure()
        val privacy = inputData.getString(KEY_PRIVACY) ?: "private"
        val categoryId = inputData.getString(KEY_CATEGORY_ID) ?: "22"

        val clip = gson.fromJson(clipJson, ShortClip::class.java)
        val handle = gson.fromJson(handleJson, YouTubeHandle::class.java)

        val exportPath = clip.exportedPath ?: ShortExporter.exportVerticalShort(
            context = applicationContext,
            sourceUri = Uri.parse(sourceUriStr),
            clip = clip
        ).getOrElse { err ->
            return Result.failure(
                Data.Builder().putString(KEY_ERROR, err.message ?: "Export failed").build()
            )
        }

        val videoId = YouTubeUploader.uploadShort(
            handle = handle,
            clip = clip,
            videoFilePath = exportPath,
            privacyStatus = privacy,
            categoryId = categoryId
        ).getOrElse { err ->
            return Result.failure(
                Data.Builder().putString(KEY_ERROR, err.message ?: "Upload failed").build()
            )
        }

        return Result.success(
            Data.Builder()
                .putString(KEY_EXPORTED_PATH, exportPath)
                .putString(KEY_VIDEO_ID, videoId)
                .build()
        )
    }

    companion object {
        const val KEY_SOURCE_URI = "source_uri"
        const val KEY_CLIP_JSON = "clip_json"
        const val KEY_HANDLE_JSON = "handle_json"
        const val KEY_PRIVACY = "privacy"
        const val KEY_CATEGORY_ID = "category_id"
        const val KEY_EXPORTED_PATH = "exported_path"
        const val KEY_VIDEO_ID = "video_id"
        const val KEY_ERROR = "error"
    }
}
