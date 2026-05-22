package com.kenpat.sprak.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.ConversationUiState
import com.kenpat.sprak.data.model.OutputMode
import com.kenpat.sprak.data.model.SpeakerRole
import com.kenpat.sprak.data.model.SpeakerTag
import com.kenpat.sprak.data.model.TranscriptSegment

/**
 * Main conversation screen for listening, push-to-talk, transcript review,
 * and speaker management.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    state: ConversationUiState,
    onToggleListening: () -> Unit,
    onSpeakerSelected: (SpeakerTag) -> Unit,
    onOutputModeChanged: (OutputMode) -> Unit,
    onSourceLanguageChanged: (AppLanguage) -> Unit,
    onTargetLanguageChanged: (AppLanguage) -> Unit,
    onPushToTalkStart: () -> Unit,
    onPushToTalkStop: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestMicrophonePermission: () -> Unit,
    onSimulateTranscriptPartial: (String) -> Unit,
    onSubmitDemoTurn: (String) -> Unit,
    onArchiveTranscript: () -> Unit,
    onClearTranscript: () -> Unit,
    onShareTranscript: () -> Unit,
    onSpeakText: (String, AppLanguage) -> Unit,
    transcriptionFontScale: Float = 1f,
    showDeveloperOptions: Boolean = false
) {
    var demoText by remember { mutableStateOf("") }
    var navigationMenuExpanded by remember { mutableStateOf(false) }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row {
                    IconButton(onClick = { navigationMenuExpanded = true }) {
                        Icon(Icons.Filled.Menu, contentDescription = "Open navigation menu")
                    }
                    DropdownMenu(
                        expanded = navigationMenuExpanded,
                        onDismissRequest = { navigationMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Archive") },
                            onClick = {
                                navigationMenuExpanded = false
                                onOpenArchive()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            onClick = {
                                navigationMenuExpanded = false
                                onOpenSettings()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Archive transcript") },
                            enabled = state.segments.isNotEmpty(),
                            onClick = {
                                navigationMenuExpanded = false
                                onArchiveTranscript()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share transcript") },
                            enabled = state.segments.isNotEmpty(),
                            onClick = {
                                navigationMenuExpanded = false
                                onShareTranscript()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear transcript") },
                            enabled = state.segments.isNotEmpty() || state.liveTranscript != null,
                            onClick = {
                                navigationMenuExpanded = false
                                onClearTranscript()
                            }
                        )
                    }
                }
                Text("Språk", style = MaterialTheme.typography.headlineMedium)
            }
            Text(
                state.statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onToggleListening,
                    enabled = state.microphonePermissionGranted && state.azureConfigReady,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (state.isListening) "Stop listening" else "Start listening", maxLines = 1)
                }
                Button(
                    onClick = { if (state.isSpeaking) onPushToTalkStop() else onPushToTalkStart() },
                    enabled = state.microphonePermissionGranted && state.azureConfigReady,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (state.isSpeaking) "Stop speaking" else "Push to talk", maxLines = 1)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LanguageDropdown(
                    label = "From",
                    selected = state.languagePair.source,
                    options = state.availableSourceLanguages,
                    onSelected = onSourceLanguageChanged,
                    modifier = Modifier.weight(1f)
                )
                LanguageDropdown(
                    label = "To",
                    selected = state.languagePair.target,
                    options = state.availableTargetLanguages,
                    onSelected = onTargetLanguageChanged,
                    modifier = Modifier.weight(1f)
                )
            }

            if (state.speakerLabelingEnabled) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    state.availableSpeakers.forEach { speaker ->
                        AssistChip(
                            onClick = { onSpeakerSelected(speaker) },
                            label = {
                                Text(
                                    if (speaker.id == state.activeSpeaker.id) "${speaker.label} ✓" else speaker.label,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            if (!state.microphonePermissionGranted) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Microphone access is required for live listening and push-to-talk.")
                        Button(onClick = onRequestMicrophonePermission) {
                            Text("Grant microphone permission")
                        }
                    }
                }
            }

            if (!state.azureConfigReady) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Azure Speech and Translator keys are required before live translation can start.")
                        Button(onClick = onOpenSettings) {
                            Text("Configure Azure")
                        }
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = state.outputMode == OutputMode.TEXT_ONLY,
                    onClick = { onOutputModeChanged(OutputMode.TEXT_ONLY) },
                    shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("Text") }
                SegmentedButton(
                    selected = state.outputMode == OutputMode.TEXT_AND_SPEECH,
                    onClick = { onOutputModeChanged(OutputMode.TEXT_AND_SPEECH) },
                    shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("Text + Speech") }
            }

            state.liveTranscript?.let { live ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val liveHeading = if (state.speakerLabelingEnabled) {
                            "Live transcript · ${live.sessionMode.name.lowercase()} · ${live.speaker.label}"
                        } else {
                            "Live transcript · ${live.sessionMode.name.lowercase()}"
                        }
                        Text(liveHeading, style = MaterialTheme.typography.titleMedium)
                        Text(live.sourceText, style = MaterialTheme.typography.bodyLarge)
                        Text(live.status.name.lowercase(), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (showDeveloperOptions) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Transcript simulator", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSimulateTranscriptPartial(demoText) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Partial", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    onSubmitDemoTurn(demoText)
                                    demoText = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Finalize", maxLines = 1)
                            }
                        }
                        OutlinedTextField(
                            value = demoText,
                            onValueChange = { demoText = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Enter source text") }
                        )
                    }
                }
            }

            Text("Transcript", style = MaterialTheme.typography.titleMedium)

            Column(
                modifier = Modifier
                    .heightIn(min = 120.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.segments.asReversed().forEach { segment ->
                    SegmentCard(
                        segment = segment,
                        onSpeakSource = { onSpeakText(segment.sourceText, segment.sourceLanguage) },
                        onSpeakTranslated = { onSpeakText(segment.translatedText, segment.targetLanguage) },
                        transcriptionFontScale = transcriptionFontScale,
                        showSpeakerLabelInline = state.speakerLabelingEnabled
                    )
                }
            }
        }
    }
}

/** Dropdown used to pick the source or target language. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageDropdown(
    label: String,
    selected: AppLanguage,
    options: List<AppLanguage>,
    onSelected: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selected.label,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { language ->
                DropdownMenuItem(
                    text = { Text(language.label) },
                    onClick = {
                        expanded = false
                        onSelected(language)
                    }
                )
            }
        }
    }
}

/** Renders a single translated transcript segment with playback actions. */
@Composable
fun SegmentCard(
    segment: TranscriptSegment,
    onSpeakSource: () -> Unit,
    onSpeakTranslated: () -> Unit,
    transcriptionFontScale: Float = 1f,
    showSpeakerLabelInline: Boolean = true
) {
    val timestamp = remember(segment.timestampMillis) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(segment.timestampMillis))
    }
    val headingLabel = segment.headingSpeakerLabel
    val timestampText = if (segment.spansMultipleMinutes) {
        "$timestamp — ${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(segment.endedTimestampMillis))}"
    } else {
        timestamp
    }
    val heading = if (showSpeakerLabelInline && headingLabel.isNotBlank()) {
        "$headingLabel · $timestampText"
    } else {
        timestampText
    }
    val displaySourceText = if (showSpeakerLabelInline && headingLabel.isNotBlank() && segment.speaker.role != SpeakerRole.ME) {
        "$headingLabel\n${segment.sourceText.lineSequence().joinToString("\n—\n")}".trimEnd()
    } else {
        segment.sourceText.lineSequence().joinToString("\n—\n")
    }
    val displayTranslatedText = segment.translatedText.lineSequence().joinToString("\n—\n")
    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = MaterialTheme.typography.bodyLarge.fontSize * transcriptionFontScale
    )
    val translatedStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = MaterialTheme.typography.bodyLarge.fontSize * transcriptionFontScale
    )
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(heading, style = MaterialTheme.typography.labelLarge)
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            displaySourceText,
                            style = textStyle,
                            modifier = Modifier.weight(1f),
                            softWrap = true
                        )
                        IconButton(onClick = onSpeakSource) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play source text")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            displayTranslatedText,
                            style = translatedStyle,
                            modifier = Modifier.weight(1f),
                            softWrap = true
                        )
                        IconButton(onClick = onSpeakTranslated) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play translated text")
                        }
                    }
                }
            }
        }
    }
}
