/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License,
 * or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

package org.comixedproject.variant.viewmodel

import com.rickclephas.kmp.nativecoroutines.NativeCoroutinesState
import com.rickclephas.kmp.observableviewmodel.MutableStateFlow
import com.rickclephas.kmp.observableviewmodel.ViewModel
import com.rickclephas.kmp.observableviewmodel.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.comixedproject.variant.download.DownloadItem
import org.comixedproject.variant.download.DownloadService
import org.comixedproject.variant.download.DownloadStatus
import org.comixedproject.variant.model.catalog.CatalogPublication

data class DownloadsState(
  val downloads: List<DownloadItem> = emptyList(),
  val error: String? = null,
)

class DownloadsViewModel(private val downloadService: DownloadService) : ViewModel() {

  private val _state = MutableStateFlow(viewModelScope, DownloadsState())

  @NativeCoroutinesState val state: StateFlow<DownloadsState> = _state.asStateFlow()

  private val downloadJobs = mutableMapOf<String, Job>()

  init {
    refresh()
  }

  fun refresh() {
    _state.value = _state.value.copy(downloads = downloadService.getAll(), error = null)
  }

  fun reconcileCompletedDownloads() {
    viewModelScope.launch {
      val downloads =
        withContext(Dispatchers.Default) { downloadService.reconcileCompletedDownloads() }

      _state.value = _state.value.copy(downloads = downloads, error = null)
    }
  }

  fun queueAndStart(catalogId: String, publication: CatalogPublication): DownloadItem? {
    return try {
      val record = downloadService.queue(catalogId, publication)
      updateDownload(record)
      _state.value = _state.value.copy(error = null)
      start(record.id)
      record
    } catch (exception: Exception) {
      _state.value = _state.value.copy(error = exception.message ?: "Unable to queue download")
      null
    }
  }

  fun start(downloadId: String) {
    if (downloadJobs[downloadId]?.isActive == true) return

    val record = downloadService.getAll().firstOrNull { it.id == downloadId } ?: return
    if (
      record.status !in
        setOf(DownloadStatus.QUEUED, DownloadStatus.FAILED, DownloadStatus.CANCELLED)
    )
      return

    val job =
      viewModelScope.launch {
        try {
          withContext(Dispatchers.Default) {
            downloadService.download(downloadId) { updated ->
              viewModelScope.launch { updateDownload(updated) }
            }
          }
          refresh()
        } catch (exception: CancellationException) {
          refresh()
          throw exception
        } catch (exception: Exception) {
          _state.value = _state.value.copy(error = exception.message ?: "Unable to start download")
          refresh()
        } finally {
          downloadJobs.remove(downloadId)
        }
      }

    downloadJobs[downloadId] = job
  }

  fun cancel(downloadId: String) {
    downloadJobs[downloadId]?.cancel()
  }

  fun remove(downloadId: String) {
    if (downloadJobs[downloadId]?.isActive == true) return

    try {
      downloadService.remove(downloadId)
      refresh()
    } catch (exception: Exception) {
      _state.value = _state.value.copy(error = exception.message ?: "Unable to remove download")
    }
  }

  private fun updateDownload(record: DownloadItem) {
    val downloads = _state.value.downloads.toMutableList()
    val index = downloads.indexOfFirst { it.id == record.id }

    if (index == -1) {
      downloads.add(record)
    } else {
      downloads[index] = record
    }

    _state.value = _state.value.copy(downloads = downloads.sortedByDescending { it.createdAt })
  }
}
