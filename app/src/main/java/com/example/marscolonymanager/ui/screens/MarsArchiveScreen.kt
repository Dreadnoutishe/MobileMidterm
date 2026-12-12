package com.example.marscolonymanager.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.marscolonymanager.background.ArchiveRefreshProgress
import com.example.marscolonymanager.model.MarsPhoto
import com.example.marscolonymanager.ui.components.ColonyPanel
import com.example.marscolonymanager.ui.theme.CriticalColor
import com.example.marscolonymanager.ui.theme.MarsOrange
import com.example.marscolonymanager.ui.theme.SpaceOutline
import com.example.marscolonymanager.ui.theme.SpaceSurface
import com.example.marscolonymanager.ui.theme.SpaceSurfaceVariant
import com.example.marscolonymanager.ui.theme.TextSecondary
import com.example.marscolonymanager.viewmodel.MarsArchiveUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun MarsArchiveScreen(
    state: MarsArchiveUiState,
    signedIn: Boolean,
    savedPhotoIds: Set<String>,
    notebookBusy: Boolean,
    onRefresh: () -> Unit,
    onOpenPhoto: (String) -> Unit,
    onNotebook: () -> Unit,
    onSave: (MarsPhoto) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "archive_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Mars rover panoramas", style = MaterialTheme.typography.headlineMedium)
                Text("Images and records from NASA’s Image and Video Library.",
                    style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRefresh, enabled = state.progress == ArchiveRefreshProgress.Idle) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(if (state.error != null) "Try again" else "Refresh", modifier = Modifier.padding(start = 6.dp))
                    }
                    TextButton(onClick = onNotebook) {
                        Text(if (signedIn) "Field Notebook" else "Sign in to save")
                    }
                }
                state.lastRefresh?.let { timestamp ->
                    val updated = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
                    Text("Last updated $updated", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                when (state.progress) {
                    ArchiveRefreshProgress.Queued -> Text(
                        "Refresh queued. It will run when a connection is available.",
                        style = MaterialTheme.typography.bodyMedium, color = TextSecondary
                    )
                    ArchiveRefreshProgress.Running -> {
                        Text("Fetching records from NASA…", color = TextSecondary)
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    ArchiveRefreshProgress.Idle -> if (state.readingCache) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
            }
        }
        state.error?.let { error ->
            item(key = "archive_error") {
                ColonyPanel(Modifier.fillMaxWidth()) {
                    Text(if (state.photos.isNotEmpty()) "Showing the saved archive" else "Couldn’t load the archive",
                        style = MaterialTheme.typography.titleMedium)
                    Text(error, color = CriticalColor)
                }
            }
        }
        if (state.photos.isEmpty() && state.progress == ArchiveRefreshProgress.Idle &&
            !state.readingCache && state.error == null) {
            item(key = "archive_empty") {
                ColonyPanel(Modifier.fillMaxWidth()) {
                    Text("No panoramas available", style = MaterialTheme.typography.titleMedium)
                    Text("Use Refresh to check NASA for imagery.", color = TextSecondary)
                }
            }
        }
        items(state.photos, key = { "photo_${it.id}" }) { photo ->
            MarsPhotoCard(photo, onOpen = { onOpenPhoto(photo.id) }, actions = {
                if (signedIn) {
                    val saved = photo.id in savedPhotoIds
                    TextButton(
                        onClick = { if (saved) onNotebook() else onSave(photo) },
                        enabled = saved || !notebookBusy
                    ) {
                        Icon(
                            if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null, modifier = Modifier.size(18.dp)
                        )
                        Text(if (saved) "Saved" else "Save", modifier = Modifier.padding(start = 4.dp))
                    }
                }
            })
        }
    }
}

@Composable
internal fun MarsPhotoCard(
    photo: MarsPhoto,
    onOpen: () -> Unit,
    actions: @Composable () -> Unit = {},
    footer: @Composable ColumnScope.() -> Unit = {}
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SpaceSurface,
        border = BorderStroke(1.dp, SpaceOutline)
    ) {
        Column {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(2f).background(SpaceSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(32.dp)
                )
                photo.thumbnailUrl?.let { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = photo.title,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(photo.title, style = MaterialTheme.typography.titleMedium)
                val date = photo.date?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                Text(
                    listOfNotNull(photo.credit, date).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                photo.description?.let { description ->
                    Text(
                        description, style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3, overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onOpen) {
                        Text("View on NASA")
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = MarsOrange,
                            modifier = Modifier.padding(start = 6.dp).size(16.dp)
                        )
                    }
                    actions()
                }
                footer()
            }
        }
    }
}
