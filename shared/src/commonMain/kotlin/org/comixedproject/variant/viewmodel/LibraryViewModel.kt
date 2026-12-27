/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2025, The ComiXed Project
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

package org.comixedproject.variant.viewmodel

import com.rickclephas.kmp.nativecoroutines.NativeCoroutinesState
import com.rickclephas.kmp.observableviewmodel.MutableStateFlow
import com.rickclephas.kmp.observableviewmodel.ViewModel
import com.rickclephas.kmp.observableviewmodel.coroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.comixedproject.variant.adaptor.ArchiveAPI
import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.platform.Log
import org.comixedproject.variant.storage.LibraryStorage

private const val TAG = "LibraryViewModel"

class LibraryViewModel(private val libraryStorage: LibraryStorage) : ViewModel() {
  private val libraryScanMutex = Mutex()

  private val _comicBookList = MutableStateFlow<List<ComicBook>>(viewModelScope, emptyList())

  @NativeCoroutinesState
  val comicBookList: StateFlow<List<ComicBook>> = _comicBookList.asStateFlow()

  private val _loading = MutableStateFlow<Boolean>(viewModelScope, false)

  @NativeCoroutinesState val loading: StateFlow<Boolean> = _loading.asStateFlow()

  private val _error = MutableStateFlow<String?>(viewModelScope, null)

  @NativeCoroutinesState val error: StateFlow<String?> = _error.asStateFlow()

  fun refresh() {
    viewModelScope.coroutineScope.launch(Dispatchers.Main) { loadLibraryContents() }
  }

  /**
   * Deletes the selected original archives and refreshes the library.
   *
   * @param archivePaths the materialized archive paths identifying the selected comics
   * @return true when all requested archives were deleted successfully
   */
  suspend fun deleteComicArchives(archivePaths: List<String>): Boolean {
    val paths = archivePaths.distinct()
    if (paths.isEmpty()) return true

    var deletionError: String? = null

    libraryScanMutex.withLock {
      _loading.value = true
      _error.value = null

      try {
        withContext(Dispatchers.IO) { libraryStorage.deleteComicArchives(paths) }
      } catch (exception: CancellationException) {
        throw exception
      } catch (exception: Exception) {
        deletionError = exception.message ?: "Unable to delete the selected comics."
        Log.error(TAG, "Failed to delete selected comics: ${exception.message}")
      } finally {
        paths.forEach(ArchiveAPI::invalidateComic)
        _loading.value = false
      }
    }

    loadLibraryContents()

    if (deletionError != null) {
      _error.value = deletionError
      return false
    }

    return true
  }

  private suspend fun loadLibraryContents() {
    libraryScanMutex.withLock {
      _loading.value = true
      _error.value = null

      try {
        val existingComics = _comicBookList.value.associateBy { it.path }

        val contents =
          withContext(Dispatchers.IO) {
            val files = libraryStorage.listComicArchives()
            val currentPaths = files.mapTo(mutableSetOf()) { it.fullPath }

            existingComics.keys
              .filterNot { it in currentPaths }
              .forEach { ArchiveAPI.invalidateComic(it) }

            files
              .filter { !it.isDirectory }
              .filter { it.extension.equals("cbz", ignoreCase = true) }
              .filter { it.size.toLong() > 0L }
              .map { file ->
                val existing = existingComics[file.fullPath]
                val size = file.size.toLong()
                val lastModified = file.lastModifiedEpoch

                if (
                  existing != null && existing.size == size && existing.lastModified == lastModified
                ) {
                  existing
                } else {
                  if (existing != null) {
                    ArchiveAPI.invalidateComic(file.fullPath)
                    Log.info(TAG, "Reloading modified comic: ${file.fullPath}")
                  }

                  ArchiveAPI.loadComicBook(file)
                }
              }
              .toList()
          }

        _comicBookList.value = contents
        Log.info(TAG, "Loaded ${contents.size} comics from configured storage")
      } catch (exception: CancellationException) {
        throw exception
      } catch (exception: Exception) {
        Log.error(TAG, "Failed to load library: ${exception.message}")
        _error.value = exception.message ?: "Unable to load the library."
      } finally {
        _loading.value = false
      }
    }
  }
}
