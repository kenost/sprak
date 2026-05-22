package com.kenpat.sprak.domain

import com.kenpat.sprak.data.model.ConversationUiState
import com.kenpat.sprak.data.model.AppLanguage
import com.kenpat.sprak.data.model.OutputMode
import com.kenpat.sprak.data.model.SessionMode
import com.kenpat.sprak.data.model.SpeakerPresets
import com.kenpat.sprak.data.model.TranscriptStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationStateMachineTest {
    private val machine = ConversationStateMachine()

    @Test
    fun toggleListening_requiresPermission() {
        val next = machine.toggleListening(ConversationUiState())
        assertFalse(next.isListening)
        assertEquals("Microphone permission required", next.statusMessage)
    }

    @Test
    fun toggleListening_startsListeningWhenPermissionGranted() {
        val next = machine.toggleListening(ConversationUiState(microphonePermissionGranted = true))
        assertTrue(next.isListening)
        assertEquals("Listening for Spkr 1", next.statusMessage)
    }

    @Test
    fun selectSpeaker_updatesActiveSpeaker() {
        val next = machine.selectSpeaker(
            ConversationUiState(microphonePermissionGranted = true),
            SpeakerPresets.speaker2
        )
        assertEquals(SpeakerPresets.speaker2, next.activeSpeaker)
    }

    @Test
    fun outputMode_changes() {
        val next = machine.setOutputMode(ConversationUiState(), OutputMode.TEXT_AND_SPEECH)
        assertEquals(OutputMode.TEXT_AND_SPEECH, next.outputMode)
    }

    @Test
    fun languagePair_changesWhenLanguagesDiffer() {
        val next = machine.setLanguagePair(
            ConversationUiState(),
            source = AppLanguage.THAI,
            target = AppLanguage.SWEDISH
        )

        assertEquals(AppLanguage.THAI, next.languagePair.source)
        assertEquals(AppLanguage.SWEDISH, next.languagePair.target)
        assertEquals("Thai → Swedish", next.statusMessage)
    }

    @Test
    fun languagePair_rejectsSameLanguage() {
        val next = machine.setLanguagePair(
            ConversationUiState(),
            source = AppLanguage.THAI,
            target = AppLanguage.THAI
        )

        assertEquals(AppLanguage.ENGLISH, next.languagePair.target)
        assertEquals("Choose two different languages", next.statusMessage)
    }

    @Test
    fun pushToTalk_startAndStop() {
        val started = machine.startPushToTalk(ConversationUiState(microphonePermissionGranted = true))
        assertTrue(started.isSpeaking)
        val stopped = machine.stopPushToTalk(started)
        assertFalse(stopped.isSpeaking)
        assertEquals("Stopped", stopped.statusMessage)
    }

    @Test
    fun liveTranscript_updatesAndClears() {
        val partial = machine.upsertLiveTranscript(
            state = ConversationUiState(microphonePermissionGranted = true),
            mode = SessionMode.LISTEN,
            speaker = SpeakerPresets.speaker1,
            sourceText = "sa",
            status = TranscriptStatus.PARTIAL
        )

        assertEquals("sa", partial.liveTranscript?.sourceText)
        assertEquals(TranscriptStatus.PARTIAL, partial.liveTranscript?.status)

        val cleared = machine.clearLiveTranscript(partial)
        assertNull(cleared.liveTranscript)
    }

    @Test
    fun liveTranscript_headingLabel_defaultsToSpeakerLabel() {
        val next = machine.upsertLiveTranscript(
            state = ConversationUiState(microphonePermissionGranted = true),
            mode = SessionMode.LISTEN,
            speaker = SpeakerPresets.speaker2,
            sourceText = "hello",
            status = TranscriptStatus.FINAL
        )

        assertEquals("Spkr 2", next.liveTranscript?.headingSpeakerLabel)
    }
}
