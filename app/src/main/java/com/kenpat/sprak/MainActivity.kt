package com.kenpat.sprak

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kenpat.sprak.data.audio.AzureSpeechAudioCaptureController
import com.kenpat.sprak.data.config.SettingsBackedAzureConfigRepository
import com.kenpat.sprak.data.service.AndroidAudioPlaybackController
import com.kenpat.sprak.data.service.AzureRestConversationService
import com.kenpat.sprak.data.storage.DataStoreSettingsPersistence
import com.kenpat.sprak.data.storage.room.RoomConversationHistoryRepository
import com.kenpat.sprak.data.storage.room.RoomTranscriptArchiveRepository
import com.kenpat.sprak.data.storage.room.SprakDatabase
import com.kenpat.sprak.domain.ProcessConversationTurnUseCase
import com.kenpat.sprak.ui.screens.ArchiveViewModel
import com.kenpat.sprak.ui.screens.ConversationScreen
import com.kenpat.sprak.ui.screens.ConversationViewModel
import com.kenpat.sprak.ui.screens.TranscriptArchiveDetailScreen
import com.kenpat.sprak.ui.screens.TranscriptArchiveListScreen
import com.kenpat.sprak.ui.screens.settings.SettingsScreen
import com.kenpat.sprak.ui.screens.settings.SettingsViewModel
import com.kenpat.sprak.ui.theme.SprakTheme

/**
 * Main entry activity for the Språk app.
 *
 * It wires together the app-wide repositories, services, and view models,
 * then hosts the main conversation, archive, or settings screens.
 */
class MainActivity : ComponentActivity() {
    private val database by lazy { SprakDatabase.getInstance(applicationContext) }
    private val settingsPersistence by lazy { DataStoreSettingsPersistence.fromContext(applicationContext) }
    private val conversationHistoryRepository by lazy { RoomConversationHistoryRepository(database.transcriptSegmentDao()) }
    private val transcriptArchiveRepository by lazy { RoomTranscriptArchiveRepository(database.transcriptArchiveDao()) }
    private val azureConfigRepository by lazy { SettingsBackedAzureConfigRepository(settingsPersistence) }
    private val audioCaptureController by lazy { AzureSpeechAudioCaptureController(azureConfigRepository) }
    private val audioPlaybackController by lazy { AndroidAudioPlaybackController(applicationContext) }

    private val viewModel by lazy {
        ConversationViewModel(
            processTurnUseCase = ProcessConversationTurnUseCase(
                service = AzureRestConversationService(azureConfigRepository),
                audioPlaybackController = audioPlaybackController
            ),
            audioCaptureController = audioCaptureController,
            historyRepository = conversationHistoryRepository,
            settingsPersistence = settingsPersistence
        )
    }
    private val settingsViewModel by lazy { SettingsViewModel(persistence = settingsPersistence) }
    private val archiveViewModel by lazy { ArchiveViewModel(archiveRepository = transcriptArchiveRepository) }

    /**
     * Creates the Compose UI and binds the top-level navigation between the
     * conversation, archive, and settings screens.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        Log.i("SprakMainActivity", "onCreate start")
        super.onCreate(savedInstanceState)
        setContent {
            val state by viewModel.uiState.collectAsState()
            val settingsState by settingsViewModel.uiState.collectAsState()
            val archives by archiveViewModel.archives.collectAsState()
            var showSettings by remember { mutableStateOf(false) }
            var showArchive by remember { mutableStateOf(false) }
            var openArchiveId by remember { mutableStateOf<String?>(null) }
            val microphonePermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                viewModel.syncMicrophonePermission(granted)
                settingsViewModel.setMicrophonePermission(granted)
            }

            LaunchedEffect(settingsState.microphonePermissionGranted) {
                viewModel.syncMicrophonePermission(settingsState.microphonePermissionGranted)
            }

            LaunchedEffect(settingsState.isAzureConfigured) {
                viewModel.syncAzureConfigReady(settingsState.isAzureConfigured)
            }

            SprakTheme {
                Log.d("SprakMainActivity", "Compose content entered")
                when {
                    showArchive && openArchiveId == null -> {
                        TranscriptArchiveListScreen(
                            archives = archives,
                            onBack = { showArchive = false },
                            onOpenArchive = { openArchiveId = it }
                        )
                    }
                    openArchiveId != null -> {
                        val archive = archives.firstOrNull { it.id == openArchiveId }
                        if (archive != null) {
                            TranscriptArchiveDetailScreen(
                                archive = archive,
                                onBack = { openArchiveId = null },
                                onSpeakText = viewModel::speakText
                            )
                        } else {
                            openArchiveId = null
                        }
                    }
                    showSettings -> {
                        SettingsScreen(
                            state = settingsState,
                            availableSpeakers = state.availableSpeakers,
                            activeSpeaker = state.activeSpeaker,
                            speakerEditor = state.speakerEditor,
                            onPermissionResult = { granted ->
                                viewModel.syncMicrophonePermission(granted)
                                settingsViewModel.setMicrophonePermission(granted)
                            },
                            onAzureConfigSaved = settingsViewModel::updateAzureConfig,
                            onLanguagePairChanged = settingsViewModel::setLanguagePair,
                            onLanguageEnabledChanged = settingsViewModel::toggleEnabledLanguage,
                            onSpeakerLabelingEnabledChanged = { enabled ->
                                settingsViewModel.setSpeakerLabelingEnabled(enabled)
                                viewModel.setSpeakerLabelingEnabled(enabled)
                            },
                            onSpeakerSelected = viewModel::onSpeakerSelected,
                            onOpenCreateSpeaker = viewModel::openCreateSpeaker,
                            onOpenEditSpeaker = viewModel::openEditSpeaker,
                            onDeleteSpeaker = viewModel::deleteSelectedSpeaker,
                            onUpdateSpeakerDraft = viewModel::updateSpeakerDraft,
                            onDismissSpeakerEditor = viewModel::dismissSpeakerEditor,
                            onSaveSpeakerDraft = viewModel::saveSpeakerDraft,
                            onTranscriptionFontScaleChanged = settingsViewModel::setTranscriptionFontScale,
                            onDeveloperOptionsChanged = settingsViewModel::setDeveloperOptionsEnabled,
                            onBack = {
                                viewModel.reloadPersistedSettings()
                                showSettings = false
                            }
                        )
                    }
                    else -> {
                        ConversationScreen(
                            state = state,
                            onToggleListening = viewModel::onToggleListening,
                            onSpeakerSelected = viewModel::onSpeakerSelected,
                            onOutputModeChanged = viewModel::onOutputModeChanged,
                            onSourceLanguageChanged = viewModel::onSourceLanguageChanged,
                            onTargetLanguageChanged = viewModel::onTargetLanguageChanged,
                            onPushToTalkStart = viewModel::onPushToTalkStart,
                            onPushToTalkStop = viewModel::onPushToTalkStop,
                            onOpenArchive = { showArchive = true },
                            onOpenSettings = { showSettings = true },
                            onRequestMicrophonePermission = {
                                microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onSimulateTranscriptPartial = viewModel::simulateTranscriptPartial,
                            onSubmitDemoTurn = viewModel::submitDemoTurn,
                            onArchiveTranscript = {
                                archiveViewModel.archiveTranscript(state.segments, state.languagePair) {
                                    viewModel.clearTranscriptHistory()
                                }
                            },
                            onClearTranscript = viewModel::clearTranscriptHistory,
                            onShareTranscript = { shareTranscript(viewModel.transcriptExportText()) },
                            onSpeakText = viewModel::speakText,
                            showDeveloperOptions = settingsState.developerOptionsEnabled
                        )
                    }
                }
            }
        }
    }

    /** Starts a system share intent for the exported transcript text. */
    private fun shareTranscript(text: String) {
        Log.d("SprakMainActivity", "shareTranscript requested, length=${'$'}{text.length}")
        if (text.isBlank()) return

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Språk transcript")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "Share transcript"))
    }
}
