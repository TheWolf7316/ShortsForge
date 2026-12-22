package com.shortsforge.app.service

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.shortsforge.app.model.ShortClip
import com.shortsforge.app.model.YouTubeHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Uploads an exported vertical MP4 directly to YouTube via the official YouTube Data API v3
 * resumable upload protocol. Vertical videos under 3 minutes (typically <= 60s) with #Shorts
 * are automatically indexed by YouTube as Shorts.
 *
 * Note: Posting requires a valid OAuth 2.0 Bearer access token with scope:
 *   https://www.googleapis.com/auth/youtube.upload
 */
object YouTubeUploader {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    suspend fun uploadShort(
        handle: YouTubeHandle,
        clip: ShortClip,
        videoFilePath: String,
        privacyStatus: String,
        categoryId: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val token = handle.accessToken.trim()
            require(token.isNotBlank()) {
                "No OAuth access token configured for ${handle.normalizedHandle}."
            }

            val videoFile = File(videoFilePath)
            require(videoFile.exists() && videoFile.length() > 0L) {
                "Exported clip file not found: $videoFilePath"
            }

            val tags = clip.hashtags
                .map { it.trim().removePrefix("#") }
                .filter { it.isNotBlank() }
                .take(15)

            val metadataJson = gson.toJson(
                mapOf(
                    "snippet" to mapOf(
                        "title" to clip.title.take(100),
                        "description" to clip.fullDescription.take(5000),
                        "tags" to tags,
                        "categoryId" to categoryId.ifBlank { "22" }
                    ),
                    "status" to mapOf(
                        "privacyStatus" to privacyStatus,
                        "selfDeclaredMadeForKids" to false
                    )
                )
            )

            // Step 1: Initiate resumable upload session
            val initRequest = Request.Builder()
                .url("https://www.googleapis.com/upload/youtube/v3/videos?uploadType=resumable&part=snippet,status")
                .addHeader("Authorization", "Bearer $token")
                .addHeader("X-Upload-Content-Length", videoFile.length().toString())
                .addHeader("X-Upload-Content-Type", "video/mp4")
                .post(metadataJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))
                .build()

            val uploadUrl = client.newCall(initRequest).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string().orEmpty()
                    error("YouTube init failed for ${handle.normalizedHandle} (HTTP ${response.code}): ${err.take(240)}")
                }
                response.header("Location")
                    ?: error("YouTube did not return a resumable upload Location header.")
            }

            // Step 2: Upload MP4 payload
            val uploadRequest = Request.Builder()
                .url(uploadUrl)
                .addHeader("Authorization", "Bearer $token")
                .put(videoFile.asRequestBody("video/mp4".toMediaType()))
                .build()

            client.newCall(uploadRequest).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("YouTube upload failed for ${handle.normalizedHandle} (HTTP ${response.code}): ${body.take(240)}")
                }
                val json = JsonParser.parseString(body).asJsonObject
                json.get("id")?.asString ?: error("Upload succeeded but video ID missing.")
            }
        }
    }
}
