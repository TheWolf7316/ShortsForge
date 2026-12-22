package com.shortsforge.app.model

import java.util.UUID

enum class PublishStatus {
    DRAFT,
    EXPORTING,
    EXPORTED,
    UPLOADING,
    PUBLISHED,
    FAILED
}

data class VideoSourceInfo(
    val uriString: String,
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long
) {
    val isEligibleLongVideo: Boolean
        get() = durationMs >= MIN_LONG_VIDEO_MS

    val formattedDuration: String
        get() {
            val totalSeconds = durationMs / 1000L
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0) {
                "%d:%02d:%02d".format(hours, minutes, seconds)
            } else {
                "%02d:%02d".format(minutes, seconds)
            }
        }

    companion object {
        // Minimum required source duration: 15 minutes
        const val MIN_LONG_VIDEO_MS = 15L * 60L * 1000L
    }
}

data class ShortClip(
    val id: String = UUID.randomUUID().toString(),
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val title: String,
    val hookReason: String,
    val description: String,
    val hashtags: List<String>,
    val exportedPath: String? = null,
    val uploadedVideoIds: Map<String, String> = emptyMap(),
    val status: PublishStatus = PublishStatus.DRAFT,
    val errorMessage: String? = null
) {
    val durationSeconds: Int
        get() = ((endMs - startMs) / 1000L).toInt().coerceAtLeast(1)

    val formattedRange: String
        get() = "${formatMs(startMs)} - ${formatMs(endMs)}"

    val fullDescription: String
        get() {
            val tagLine = hashtags.joinToString(" ") { tag ->
                val clean = tag.trim().removePrefix("#").replace(" ", "")
                if (clean.isNotEmpty()) "#$clean" else ""
            }.trim()
            return buildString {
                append(description.trim())
                if (tagLine.isNotEmpty()) {
                    append("\n\n")
                    append(tagLine)
                }
            }
        }

    private fun formatMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val min = totalSec / 60L
        val sec = totalSec % 60L
        return "%02d:%02d".format(min, sec)
    }
}

data class YouTubeHandle(
    val id: String = UUID.randomUUID().toString(),
    val handle: String,
    val displayLabel: String,
    val accessToken: String,
    val channelId: String = "",
    val enabled: Boolean = true
) {
    val normalizedHandle: String
        get() {
            val trimmed = handle.trim()
            return if (trimmed.startsWith("@")) trimmed else "@$trimmed"
        }

    val isAuthorized: Boolean
        get() = accessToken.isNotBlank()
}

data class AppSettings(
    val geminiApiKey: String = "",
    val privacyStatus: String = "private", // "private", "unlisted", "public"
    val defaultClipCount: Int = 5,
    val defaultClipSeconds: Int = 45,
    val nicheHint: String = "General / Entertainment",
    val categoryId: String = "22", // 22 = People & Blogs
    val selectedTextStyleId: String = "txt_clean_pop",
    val selectedShortStyleId: String = "sh_clean_center",
    val isProUnlocked: Boolean = false,
    val autoSyncCaptions: Boolean = true
)

data class MainUiState(
    val selectedVideo: VideoSourceInfo? = null,
    val topicPrompt: String = "",
    val clips: List<ShortClip> = emptyList(),
    val handles: List<YouTubeHandle> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val isGenerating: Boolean = false,
    val isProcessingQueue: Boolean = false,
    val statusBanner: String? = null,
    val errorBanner: String? = null
)

data class SyncedCaptionWord(
    val word: String,
    val startMs: Long,
    val endMs: Long,
    val speakerId: Int = 1
)
