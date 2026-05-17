package com.kenpat.sprak.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kenpat.sprak.data.model.LanguagePair
import com.kenpat.sprak.data.model.TranscriptArchive
import com.kenpat.sprak.data.model.TranscriptSegment
import com.kenpat.sprak.data.storage.TranscriptArchiveRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class ArchiveViewModel(
    private val archiveRepository: TranscriptArchiveRepository
) : ViewModel() {
    private val _archives = MutableStateFlow<List<TranscriptArchive>>(emptyList())
    val archives: StateFlow<List<TranscriptArchive>> = _archives.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _archives.value = archiveRepository.loadArchives()
        }
    }

    fun archiveTranscript(
        segments: List<TranscriptSegment>,
        languagePair: LanguagePair,
        onArchived: () -> Unit = {}
    ) {
        if (segments.isEmpty()) return
        val first = segments.first()
        val name = "${formatTimestamp(first.timestampMillis)} · ${languagePair.source.label.take(2)}-${languagePair.target.label.take(2)}"
        val archive = TranscriptArchive(
            id = UUID.randomUUID().toString(),
            name = name,
            archivedAtMillis = System.currentTimeMillis(),
            languagePair = languagePair,
            segments = segments
        )
        viewModelScope.launch {
            archiveRepository.saveArchive(archive)
            refresh()
            onArchived()
        }
    }

    fun archiveById(id: String): TranscriptArchive? = _archives.value.firstOrNull { it.id == id }

    private fun formatTimestamp(timestampMillis: Long): String {
        return java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(timestampMillis))
    }
}
