package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiRecommendRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiRecommendationRepository {
    private val recommendationSchema = Schema.obj(
        properties = mapOf(
            "playlistTitle" to Schema.string(description = "A concise evocative playlist title"),
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Song title"),
                        "artist" to Schema.string(description = "Artist name"),
                        "formatNote" to Schema.string(description = "Suggested audio spec e.g. FLAC 24-bit/96kHz"),
                        "bpm" to Schema.integer(description = "Estimated tempo in BPM"),
                        "moodTag" to Schema.string(description = "One-word mood label"),
                        "reason" to Schema.string(description = "Short one-sentence reason it matches")
                    )
                ),
                description = "List of 4 curated tracks matching the user's mood and EQ profile"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recommendationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun getSmartRecommendations(
        moodPrompt: String,
        currentTrackTitle: String,
        eqPresetName: String
    ): Pair<String, List<AiTrackRecommendation>> {
        val prompt = """
            You are an audiophile music curator for a hi-fi lossless Android media player.
            User request / mood: "$moodPrompt"
            Currently playing track: "$currentTrackTitle"
            Active equalizer preset: "$eqPresetName"
            Suggest 4 atmospheric, high-dynamic-range tracks that pair beautifully with this mood and EQ profile.
            Keep each reason crisp and under 16 words. Return raw JSON strictly matching the schema.
        """.trimIndent()

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Smart recommendations returned an empty response.")
        }

        val root = JSONObject(jsonText)
        val playlistTitle = root.optString("playlistTitle", "$moodPrompt Mix")
        val arr = root.getJSONArray("recommendations")
        val items = (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            AiTrackRecommendation(
                title = obj.getString("title"),
                artist = obj.getString("artist"),
                formatNote = obj.optString("formatNote", "FLAC 24-bit/96kHz"),
                bpm = obj.optInt("bpm", 96),
                moodTag = obj.optString("moodTag", "Ambient"),
                reason = obj.optString("reason", "Pairs cleanly with your EQ profile.")
            )
        }
        return playlistTitle to items
    }
}
