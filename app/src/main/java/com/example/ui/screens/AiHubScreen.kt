package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ai.GeneratedTrack
import com.example.ui.AiHubMode
import com.example.ui.AiHubUiState

@Composable
fun AiHubScreen(
    uiState: AiHubUiState,
    onSelectMode: (AiHubMode) -> Unit,
    onSendSearchQuery: (String) -> Unit,
    onClearSearchChat: () -> Unit,
    onPickMusicImage: (Uri) -> Unit,
    onClearMusicImage: () -> Unit,
    onGenerateTrack: (String) -> Unit,
    onToggleTrackPlayback: (GeneratedTrack) -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                SegmentedButton(
                    selected = uiState.mode == AiHubMode.SEARCH_AGENT,
                    onClick = { onSelectMode(AiHubMode.SEARCH_AGENT) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("mode_search_agent")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.TravelExplore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Fact Check")
                    }
                }
                SegmentedButton(
                    selected = uiState.mode == AiHubMode.MUSIC_STUDIO,
                    onClick = { onSelectMode(AiHubMode.MUSIC_STUDIO) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("mode_music_studio")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Music Studio")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (uiState.mode) {
                    AiHubMode.SEARCH_AGENT -> SearchAgentPane(
                        uiState = uiState,
                        onSendQuery = onSendSearchQuery,
                        onClearChat = onClearSearchChat
                    )
                    AiHubMode.MUSIC_STUDIO -> MusicStudioPane(
                        uiState = uiState,
                        onPickImage = onPickMusicImage,
                        onClearImage = onClearMusicImage,
                        onGenerateTrack = onGenerateTrack,
                        onTogglePlayback = onToggleTrackPlayback
                    )
                }
            }
        }
    }
}
