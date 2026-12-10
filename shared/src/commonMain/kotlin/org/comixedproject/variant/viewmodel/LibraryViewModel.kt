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

import com.oldguy.common.io.File
import com.rickclephas.kmp.nativecoroutines.NativeCoroutinesState
import com.rickclephas.kmp.observableviewmodel.MutableStateFlow
import com.rickclephas.kmp.observableviewmodel.ViewModel
import com.rickclephas.kmp.observableviewmodel.coroutineScope
import io.github.irgaly.kfswatch.KfsDirectoryWatcher
import io.github.irgaly.kfswatch.KfsDirectoryWatcherEvent
import io.github.irgaly.kfswatch.KfsEvent
import io.github.irgaly.kfswatch.KfsLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.comixedproject.variant.adaptor.ArchiveAPI
import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.platform.Log

private const val TAG = "LibraryViewModel"

class LibraryViewModel : ViewModel() {
  private var libraryDirectory = ""
  private var libraryJob: Job? = null
  private val libraryScanMutex = Mutex()

  private val _comicBookList = MutableStateFlow<List<ComicBook>>(viewModelScope, emptyList())

  @NativeCoroutinesState
  val comicBookList: StateFlow<List<ComicBook>> = _comicBookList.asStateFlow()

  private val _loading = MutableStateFlow<Boolean>(viewModelScope, false)

  @NativeCoroutinesState val loading: StateFlow<Boolean> = _loading.asStateFlow()

  private val _error = MutableStateFlow<String?>(viewModelScope, null)

  @NativeCoroutinesState val error: StateFlow<String?> = _error.asStateFlow()

  fun setLibraryDirectory(directory: String) {
    if (directory == libraryDirectory && libraryJob?.isActive == true) return

    libraryDirectory = directory
    libraryJob?.cancel()

    libraryJob =
      viewModelScope.coroutineScope.launch(Dispatchers.Main) {
        var watcher: KfsDirectoryWatcher? = null

        try {
          withContext(Dispatchers.IO) {
            val path = File(directory)
            if (!path.exists) {
              Log.info(TAG, "Creating library directory: $directory")
              path.makeDirectory()
            }
          }

          loadLibraryContents(directory)

          val directoryWatcher =
            KfsDirectoryWatcher(
              scope = CoroutineScope(currentCoroutineContext()),
              logger =
                object : KfsLogger {
                  override fun debug(message: String) {
                    Log.debug(TAG, message)
                  }

                  override fun error(message: String) {
                    Log.error(TAG, message)
                  }
                },
            )

          watcher = directoryWatcher
          directoryWatcher.add(directory)

          directoryWatcher.onEventFlow.collect { event: KfsDirectoryWatcherEvent ->
            val file = File("${event.targetDirectory}/${event.path}")
            Log.debug(TAG, "Library event ${event.event}: ${file.fullPath}")

            when (event.event) {
              KfsEvent.Create,
              KfsEvent.Modify -> loadLibraryContents(directory)

              KfsEvent.Delete -> {
                libraryScanMutex.withLock {
                  ArchiveAPI.invalidateComic(file.fullPath)
                  _comicBookList.value = _comicBookList.value.filterNot { it.path == file.fullPath }
                }
              }
            }
          }
        } catch (exception: CancellationException) {
          throw exception
        } catch (exception: Exception) {
          Log.error(TAG, "Failed to monitor library directory: ${exception.message}")
          _error.value = exception.message ?: "Unable to open the library directory."
        } finally {
          withContext(NonCancellable) {
            watcher?.let {
              try {
                it.close()
              } catch (exception: Exception) {
                Log.error(TAG, "Failed to close library watcher: ${exception.message}")
              }
            }
          }
        }
      }
  }

  fun refresh() {
    val directory = libraryDirectory
    if (directory.isBlank()) return

    viewModelScope.coroutineScope.launch(Dispatchers.Main) { loadLibraryContents(directory) }
  }

  private suspend fun loadLibraryContents(directory: String) {
    libraryScanMutex.withLock {
      if (directory != libraryDirectory) return@withLock

      _loading.value = true
      _error.value = null

      try {
        val existingComics = _comicBookList.value.associateBy { it.path }

        val contents =
          withContext(Dispatchers.IO) {
            File(directory)
              .directoryFiles()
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

        if (directory != libraryDirectory) return@withLock

        _comicBookList.value = contents
        Log.info(TAG, "Loaded ${contents.size} comics from $directory")
      } catch (exception: CancellationException) {
        throw exception
      } catch (exception: Exception) {
        Log.error(TAG, "Failed to load library: ${exception.message}")
        if (directory == libraryDirectory) {
          _error.value = exception.message ?: "Unable to load the library."
        }
      } finally {
        _loading.value = false
      }
    }
  }
}
