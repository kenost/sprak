package com.kenpat.sprak.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.unit.dp
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.ConversationUiState
import com.kenpat.sprak.data.model.OutputMode
import com.kenpat.sprak.data.model.SpeakerRole
import com.kenpat.sprak.data.model.TranscriptSegment

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    state: ConversationUiState,
    onToggleListening: () -> Unit,
    onSpeakerSelected: (com.kenpat.sprak.data.model.SpeakerTag) -> Unit,
    onOutputModeChanged: (OutputMode) -> Unit,
    onSourceLanguageChanged: (AppLanguage) -> Unit,
    onTargetLanguageChanged: (AppLanguage) -> Unit,
    onPushToTalkStart: () -> Unit,
    onPushToTalkStop: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestMicrophonePermission: () -> Unit,
    onOpenCreateSpeaker: () -> Unit,
    onOpenEditSpeaker: () -> Unit,
    onDeleteSpeaker: () -> Unit,
    onUpdateSpeakerDraft: (String) -> Unit,
    onDismissSpeakerEditor: () -> Unit,
    onSaveSpeakerDraft: () -> Unit,
    onSimulateTranscriptPartial: (String) -> Unit,
    onSubmitDemoTurn: (String) -> Unit,
    onClearTranscript: () -> Unit,
    onShareTranscript: () -> Unit
) {
    var demoText by remember { mutableStateOf("") }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Språk", style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = onOpenSettings) { Text("Settings") }
            }
            Text("${state.languagePair.source.label} → ${state.languagePair.target.label}")
            Text(state.statusMessage, style = MaterialTheme.typography.bodyMedium)

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Languages", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LanguageDropdown(
                            label = "Remote speech",
                            selected = state.languagePair.source,
                            onSelected = onSourceLanguageChanged,
                            modifier = Modifier.weight(1f)
                        )
                        LanguageDropdown(
                            label = "My language",
                            selected = state.languagePair.target,
                            onSelected = onTargetLanguageChanged,
                            modifier = Modifier.weight(1f)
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

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Speakers", style = MaterialTheme.typography.titleMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.availableSpeakers.forEach { speaker ->
                            AssistChip(
                                onClick = { onSpeakerSelected(speaker) },
                                label = {
                                    Text(
                                        if (speaker.id == state.activeSpeaker.id) {
                                            "${speaker.label} ✓"
                                        } else {
                                            speaker.label
                                        }
                                    )
                                }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onOpenCreateSpeaker) { Text("Add speaker") }
                        TextButton(onClick = onOpenEditSpeaker) { Text("Edit selected") }
                        TextButton(
                            onClick = onDeleteSpeaker,
                            enabled = state.activeSpeaker.role == SpeakerRole.CUSTOM
                        ) { Text("Delete selected") }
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
                        Text("Live transcript · ${live.speaker.label}", style = MaterialTheme.typography.titleMedium)
                        Text(live.sourceText, style = MaterialTheme.typography.bodyLarge)
                        Text(live.status.name.lowercase(), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Transcript simulator", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = demoText,
                        onValueChange = { demoText = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Enter source text") }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSimulateTranscriptPartial(demoText) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Partial")
                        }
                        Button(
                            onClick = {
                                onSubmitDemoTurn(demoText)
                                demoText = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Finalize")
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onToggleListening,
                    enabled = state.microphonePermissionGranted && state.azureConfigReady,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (state.isListening) "Stop listening" else "Start listening")
                }
                Button(
                    onClick = { if (state.isSpeaking) onPushToTalkStop() else onPushToTalkStart() },
                    enabled = state.microphonePermissionGranted && state.azureConfigReady,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (state.isSpeaking) "Stop speaking" else "Push to talk")
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Transcript", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = onShareTranscript,
                        enabled = state.segments.isNotEmpty()
                    ) { Text("Share") }
                    TextButton(
                        onClick = onClearTranscript,
                        enabled = state.segments.isNotEmpty() || state.liveTranscript != null
                    ) { Text("Clear") }
                }
            }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.segments) { segment -> SegmentCard(segment) }
            }
        }
    }

    state.speakerEditor?.takeIf { it.isVisible }?.let { editor ->
        AlertDialog(
            onDismissRequest = onDismissSpeakerEditor,
            confirmButton = {
                Button(onClick = onSaveSpeakerDraft) {
                    Text(if (editor.mode.name == "CREATE") "Create" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissSpeakerEditor) {
                    Text("Cancel")
                }
            },
            title = {
                Text(if (editor.mode.name == "CREATE") "Add speaker" else "Edit speaker")
            },
            text = {
                OutlinedTextField(
                    value = editor.label,
                    onValueChange = onUpdateSpeakerDraft,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Speaker name") }
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageDropdown(
    label: String,
    selected: AppLanguage,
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
            AppLanguage.entries.forEach { language ->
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

@Composable
private fun SegmentCard(segment: TranscriptSegment) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(segment.speaker.label, style = MaterialTheme.typography.labelLarge)
            Text(segment.sourceText, style = MaterialTheme.typography.bodyLarge)
            Text(segment.translatedText, style = MaterialTheme.typography.bodyMedium)
            Text(segment.status.name.lowercase(), style = MaterialTheme.typography.labelSmall)
        }
    }
}
