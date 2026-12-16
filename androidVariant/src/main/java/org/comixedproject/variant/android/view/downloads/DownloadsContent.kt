/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

package org.comixedproject.variant.android.view.downloads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.download.DownloadItem
import org.comixedproject.variant.download.DownloadStatus
import org.comixedproject.variant.model.catalog.CatalogPublication
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.downloads_empty_description
import org.comixedproject.variant.resources.downloads_empty_title
import org.comixedproject.variant.resources.downloads_refresh
import org.comixedproject.variant.resources.downloads_section_completed
import org.comixedproject.variant.resources.downloads_section_in_progress
import org.comixedproject.variant.resources.downloads_section_needs_attention
import org.comixedproject.variant.resources.downloads_title
import org.comixedproject.variant.viewmodel.DownloadsState

@Composable
fun DownloadsContent(
  state: DownloadsState,
  onRefresh: () -> Unit,
  onStart: (String) -> Unit,
  onCancel: (String) -> Unit,
  onRemove: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxSize().padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = stringResource(MR.strings.downloads_title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.weight(1f),
      )
      IconButton(onClick = onRefresh) {
        Icon(
          Icons.Outlined.Refresh,
          contentDescription = stringResource(MR.strings.downloads_refresh),
        )
      }
    }

    state.error?.let {
      Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }

    if (state.downloads.isEmpty()) {
      Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          stringResource(MR.strings.downloads_empty_title),
          style = MaterialTheme.typography.titleLarge,
        )
        Text(
          stringResource(MR.strings.downloads_empty_description),
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(top = 8.dp),
        )
      }
    } else {
      Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        DownloadSection(
          title = stringResource(MR.strings.downloads_section_in_progress),
          downloads =
            state.downloads.filter {
              it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
            },
          onStart = onStart,
          onCancel = onCancel,
          onRemove = onRemove,
        )
        DownloadSection(
          title = stringResource(MR.strings.downloads_section_completed),
          downloads = state.downloads.filter { it.status == DownloadStatus.COMPLETED },
          onStart = onStart,
          onCancel = onCancel,
          onRemove = onRemove,
        )
        DownloadSection(
          title = stringResource(MR.strings.downloads_section_needs_attention),
          downloads =
            state.downloads.filter {
              it.status == DownloadStatus.FAILED || it.status == DownloadStatus.CANCELLED
            },
          onStart = onStart,
          onCancel = onCancel,
          onRemove = onRemove,
        )
      }
    }
  }
}

@Composable
private fun DownloadSection(
  title: String,
  downloads: List<DownloadItem>,
  onStart: (String) -> Unit,
  onCancel: (String) -> Unit,
  onRemove: (String) -> Unit,
) {
  if (downloads.isEmpty()) return

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(title, style = MaterialTheme.typography.titleLarge)
    downloads.forEach { download ->
      DownloadRow(
        download = download,
        onStart = { onStart(download.id) },
        onCancel = { onCancel(download.id) },
        onRemove = { onRemove(download.id) },
      )
    }
  }
}

@Preview(showBackground = true, widthDp = 700, heightDp = 900)
@Composable
private fun DownloadsContentPreview() {
  val downloads =
    listOf(
      DownloadItem(
        id = "queued",
        catalogId = "catalog",
        catalogName = "Example Comics",
        publication = CatalogPublication(title = "The Amazing Adventures"),
        acquisitionUrl = "https://example.com/one.cbz",
        mediaType = "application/vnd.comicbook+zip",
        destinationFilename = "one.cbz",
        status = DownloadStatus.QUEUED,
        createdAt = 3,
        updatedAt = 3,
      ),
      DownloadItem(
        id = "active",
        catalogId = "catalog",
        catalogName = "Example Comics",
        publication = CatalogPublication(title = "Space Explorers"),
        acquisitionUrl = "https://example.com/two.cbz",
        mediaType = "application/vnd.comicbook+zip",
        destinationFilename = "two.cbz",
        status = DownloadStatus.DOWNLOADING,
        downloadedBytes = 512_000,
        totalBytes = 1_024_000,
        createdAt = 2,
        updatedAt = 2,
      ),
      DownloadItem(
        id = "failed",
        catalogId = "catalog",
        catalogName = "Example Comics",
        publication = CatalogPublication(title = "Mystery Tales"),
        acquisitionUrl = "https://example.com/three.cbz",
        mediaType = "application/vnd.comicbook+zip",
        destinationFilename = "three.cbz",
        status = DownloadStatus.FAILED,
        errorMessage = "The server returned an error.",
        createdAt = 1,
        updatedAt = 1,
      ),
    )

  VariantTheme {
    DownloadsContent(
      state = DownloadsState(downloads = downloads),
      onRefresh = {},
      onStart = {},
      onCancel = {},
      onRemove = {},
      modifier = Modifier,
    )
  }
}
