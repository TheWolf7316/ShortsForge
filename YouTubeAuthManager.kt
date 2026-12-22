package com.shortsforge.app.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed class YouTubeAuthOutcome {
    data class Authorized(val accessToken: String) : YouTubeAuthOutcome()
    data class NeedsResolution(val pendingIntent: PendingIntent) : YouTubeAuthOutcome()
    data class Error(val message: String) : YouTubeAuthOutcome()
}

data class ConnectedYouTubeChannel(
    val channelId: String,
    val title: String,
    val handle: String,
    val accessToken: String
)

/**
 * Connects a user's Google/YouTube account directly on-device via Google Play Services
 * AuthorizationClient (OAuth 2.0) and automatically fetches their real YouTube @handle.
 */
object YouTubeAuthManager {

    private val requiredScopes = listOf(
        Scope("https://www.googleapis.com/auth/youtube.upload"),
        Scope("https://www.googleapis.com/auth/youtube.readonly")
    )

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun requestYouTubeAuthorization(context: Context): YouTubeAuthOutcome =
        suspendCancellableCoroutine { cont ->
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(requiredScopes)
                .build()

            Identity.getAuthorizationClient(context)
                .authorize(request)
                .addOnSuccessListener { result ->
                    if (!cont.isActive) return@addOnSuccessListener
                    val pendingIntent = result.pendingIntent
                    when {
                        result.hasResolution() && pendingIntent != null -> {
                            cont.resume(YouTubeAuthOutcome.NeedsResolution(pendingIntent))
                        }
                        !result.accessToken.isNullOrBlank() -> {
                            cont.resume(YouTubeAuthOutcome.Authorized(result.accessToken!!))
                        }
                        else -> {
                            cont.resume(
                                YouTubeAuthOutcome.Error(
                                    "Google did not return an access token. Check your OAuth Client ID and SHA-1 setup in Google Cloud Console."
                                )
                            )
                        }
                    }
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) {
                        cont.resume(
                            YouTubeAuthOutcome.Error(
                                e.message ?: "YouTube authorization failed."
                            )
                        )
                    }
                }
        }

    fun extractTokenFromResolutionIntent(context: Context, data: Intent?): Result<String> =
        runCatching {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            result.accessToken?.takeIf { it.isNotBlank() }
                ?: error("No access token returned after sign-in.")
        }

    /**
     * Calls YouTube Data API v3 channels.list(mine=true) to read the authenticated user's
     * real @handle (customUrl), channel title, and channel ID.
     */
    suspend fun fetchMyChannel(accessToken: String): Result<ConnectedYouTubeChannel> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url("https://www.googleapis.com/youtube/v3/channels?part=snippet&mine=true")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        error("Could not fetch YouTube channel (HTTP ${response.code}): ${body.take(200)}")
                    }
                    val root = JsonParser.parseString(body).asJsonObject
                    val items = root.getAsJsonArray("items")
                    if (items == null || items.size() == 0) {
                        error("No YouTube channel found on this Google account.")
                    }
                    val channel = items[0].asJsonObject
                    val channelId = channel.get("id")?.asString.orEmpty()
                    val snippet = channel.getAsJsonObject("snippet")
                    val title = snippet?.get("title")?.asString ?: "YouTube Channel"
                    val rawHandle = snippet?.get("customUrl")?.asString
                        ?: "@${title.replace(Regex("[^A-Za-z0-9]"), "").lowercase()}"
                    val handle = if (rawHandle.startsWith("@")) rawHandle else "@$rawHandle"

                    ConnectedYouTubeChannel(
                        channelId = channelId,
                        title = title,
                        handle = handle,
                        accessToken = accessToken
                    )
                }
            }
        }
}
