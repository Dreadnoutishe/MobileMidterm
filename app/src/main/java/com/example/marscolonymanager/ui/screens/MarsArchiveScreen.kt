package com.example.marscolonymanager.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import com.example.marscolonymanager.model.MarsPhoto
import com.example.marscolonymanager.ui.components.ColonyPanel
import com.example.marscolonymanager.ui.theme.MarsOrange
import com.example.marscolonymanager.ui.theme.SpaceOutline
import com.example.marscolonymanager.ui.theme.SpaceSurface
import com.example.marscolonymanager.ui.theme.SpaceSurfaceVariant
import com.example.marscolonymanager.ui.theme.TextSecondary
import com.example.marscolonymanager.viewmodel.MarsArchiveUiState
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun MarsArchiveScreen(
    state: MarsArchiveUiState,
    onReload: () -> Unit,
    onOpenPhoto: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "archive_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Mars rover panoramas", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Images and records from NASA’s Image and Video Library.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                if (state is MarsArchiveUiState.Success && state.photos.isNotEmpty()) {
                    OutlinedButton(onClick = onReload) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Refresh", modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }

        when (state) {
            MarsArchiveUiState.Loading -> item(key = "archive_loading") {
                ColonyPanel(Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 3.dp)
                        Text("Loading NASA images…", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            is MarsArchiveUiState.Error -> item(key = "archive_error") {
                ArchiveNotice("Couldn’t load the archive", state.message, onReload)
            }

            is MarsArchiveUiState.Success -> {
                if (state.photos.isEmpty()) {
                    item(key = "archive_empty") {
                        ArchiveNotice("No images found", "NASA returned an empty list for Mars rover panoramas.", onReload)
                    }
                }
                items(state.photos, key = { "photo_${it.id}" }) { photo ->
                    MarsPhotoCard(photo, onOpen = { onOpenPhoto(photo.id) })
                }
            }
        }
    }
}

@Composable
private fun ArchiveNotice(title: String, message: String, onRetry: () -> Unit) {
    ColonyPanel(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Button(onClick = onRetry) { Text("Try again") }
    }
}

@Composable
private fun MarsPhotoCard(photo: MarsPhoto, onOpen: () -> Unit) {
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
                        description,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onOpen) {
                    Text("View on NASA")
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MarsOrange,
                        modifier = Modifier.padding(start = 6.dp).size(16.dp)
                    )
                }
            }
        }
    }
}
