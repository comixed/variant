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

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import org.comixedproject.variant.catalog.CatalogConfigurationRepository
import org.comixedproject.variant.catalog.CatalogConnectionService
import org.comixedproject.variant.download.DownloadFileStore
import org.comixedproject.variant.download.DownloadFileWriter
import org.comixedproject.variant.download.DownloadItem
import org.comixedproject.variant.download.DownloadRecordStore
import org.comixedproject.variant.download.DownloadService
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogLink
import org.comixedproject.variant.model.catalog.CatalogPublication
import org.comixedproject.variant.test.InMemoryCatalogCredentialStore
import org.comixedproject.variant.test.InMemorySettings

class DownloadsViewModelTest {
  private val configuration =
    CatalogConfiguration(
      id = "catalog-1",
      name = "Test Catalog",
      rootUrl = "https://catalog.example.com/opds/",
    )

  private val connections =
    CatalogConnectionService(
        CatalogConfigurationRepository(InMemorySettings()),
        InMemoryCatalogCredentialStore(),
      )
      .apply { saveConfiguration(configuration) }

  private val records = TestDownloadRecordStore()
  private val service =
    DownloadService(
      httpClient = HttpClient(MockEngine { error("No transfer expected in this test") }),
      connectionService = connections,
      recordStore = records,
      fileStore = TestDownloadFileStore,
    )
  private val viewModel = DownloadsViewModel(service)

  @Test
  fun `initial state contains persisted downloads`() {
    val record = createDownload()

    val initializedViewModel = DownloadsViewModel(service)

    assertEquals(listOf(record), initializedViewModel.state.value.downloads)
  }

  @Test
  fun `refresh reloads persisted downloads`() {
    val record = createDownload()

    viewModel.refresh()

    assertEquals(listOf(record), viewModel.state.value.downloads)
  }

  @Test
  fun `remove deletes queued download`() {
    val record = createDownload()

    viewModel.remove(record.id)

    assertEquals(emptyList(), viewModel.state.value.downloads)
    assertEquals(null, records.find(record.id))
  }

  private fun createDownload(): DownloadItem {
    val link = CatalogLink(href = "downloads/batman.cbz")
    val publication = CatalogPublication(title = "Batman", acquisitionLinks = listOf(link))
    return service.queue(configuration.id, publication, link)
  }
}

private class TestDownloadRecordStore : DownloadRecordStore {
  private val records = linkedMapOf<String, DownloadItem>()

  override fun find(id: String): DownloadItem? = records[id]

  override fun getAll(): List<DownloadItem> = records.values.toList()

  override fun save(record: DownloadItem) {
    records[record.id] = record
  }

  override fun delete(id: String) {
    records.remove(id)
  }

  override fun clear() {
    records.clear()
  }
}

private object TestDownloadFileStore : DownloadFileStore {
  override fun createWriter(downloadId: String): DownloadFileWriter =
    error("No transfer expected in this test")

  override fun complete(downloadId: String, destinationFilename: String) {
    error("No transfer expected in this test")
  }

  override fun discard(downloadId: String) {
    error("No transfer expected in this test")
  }

  override fun exists(destinationFilename: String): Boolean =
    error("No file checks expected in this test")
}
