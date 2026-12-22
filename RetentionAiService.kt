package com.shortsforge.app.service

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.shortsforge.app.model.ShortClip
import com.shortsforge.app.model.VideoSourceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class AiClipSuggestion(
    val startSeconds: Long = 0,
    val endSeconds: Long = 45,
    val title: String = "",
    val hookReason: String = "",
    val description: String = "",
    val hashtags: List<String> = emptyList()
)

class RetentionAiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    /**
     * Uses Gemini API when an API key is configured to generate high-retention titles,
     * trending hashtags, and evenly distributed viral clip windows across the 15+ min video.
     * Falls back seamlessly to a local retention-template planner if offline or no key is set.
     */
    suspend fun generateClips(
        video: VideoSourceInfo,
        topicPrompt: String,
        nicheHint: String,
        clipCount: Int,
        clipDurationSeconds: Int,
        geminiApiKey: String
    ): Pair<List<ShortClip>, String> = withContext(Dispatchers.IO) {
        val totalSeconds = (video.durationMs / 1000L).coerceAtLeast(900L)
        val safeClipSec = clipDurationSeconds.coerceIn(15, 59)
        val safeCount = clipCount.coerceIn(1, 20)

        if (geminiApiKey.isNotBlank()) {
            val remoteResult = runCatching {
                callGeminiForShorts(
                    videoName = video.displayName,
                    totalSeconds = totalSeconds,
                    topicPrompt = topicPrompt,
                    nicheHint = nicheHint,
                    clipCount = safeCount,
                    clipDurationSeconds = safeClipSec,
                    apiKey = geminiApiKey.trim()
                )
            }
            val parsed = remoteResult.getOrNull()
            if (!parsed.isNullOrEmpty()) {
                val clips = parsed.mapIndexed { idx, item ->
                    val startMs = item.startSeconds.coerceIn(0, totalSeconds - safeClipSec) * 1000L
                    val rawEnd = item.endSeconds.coerceIn(
                        item.startSeconds + 15,
                        (item.startSeconds + 59).coerceAtMost(totalSeconds)
                    )
                    val endMs = rawEnd * 1000L
                    val tags = ensureShortsHashtag(item.hashtags)
                    ShortClip(
                        index = idx + 1,
                        startMs = startMs,
                        endMs = endMs,
                        title = item.title.take(95).ifBlank { "Wait For The Ending! #${idx + 1}" },
                        hookReason = item.hookReason.ifBlank { "Curiosity-gap hook" },
                        description = item.description.ifBlank {
                            "Watch this quick highlight from the full video!"
                        },
                        hashtags = tags
                    )
                }
                return@withContext clips to "Generated ${clips.size} retention-optimized Shorts via Gemini AI."
            }
        }

        val fallback = generateLocalFallbackClips(
            videoName = video.displayName,
            totalSeconds = totalSeconds,
            topicPrompt = topicPrompt,
            nicheHint = nicheHint,
            clipCount = safeCount,
            clipDurationSeconds = safeClipSec
        )
        fallback to if (geminiApiKey.isBlank()) {
            "Generated ${fallback.size} Shorts using smart local templates (add a Gemini API key in Settings for AI titles & trending tags)."
        } else {
            "Gemini request failed; generated ${fallback.size} Shorts with local fallback templates."
        }
    }

    private fun callGeminiForShorts(
        videoName: String,
        totalSeconds: Long,
        topicPrompt: String,
        nicheHint: String,
        clipCount: Int,
        clipDurationSeconds: Int,
        apiKey: String
    ): List<AiClipSuggestion> {
        val contextTopic = topicPrompt.ifBlank { videoName.substringBeforeLast('.') }
        val prompt = """
You are a YouTube Shorts retention strategist. Plan exactly $clipCount vertical YouTube Shorts from a long video.
Video title/file: "$videoName"
Topic/notes from creator: "$contextTopic"
Niche: "$nicheHint"
Total duration: $totalSeconds seconds
Target clip length: $clipDurationSeconds seconds (every clip MUST be between 15 and 59 seconds)

Rules:
- Spread clip timestamps across the full video (skip the first 10 seconds and last 15 seconds).
- Write scroll-stopping, high-retention titles under 60 characters using curiosity, stakes, or clear payoff (no misleading clickbait).
- Include 5-7 trending, niche-relevant hashtags per Short and ALWAYS include #Shorts and #Viral or #Trending.
- Respond ONLY with a valid JSON array (no markdown fences) matching:
[
  {
    "startSeconds": 65,
    "endSeconds": ${65 + clipDurationSeconds},
    "title": "Why 90% Miss This One Mistake",
    "hookReason": "Opens with a contrarian stake that drives replay value",
    "description": "Short 1-2 sentence retention caption encouraging viewers to watch till the end and check the full video.",
    "hashtags": ["#Shorts", "#Trending", "#Viral", "#NicheTag", "#Tips"]
  }
]
""".trimIndent()

        val payload = gson.toJson(
            mapOf(
                "contents" to listOf(
                    mapOf("parts" to listOf(mapOf("text" to prompt)))
                ),
                "generationConfig" to mapOf(
                    "temperature" to 0.8,
                    "responseMimeType" to "application/json"
                )
            )
        )

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Gemini HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            val root = JsonParser.parseString(body).asJsonObject
            val text = root
                .getAsJsonArray("candidates")
                ?.get(0)?.asJsonObject
                ?.getAsJsonObject("content")
                ?.getAsJsonArray("parts")
                ?.get(0)?.asJsonObject
                ?.get("text")?.asString
                .orEmpty()
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val listType = object : TypeToken<List<AiClipSuggestion>>() {}.type
            return gson.fromJson(text, listType) ?: emptyList()
        }
    }

    private fun generateLocalFallbackClips(
        videoName: String,
        totalSeconds: Long,
        topicPrompt: String,
        nicheHint: String,
        clipCount: Int,
        clipDurationSeconds: Int
    ): List<ShortClip> {
        val cleanTopic = topicPrompt.ifBlank {
            videoName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ')
        }.trim().take(28).ifBlank { "This Moment" }

        val nicheTag = "#" + nicheHint.substringBefore('/').trim()
            .replace(Regex("[^A-Za-z0-9]"), "")
            .ifBlank { "Creator" }

        val hookTemplates = listOf(
            "Wait Until You See $cleanTopic!" to "Payoff hook creates completion tension",
            "Nobody Talks About This in $cleanTopic" to "Curiosity gap stops scrolling in 2s",
            "The Exact Turning Point Everyone Missed" to "High-stakes moment boosts retention",
            "This Changed Everything About $cleanTopic" to "Transformation framing drives replays",
            "Don't Skip the Last 5 Seconds!" to "Direct retention cue lifts APV",
            "Here's What Actually Happened Next" to "Story loop keeps viewers watching",
            "3-Second Rule That Makes This Work" to "Actionable insight sparks saves & shares",
            "Why Most People Get $cleanTopic Wrong" to "Contrarian hook drives comments"
        )

        val usableStart = 15L
        val usableEnd = (totalSeconds - clipDurationSeconds - 15L).coerceAtLeast(usableStart + 1L)
        val step = if (clipCount > 1) {
            (usableEnd - usableStart) / (clipCount - 1)
        } else {
            0L
        }

        return (0 until clipCount).map { idx ->
            val startSec = (usableStart + idx * step).coerceIn(0L, totalSeconds - clipDurationSeconds)
            val endSec = (startSec + clipDurationSeconds).coerceAtMost(totalSeconds)
            val (title, reason) = hookTemplates[idx % hookTemplates.size]
            val tags = ensureShortsHashtag(
                listOf("#Shorts", "#Trending", "#Viral", nicheTag, "#YouTubeShorts", "#MustWatch")
            )
            ShortClip(
                index = idx + 1,
                startMs = startSec * 1000L,
                endMs = endSec * 1000L,
                title = title,
                hookReason = reason,
                description = "Highlight #${idx + 1} from "$cleanTopic" — watch to the end and check the full video on our channel!",
                hashtags = tags
            )
        }
    }

    private fun ensureShortsHashtag(tags: List<String>): List<String> {
        val cleaned = tags
            .map { it.trim().removePrefix("#").replace(" ", "") }
            .filter { it.isNotEmpty() }
            .map { "#$it" }
            .distinctBy { it.lowercase() }
            .toMutableList()
        if (cleaned.none { it.equals("#shorts", ignoreCase = true) }) {
            cleaned.add(0, "#Shorts")
        }
        return cleaned.take(8)
    }
}
