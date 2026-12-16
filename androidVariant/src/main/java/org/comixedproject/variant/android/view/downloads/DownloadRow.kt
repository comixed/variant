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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.download.DownloadItem
import org.comixedproject.variant.download.DownloadStatus
import org.comixedproject.variant.model.catalog.CatalogPublication
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.download_cancel
import org.comixedproject.variant.resources.download_progress
import org.comixedproject.variant.resources.download_remove
import org.comixedproject.variant.resources.download_retry
import org.comixedproject.variant.resources.download_start
import org.comixedproject.variant.resources.download_status_cancelled
import org.comixedproject.variant.resources.download_status_completed
import org.comixedproject.variant.resources.download_status_downloading
import org.comixedproject.variant.resources.download_status_failed
import org.comixedproject.variant.resources.download_status_queued
import org.comixedproject.variant.resources.download_unknown_size

@Composable
fun DownloadRow(
  download: DownloadItem,
  onStart: () -> Unit,
  onCancel: () -> Unit,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = download.publication.title ?: download.destinationFilename,
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = download.catalogName,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Text(
        text = stringResource(download.status.stringResource()),
        style = MaterialTheme.typography.labelLarge,
      )

      if (download.status == DownloadStatus.DOWNLOADING) {
        val progress =
          download.totalBytes
            ?.takeIf { it > 0 }
            ?.let { (download.downloadedBytes.toFloat() / it).coerceIn(0f, 1f) }

        if (progress == null) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        } else {
          LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }

        Text(
          text =
            stringResource(
              MR.strings.download_progress,
              download.downloadedBytes.formatBytes(),
              download.totalBytes?.formatBytes() ?: stringResource(MR.strings.download_unknown_size),
            ),
          style = MaterialTheme.typography.bodySmall,
        )
      }

      download.errorMessage?.let {
        Text(
          it,
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodySmall,
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        when (download.status) {
          DownloadStatus.QUEUED,
          DownloadStatus.FAILED,
          DownloadStatus.CANCELLED -> {
            Button(onClick = onStart) {
              Text(
                stringResource(
                  if (download.status == DownloadStatus.QUEUED) {
                    MR.strings.download_start
                  } else {
                    MR.strings.download_retry
                  }
                )
              )
            }
          }
          DownloadStatus.DOWNLOADING -> {
            OutlinedButton(onClick = onCancel) { Text(stringResource(MR.strings.download_cancel)) }
          }
          DownloadStatus.COMPLETED -> Unit
        }

        OutlinedButton(onClick = onRemove) { Text(stringResource(MR.strings.download_remove)) }
      }
    }
  }
}

private fun DownloadStatus.stringResource() =
  when (this) {
    DownloadStatus.QUEUED -> MR.strings.download_status_queued
    DownloadStatus.DOWNLOADING -> MR.strings.download_status_downloading
    DownloadStatus.COMPLETED -> MR.strings.download_status_completed
    DownloadStatus.FAILED -> MR.strings.download_status_failed
    DownloadStatus.CANCELLED -> MR.strings.download_status_cancelled
  }

private fun Long.formatBytes(): String {
  if (this < 1024) return "$this B"
  val units = listOf("KB", "MB", "GB", "TB")
  var value = toDouble() / 1024.0
  var unit = 0
  while (value >= 1024 && unit < units.lastIndex) {
    value /= 1024.0
    unit++
  }
  return "%.1f %s".format(value, units[unit])
}

@Preview(showBackground = true, widthDp = 600)
@Composable
private fun DownloadRowPreview() {
  VariantTheme {
    DownloadRow(
      download =
        DownloadItem(
          id = "preview-download",
          catalogId = "preview-catalog",
          catalogName = "Example Comics",
          publication = CatalogPublication(title = "The Amazing Adventures"),
          acquisitionUrl = "https://example.com/comic.cbz",
          mediaType = "application/vnd.comicbook+zip",
          destinationFilename = "amazing-adventures.cbz",
          status = DownloadStatus.DOWNLOADING,
          downloadedBytes = 512_000,
          totalBytes = 1_024_000,
          createdAt = 0,
          updatedAt = 0,
        ),
      onStart = {},
      onCancel = {},
      onRemove = {},
      modifier = Modifier.padding(16.dp),
    )
  }
}
