package com.example.data.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "ShieldSearchRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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

data class SearchCitation(
    val title: String,
    val url: String
)

data class SearchTurnChunk(
    val accumulatedText: String,
    val searchQueries: List<String>,
    val citations: List<SearchCitation>,
    val searchEntryHtml: String?,
    val isComplete: Boolean
)

class ShieldSearchRepository {

    private val systemPrompt = content {
        text(
            """
            You are KidShield Search Guide, a helpful, accurate, family-friendly research and fact-checking assistant.
            Always use Google Search grounding to check current events, recent news, app safety advisories, and factual claims.
            Be concise, balanced, and cite your findings clearly. If a claim is false or misleading, explain what verified sources say.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            tools = listOf(Tool.googleSearch()),
            systemInstruction = systemPrompt
        )
    }

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    fun askWithGoogleSearch(
        history: List<Content>,
        userQuery: String
    ): Flow<SearchTurnChunk> = flow {
        try {
            streamWithModel(primaryModel, PRIMARY_TIMEOUT_MS, history, userQuery)
                .collect { emit(it) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary search model timed out, failing over", e)
            streamWithModel(fallbackModel, FALLBACK_TIMEOUT_MS, history, userQuery)
                .collect { emit(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary search model transient failure, failing over", e)
            streamWithModel(fallbackModel, FALLBACK_TIMEOUT_MS, history, userQuery)
                .collect { emit(it) }
        }
    }

    private fun streamWithModel(
        model: GenerativeModel,
        timeoutMs: Long,
        history: List<Content>,
        userQuery: String
    ): Flow<SearchTurnChunk> = flow {
        val textBuffer = StringBuilder()
        val queries = linkedSetOf<String>()
        val citations = linkedMapOf<String, SearchCitation>()
        var searchEntryHtml: String? = null

        withTimeout(timeoutMs) {
            val chat = model.startChat(history = history)
            chat.sendMessageStream(userQuery).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    textBuffer.append(delta)
                }

                val meta = chunk.candidates.firstOrNull()?.groundingMetadata
                if (meta != null) {
                    meta.webSearchQueries.forEach { q ->
                        if (q.isNotBlank()) queries.add(q)
                    }
                    meta.groundingChunks.forEach { groundingChunk ->
                        val web = groundingChunk.web
                        val uri = web?.uri
                        val title = web?.title
                        if (!uri.isNullOrBlank()) {
                            citations[uri] = SearchCitation(
                                title = title?.takeIf { it.isNotBlank() } ?: uri,
                                url = uri
                            )
                        }
                    }
                    val rendered = meta.searchEntryPoint?.renderedContent
                    if (!rendered.isNullOrBlank()) {
                        searchEntryHtml = rendered
                    }
                }

                if (textBuffer.isNotEmpty()) {
                    emit(
                        SearchTurnChunk(
                            accumulatedText = textBuffer.toString(),
                            searchQueries = queries.toList(),
                            citations = citations.values.toList(),
                            searchEntryHtml = searchEntryHtml,
                            isComplete = false
                        )
                    )
                }
            }
        }

        if (textBuffer.isBlank()) {
            throw IllegalStateException("Search agent returned an empty response.")
        }

        emit(
            SearchTurnChunk(
                accumulatedText = textBuffer.toString(),
                searchQueries = queries.toList(),
                citations = citations.values.toList(),
                searchEntryHtml = searchEntryHtml,
                isComplete = true
            )
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }
}
