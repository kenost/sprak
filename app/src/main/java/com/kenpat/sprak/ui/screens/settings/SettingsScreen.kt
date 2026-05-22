package com.kenpat.sprak.ui.screens.settings

import android.Manifest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.kenpat.sprak.data.config.AzureConfig
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.SpeakerEditorState
import com.kenpat.sprak.data.model.SpeakerRole
import com.kenpat.sprak.data.model.SpeakerTag

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    availableSpeakers: List<SpeakerTag>,
    activeSpeaker: SpeakerTag,
    speakerEditor: SpeakerEditorState?,
    onPermissionResult: (Boolean) -> Unit,
    onAzureConfigSaved: (AzureConfig) -> Unit,
    onLanguagePairChanged: (AppLanguage, AppLanguage) -> Unit,
    onLanguageEnabledChanged: (AppLanguage, Boolean) -> Unit,
    onSpeakerLabelingEnabledChanged: (Boolean) -> Unit,
    onSpeakerSelected: (SpeakerTag) -> Unit,
    onOpenCreateSpeaker: () -> Unit,
    onOpenEditSpeaker: () -> Unit,
    onDeleteSpeaker: () -> Unit,
    onUpdateSpeakerDraft: (String) -> Unit,
    onDismissSpeakerEditor: () -> Unit,
    onSaveSpeakerDraft: () -> Unit,
    onTranscriptionFontScaleChanged: (Float) -> Unit,
    onDeveloperOptionsChanged: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val microphonePermission = rememberPermissionState(Manifest.permission.RECORD_AUDIO)
    var speechKey by remember(state.azureConfig.speechKey) { mutableStateOf(state.azureConfig.speechKey) }
    var speechRegion by remember(state.azureConfig.speechRegion) { mutableStateOf(state.azureConfig.speechRegion) }
    var translatorKey by remember(state.azureConfig.translatorKey) { mutableStateOf(state.azureConfig.translatorKey) }
    var translatorRegion by remember(state.azureConfig.translatorRegion) { mutableStateOf(state.azureConfig.translatorRegion) }

    LaunchedEffect(microphonePermission.status.isGranted) { onPermissionResult(microphonePermission.status.isGranted) }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Settings", style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f))
            TextButton(onClick = onBack, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)) { Text("Back", color = Color.White, maxLines = 1) }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Azure configuration", style = MaterialTheme.typography.titleMedium)
                Text(if (state.isAzureConfigured) "Azure is configured" else "Azure is not configured yet")
                if (!state.isAzureConfigured && state.missingAzureFields.isNotEmpty()) Text("Missing: ${state.missingAzureFields.joinToString()}", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(value = speechKey, onValueChange = { speechKey = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Speech key") }, visualTransformation = PasswordVisualTransformation())
                OutlinedTextField(value = speechRegion, onValueChange = { speechRegion = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Speech region") })
                OutlinedTextField(value = translatorKey, onValueChange = { translatorKey = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Translator key") }, visualTransformation = PasswordVisualTransformation())
                OutlinedTextField(value = translatorRegion, onValueChange = { translatorRegion = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Translator region") })
                Button(onClick = { onAzureConfigSaved(AzureConfig(speechKey.trim(), speechRegion.trim(), translatorKey.trim(), translatorRegion.trim())) }) { Text("Save Azure config") }
                if (state.saveStatusMessage.isNotBlank()) Text(state.saveStatusMessage, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Languages", style = MaterialTheme.typography.titleMedium)
                Text("Enable the languages you want available in the source and target pickers.")
                state.availableLanguages.forEach { language ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(language.label)
                        Checkbox(
                            checked = language in state.enabledLanguages,
                            onCheckedChange = { checked -> onLanguageEnabledChanged(language, checked) }
                        )
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Transcription", style = MaterialTheme.typography.titleMedium)
                Text("Font size affects transcript chips in the conversation view.")
                LanguageDropdown(
                    label = "Source language",
                    selected = state.languagePair.source,
                    options = state.enabledLanguages.toList(),
                    onSelected = { onLanguagePairChanged(it, state.languagePair.target) }
                )
                LanguageDropdown(
                    label = "Target language",
                    selected = state.languagePair.target,
                    options = state.enabledLanguages.filter { it != state.languagePair.source },
                    onSelected = { onLanguagePairChanged(state.languagePair.source, it) }
                )
                Slider(
                    value = state.transcriptionFontScale,
                    onValueChange = { onTranscriptionFontScaleChanged(it) },
                    valueRange = 0.85f..1.5f,
                    steps = 12
                )
                Text("${(state.transcriptionFontScale * 100).toInt()}%")
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Speaker settings", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(
                        checked = state.speakerLabelingEnabled,
                        onCheckedChange = onSpeakerLabelingEnabledChanged
                    )
                    Text("Enable speaker labeling")
                }
                if (state.speakerLabelingEnabled) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        availableSpeakers.forEach { speaker ->
                            AssistChip(
                                onClick = { onSpeakerSelected(speaker) },
                                label = {
                                    Text(
                                        if (speaker.id == activeSpeaker.id) "${speaker.label} ✓" else speaker.label,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onOpenCreateSpeaker) { Text("Add") }
                        TextButton(onClick = onOpenEditSpeaker) { Text("Edit") }
                        TextButton(
                            onClick = onDeleteSpeaker,
                            enabled = activeSpeaker.role == SpeakerRole.CUSTOM
                        ) { Text("Del") }
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Permissions", style = MaterialTheme.typography.titleMedium)
                Text(if (state.microphonePermissionGranted) "Microphone permission granted" else "Microphone permission required")
                if (!state.microphonePermissionGranted) Button(onClick = { microphonePermission.launchPermissionRequest() }) { Text("Grant microphone permission") }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Developer options", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(checked = state.developerOptionsEnabled, onCheckedChange = onDeveloperOptionsChanged)
                    Text("Show transcript simulator")
                }
            }
        }
    }

    speakerEditor?.takeIf { it.isVisible }?.let { editor ->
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

@Composable
private fun LanguageDropdown(
    label: String,
    selected: AppLanguage,
    options: List<AppLanguage>,
    onSelected: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Button(
            onClick = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth(),
            enabled = options.isNotEmpty()
        ) {
            Text(if (options.isNotEmpty()) selected.label else "No languages enabled")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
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
