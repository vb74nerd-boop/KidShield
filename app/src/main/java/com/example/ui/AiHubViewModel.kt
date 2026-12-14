package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeneratedTrack
import com.example.data.ai.MusicStudioRepository
import com.example.data.ai.PolyphonicSynthEngine
import com.example.data.ai.SearchCitation
import com.example.data.ai.ShieldSearchRepository
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "AiHubViewModel"

enum class AiHubMode {
    SEARCH_AGENT,
    MUSIC_STUDIO
}

data class SearchMessage(
    val id: Long = System.nanoTime(),
    val isUser: Boolean,
    val text: String,
    val searchQueries: List<String> = emptyList(),
    val citations: List<SearchCitation> = emptyList(),
    val searchEntryHtml: String? = null,
    val isStreaming: Boolean = false
)

sealed interface SearchAgentStatus {
    data object Idle : SearchAgentStatus
    data object Loading : SearchAgentStatus
    data object Streaming : SearchAgentStatus
    data class Error(val message: String) : SearchAgentStatus
}

sealed interface MusicGenStatus {
    data object Idle : MusicGenStatus
    data object Generating : MusicGenStatus
    data class Error(val message: String) : MusicGenStatus
}

data class AiHubUiState(
    val mode: AiHubMode = AiHubMode.SEARCH_AGENT,
    val searchMessages: List<SearchMessage> = emptyList(),
    val searchStatus: SearchAgentStatus = SearchAgentStatus.Idle,
    val musicStatus: MusicGenStatus = MusicGenStatus.Idle,
    val selectedInspirationBitmap: Bitmap? = null,
    val generatedTracks: List<GeneratedTrack> = emptyList(),
    val isPlayingAudio: Boolean = false,
    val activeTrackId: Long? = null,
    val playbackProgress: Float = 0f
)

class AiHubViewModel(application: Application) : AndroidViewModel(application) {

    private val searchRepo = ShieldSearchRepository()
    private val musicRepo = MusicStudioRepository()
    private val synthEngine = PolyphonicSynthEngine()

    private val chatHistory = mutableListOf<Content>()

    private val _uiState = MutableStateFlow(AiHubUiState())
    val uiState: StateFlow<AiHubUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            synthEngine.isPlaying.collect { playing ->
                _uiState.update { it.copy(isPlayingAudio = playing) }
            }
        }
        viewModelScope.launch {
            synthEngine.activeTrackId.collect { trackId ->
                _uiState.update { it.copy(activeTrackId = trackId) }
            }
        }
        viewModelScope.launch {
            synthEngine.progress.collect { prog ->
                _uiState.update { it.copy(playbackProgress = prog) }
            }
        }
    }

    fun selectMode(mode: AiHubMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun sendSearchQuery(rawQuery: String) {
        val query = rawQuery.trim()
        if (query.isEmpty()) return
        if (_uiState.value.searchStatus is SearchAgentStatus.Loading ||
            _uiState.value.searchStatus is SearchAgentStatus.Streaming
        ) return

        val userMsg = SearchMessage(isUser = true, text = query)
        val placeholderBotId = System.nanoTime() + 1

        _uiState.update { state ->
            state.copy(
                searchMessages = state.searchMessages + userMsg + SearchMessage(
                    id = placeholderBotId,
                    isUser = false,
                    text = "",
                    isStreaming = true
                ),
                searchStatus = SearchAgentStatus.Loading
            )
        }

        viewModelScope.launch {
            try {
                var finalText = ""
                searchRepo.askWithGoogleSearch(chatHistory.toList(), query).collect { chunk ->
                    finalText = chunk.accumulatedText
                    _uiState.update { state ->
                        val updated = state.searchMessages.map { msg ->
                            if (msg.id == placeholderBotId) {
                                msg.copy(
                                    text = chunk.accumulatedText,
                                    searchQueries = chunk.searchQueries,
                                    citations = chunk.citations,
                                    searchEntryHtml = chunk.searchEntryHtml,
                                    isStreaming = !chunk.isComplete
                                )
                            } else msg
                        }
                        state.copy(
                            searchMessages = updated,
                            searchStatus = if (chunk.isComplete) {
                                SearchAgentStatus.Idle
                            } else {
                                SearchAgentStatus.Streaming
                            }
                        )
                    }
                }
                if (finalText.isNotBlank()) {
                    chatHistory.add(content("user") { text(query) })
                    chatHistory.add(content("model") { text(finalText) })
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Google Search grounded query timed out", e)
                removePlaceholderAndShowError(
                    placeholderBotId,
                    "Search request timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Search grounded query failed", e)
                removePlaceholderAndShowError(
                    placeholderBotId,
                    e.localizedMessage ?: "Could not reach Search Guide."
                )
            }
        }
    }

    private fun removePlaceholderAndShowError(placeholderId: Long, errorMsg: String) {
        _uiState.update { state ->
            state.copy(
                searchMessages = state.searchMessages.filterNot { it.id == placeholderId && it.text.isBlank() }
                    .map { if (it.id == placeholderId) it.copy(isStreaming = false) else it },
                searchStatus = SearchAgentStatus.Error(errorMsg)
            )
        }
    }

    fun clearSearchChat() {
        chatHistory.clear()
        _uiState.update {
            it.copy(
                searchMessages = emptyList(),
                searchStatus = SearchAgentStatus.Idle
            )
        }
    }

    fun loadInspirationImage(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openInputStream(uri)?.use { stream ->
                        val decoded = BitmapFactory.decodeStream(stream) ?: return@use null
                        val maxDim = 768
                        val scale = minOf(
                            maxDim.toFloat() / decoded.width.coerceAtLeast(1),
                            maxDim.toFloat() / decoded.height.coerceAtLeast(1),
                            1f
                        )
                        if (scale < 1f) {
                            Bitmap.createScaledBitmap(
                                decoded,
                                (decoded.width * scale).toInt().coerceAtLeast(1),
                                (decoded.height * scale).toInt().coerceAtLeast(1),
                                true
                            )
                        } else decoded
                    }
                }.getOrNull()
            }
            _uiState.update { it.copy(selectedInspirationBitmap = bitmap) }
        }
    }

    fun clearInspirationImage() {
        _uiState.update { it.copy(selectedInspirationBitmap = null) }
    }

    fun generateMusicTrack(prompt: String) {
        if (_uiState.value.musicStatus is MusicGenStatus.Generating) return
        val image = _uiState.value.selectedInspirationBitmap
        _uiState.update { it.copy(musicStatus = MusicGenStatus.Generating) }

        viewModelScope.launch {
            try {
                val track = musicRepo.generateTrack(prompt.trim(), image)
                _uiState.update { state ->
                    state.copy(
                        musicStatus = MusicGenStatus.Idle,
                        generatedTracks = listOf(track) + state.generatedTracks
                    )
                }
                synthEngine.play(track, loop = true)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Music generation timed out", e)
                _uiState.update {
                    it.copy(musicStatus = MusicGenStatus.Error("Composition timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Music generation failed", e)
                _uiState.update {
                    it.copy(
                        musicStatus = MusicGenStatus.Error(
                            e.localizedMessage ?: "Failed to compose soundtrack."
                        )
                    )
                }
            }
        }
    }

    fun toggleTrackPlayback(track: GeneratedTrack) {
        val state = _uiState.value
        if (state.isPlayingAudio && state.activeTrackId == track.id) {
            synthEngine.stop()
        } else {
            synthEngine.play(track, loop = true)
        }
    }

    fun stopAudio() {
        synthEngine.stop()
    }

    override fun onCleared() {
        synthEngine.stop()
        super.onCleared()
    }
}
