package com.kenpat.sprak.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kenpat.sprak.data.model.TranscriptArchive
import com.kenpat.sprak.data.model.TranscriptSegment
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TranscriptArchiveListScreen(
    archives: List<TranscriptArchive>,
    onBack: () -> Unit,
    onOpenArchive: (String) -> Unit
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Archive", style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth(0.78f))
                TextButton(onClick = onBack, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)) {
                    Text("Back", maxLines = 1)
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(archives, key = { it.id }) { archive ->
                    val timestamp = remember(archive.archivedAtMillis) {
                        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(archive.archivedAtMillis))
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenArchive(archive.id) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(archive.name, style = MaterialTheme.typography.titleMedium)
                            Text("$timestamp · ${archive.languagePair.source.label} → ${archive.languagePair.target.label}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TranscriptArchiveDetailScreen(
    archive: TranscriptArchive,
    onBack: () -> Unit,
    onSpeakText: (String, com.kenpat.sprak.data.model.AppLanguage) -> Unit
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(archive.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth(0.78f))
                TextButton(onClick = onBack, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)) {
                    Text("Back", maxLines = 1)
                }
            }
            TranscriptSegmentsList(segments = archive.segments, onSpeakText = onSpeakText)
        }
    }
}

@Composable
fun TranscriptSegmentsList(
    segments: List<TranscriptSegment>,
    onSpeakText: (String, com.kenpat.sprak.data.model.AppLanguage) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(segments, key = { it.id }) { segment ->
            SegmentCard(
                segment = segment,
                onSpeakSource = { onSpeakText(segment.sourceText, segment.sourceLanguage) },
                onSpeakTranslated = { onSpeakText(segment.translatedText, segment.targetLanguage) }
            )
        }
    }
}
