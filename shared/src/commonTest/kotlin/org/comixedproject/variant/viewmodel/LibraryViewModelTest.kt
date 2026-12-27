/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.comixedproject.variant.storage.LibraryStorage

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {

  @Test
  fun `deleteComicArchives deletes selected archives and refreshes library`() = runViewModelTest {
    val storage = TestLibraryStorage()
    val viewModel = LibraryViewModel(storage)
    val paths = listOf("/library/one.cbz", "/library/two.cbz")

    val result = viewModel.deleteComicArchives(paths)

    assertTrue(result)
    assertEquals(listOf(paths), storage.deletedPaths)
    assertEquals(1, storage.listCalls)
    assertFalse(viewModel.loading.value)
    assertNull(viewModel.error.value)
  }

  @Test
  fun `deleteComicArchives removes duplicate paths`() = runViewModelTest {
    val storage = TestLibraryStorage()
    val viewModel = LibraryViewModel(storage)
    val paths = listOf("/library/one.cbz", "/library/two.cbz", "/library/one.cbz")

    val result = viewModel.deleteComicArchives(paths)

    assertTrue(result)
    assertEquals(listOf(listOf("/library/one.cbz", "/library/two.cbz")), storage.deletedPaths)
    assertEquals(1, storage.listCalls)
  }

  @Test
  fun `deleteComicArchives reports storage failure and refreshes library`() = runViewModelTest {
    val storage =
      TestLibraryStorage().apply {
        deletionFailure = IllegalStateException("Unable to delete archive")
      }
    val viewModel = LibraryViewModel(storage)

    val result = viewModel.deleteComicArchives(listOf("/library/one.cbz"))

    assertFalse(result)
    assertEquals(listOf(listOf("/library/one.cbz")), storage.deletedPaths)
    assertEquals(1, storage.listCalls)
    assertFalse(viewModel.loading.value)
    assertEquals("Unable to delete archive", viewModel.error.value)
  }

  @Test
  fun `deleteComicArchives with empty paths does not access storage`() = runViewModelTest {
    val storage = TestLibraryStorage()
    val viewModel = LibraryViewModel(storage)

    val result = viewModel.deleteComicArchives(emptyList())

    assertTrue(result)
    assertTrue(storage.deletedPaths.isEmpty())
    assertEquals(0, storage.listCalls)
    assertFalse(viewModel.loading.value)
    assertNull(viewModel.error.value)
  }

  @Test
  fun `deleteComicArchives deletes a single selected archive`() = runViewModelTest {
    val storage = TestLibraryStorage()
    val viewModel = LibraryViewModel(storage)
    val paths = listOf("/library/one.cbz")

    val result = viewModel.deleteComicArchives(paths)

    assertTrue(result)
    assertEquals(listOf(paths), storage.deletedPaths)
    assertEquals(1, storage.listCalls)
    assertFalse(viewModel.loading.value)
    assertNull(viewModel.error.value)
  }

  @Test
  fun `deleteComicArchives refreshes library after successful deletion`() = runViewModelTest {
    val storage = TestLibraryStorage()
    val viewModel = LibraryViewModel(storage)

    val result = viewModel.deleteComicArchives(listOf("/library/one.cbz"))

    assertTrue(result)
    assertTrue(viewModel.comicBookList.value.isEmpty())
    assertFalse(viewModel.loading.value)
    assertNull(viewModel.error.value)
  }

  private class TestLibraryStorage : LibraryStorage {
    val deletedPaths = mutableListOf<List<String>>()
    var listCalls = 0
    var deletionFailure: Exception? = null

    override suspend fun listComicArchives(): List<File> {
      listCalls++
      return emptyList()
    }

    override suspend fun deleteComicArchives(archivePaths: List<String>) {
      deletedPaths += archivePaths

      deletionFailure?.let { throw it }
    }

    override fun locationDescription(): String? = "Test library"
  }
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler))
  try {
    block()
  } finally {
    Dispatchers.resetMain()
  }
}
