package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "MusicStudioRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

data class GeneratedTrack(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val mood: String,
    val styleTag: String,
    val bpm: Int,
    val musicalKey: String,
    val waveformStyle: String, // SINE_PAD, CHIME_BELL, WARM_PLUCK, SYNTH_LEAD
    val notesMidi: List<Int>,
    val durationsBeats: List<Double>,
    val bassMidi: List<Int>,
    val promptSummary: String
) {
    val totalBeats: Double
        get() = durationsBeats.sum().coerceAtLeast(4.0)

    val durationSeconds: Int
        get() = ((totalBeats * 60.0) / bpm.coerceIn(50, 180)).toInt().coerceAtLeast(4)
}

class MusicStudioRepository {

    private val trackSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short evocative soundtrack or jingle title"),
            "mood" to Schema.string(description = "Mood description such as Calm Lullaby, Focus Lo-Fi, or Playful Jingle"),
            "styleTag" to Schema.string(description = "Genre or instrumentation style"),
            "bpm" to Schema.integer(description = "Tempo in beats per minute between 60 and 150"),
            "musicalKey" to Schema.string(description = "Musical key e.g. C Major or A Minor"),
            "waveformStyle" to Schema.enumeration(
                values = listOf("SINE_PAD", "CHIME_BELL", "WARM_PLUCK", "SYNTH_LEAD"),
                description = "Primary synth timbre matching the requested mood"
            ),
            "notesMidi" to Schema.array(
                items = Schema.integer(),
                description = "16 to 24 melody MIDI note numbers between 55 and 84"
            ),
            "durationsBeats" to Schema.array(
                items = Schema.double(),
                description = "Matching beat durations for each melody note e.g. 0.5, 1.0, 1.5, 2.0"
            ),
            "bassMidi" to Schema.array(
                items = Schema.integer(),
                description = "4 to 8 root bass MIDI note numbers between 36 and 55"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = trackSchema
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

    suspend fun generateTrack(promptText: String, inspirationImage: Bitmap?): GeneratedTrack {
        val inputContent = content {
            text(
                """
                Compose an original musical soundtrack, jingle, or background loop based on the user's prompt${if (inspirationImage != null) " and the attached inspiration image" else ""}.
                Make sure notesMidi and durationsBeats have the exact same length (16 to 24 notes) and form a pleasant, melodic phrase that loops cleanly.
                Prompt: ${promptText.ifBlank { "Calm bedtime stars and gentle acoustic chimes" }}
                """.trimIndent()
            )
            if (inspirationImage != null) {
                image(inspirationImage)
            }
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI composer returned an empty track.")
        }

        val obj = JSONObject(jsonText)
        val notesArr = obj.getJSONArray("notesMidi")
        val durationsArr = obj.getJSONArray("durationsBeats")
        val bassArr = obj.getJSONArray("bassMidi")

        val notes = (0 until notesArr.length()).map { notesArr.getInt(it).coerceIn(48, 88) }
        val durations = (0 until durationsArr.length()).map { durationsArr.getDouble(it).coerceIn(0.25, 4.0) }
        val count = minOf(notes.size, durations.size).coerceAtLeast(1)

        val safeNotes = notes.take(count).ifEmpty { listOf(60, 64, 67, 72) }
        val safeDurations = durations.take(count).ifEmpty { List(safeNotes.size) { 1.0 } }
        val bass = (0 until bassArr.length()).map { bassArr.getInt(it).coerceIn(36, 55) }
            .ifEmpty { listOf(48, 45, 41, 43) }

        return GeneratedTrack(
            title = obj.optString("title", "Custom Soundtrack"),
            mood = obj.optString("mood", "Ambient"),
            styleTag = obj.optString("styleTag", "Synth & Chimes"),
            bpm = obj.optInt("bpm", 92).coerceIn(55, 160),
            musicalKey = obj.optString("musicalKey", "C Major"),
            waveformStyle = obj.optString("waveformStyle", "CHIME_BELL"),
            notesMidi = safeNotes,
            durationsBeats = safeDurations,
            bassMidi = bass,
            promptSummary = promptText.ifBlank { "Image-inspired soundtrack" }
        )
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary composer timed out, failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary composer transient failure, failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || message.contains("400") || message.contains("403")) {
                return false
            }
            return message.contains("429") || message.contains("503") ||
                message.contains("quota") || message.contains("unavailable")
        }
        return false
    }
}
