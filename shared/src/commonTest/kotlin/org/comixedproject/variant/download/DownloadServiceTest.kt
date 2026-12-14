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

package org.comixedproject.variant.download

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import org.comixedproject.variant.catalog.CatalogConfigurationRepository
import org.comixedproject.variant.catalog.CatalogConnectionService
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogLink
import org.comixedproject.variant.model.catalog.CatalogPublication
import org.comixedproject.variant.test.InMemoryCatalogCredentialStore
import org.comixedproject.variant.test.InMemorySettings

class DownloadServiceTest {
  private val configuration =
    CatalogConfiguration(
      id = "catalog-1",
      name = "ComiXed",
      rootUrl = "https://comixed.example.com/opds/",
    )

  private val connections =
    CatalogConnectionService(
        CatalogConfigurationRepository(InMemorySettings()),
        InMemoryCatalogCredentialStore(),
      )
      .apply { saveConfiguration(configuration) }

  private val records = InMemoryDownloadRecordStore()
  private val service =
    DownloadService(
      httpClient = HttpClient(MockEngine { error("Queue tests must not make HTTP requests") }),
      connectionService = connections,
      recordStore = records,
      fileStore = NoOpDownloadFileStore,
    )

  @Test
  fun `queue creates a cbz record for a comic zip acquisition`() {
    val link =
      CatalogLink(href = "downloads/batman.zip", mediaType = "application/vnd.comicbook+zip")
    val publication =
      CatalogPublication(title = "Batman: Year One", acquisitionLinks = listOf(link))

    val record = service.queue(configuration.id, publication, link)

    assertEquals(DownloadStatus.QUEUED, record.status)
    assertEquals("ComiXed", record.catalogName)
    assertEquals("https://comixed.example.com/opds/downloads/batman.zip", record.acquisitionUrl)
    assertEquals("Batman-Year-One-${record.id.take(8)}.cbz", record.destinationFilename)
    assertEquals(record, records.find(record.id))
  }

  @Test
  fun `queue returns existing active download for the same publication`() {
    val link = CatalogLink(href = "downloads/batman.cbz")
    val publication =
      CatalogPublication(
        title = "Batman",
        href = "publications/batman",
        acquisitionLinks = listOf(link),
      )

    val first = service.queue(configuration.id, publication, link)
    val second = service.queue(configuration.id, publication, link)

    assertEquals(first.id, second.id)
    assertEquals(1, records.getAll().size)
  }

  @Test
  fun `queue reuses cancelled download for the same publication`() {
    val link = CatalogLink(href = "downloads/batman.cbz")
    val publication =
      CatalogPublication(
        title = "Batman",
        href = "publications/batman",
        acquisitionLinks = listOf(link),
      )
    val cancelled =
      service
        .queue(configuration.id, publication, link)
        .copy(
          status = DownloadStatus.CANCELLED,
          downloadedBytes = 128,
          totalBytes = 512,
          errorMessage = "Cancelled",
        )
    records.save(cancelled)

    val retried = service.queue(configuration.id, publication, link)

    assertEquals(cancelled.id, retried.id)
    assertEquals(DownloadStatus.QUEUED, retried.status)
    assertEquals(0, retried.downloadedBytes)
    assertEquals(null, retried.totalBytes)
    assertEquals(null, retried.errorMessage)
    assertEquals(cancelled.destinationFilename, retried.destinationFilename)
    assertEquals(1, records.getAll().size)
  }

  @Test
  fun `queue returns existing active download when only acquisition href identifies publication`() {
    val firstLink = CatalogLink(href = "downloads/batman.cbz")
    val firstPublication =
      CatalogPublication(title = "Batman", acquisitionLinks = listOf(firstLink))
    val secondLink = CatalogLink(href = "downloads/batman.cbz")
    val secondPublication =
      CatalogPublication(title = "Batman", acquisitionLinks = listOf(secondLink))

    val first = service.queue(configuration.id, firstPublication, firstLink)
    val second = service.queue(configuration.id, secondPublication, secondLink)

    assertEquals(first.id, second.id)
    assertEquals(1, records.getAll().size)
  }

  @Test
  fun `queue creates separate downloads for different publications`() {
    val firstLink = CatalogLink(href = "downloads/batman.cbz")
    val firstPublication =
      CatalogPublication(
        title = "Batman",
        href = "publications/batman",
        acquisitionLinks = listOf(firstLink),
      )
    val secondLink = CatalogLink(href = "downloads/superman.cbz")
    val secondPublication =
      CatalogPublication(
        title = "Superman",
        href = "publications/superman",
        acquisitionLinks = listOf(secondLink),
      )

    val first = service.queue(configuration.id, firstPublication, firstLink)
    val second = service.queue(configuration.id, secondPublication, secondLink)

    assertNotEquals(first.id, second.id)
    assertEquals(2, records.getAll().size)
  }

  @Test
  fun `queue recognizes cbz extension without media type`() {
    val link = CatalogLink(href = "downloads/batman.cbz")
    val publication = CatalogPublication(title = "Batman", acquisitionLinks = listOf(link))

    val record = service.queue(configuration.id, publication, link)

    assertEquals("Batman-${record.id.take(8)}.cbz", record.destinationFilename)
  }

  @Test
  fun `queue rejects unsupported archive formats`() {
    val unsupportedLinks =
      listOf(
        CatalogLink("downloads/batman.cbr"),
        CatalogLink("downloads/batman.cb7"),
        CatalogLink("downloads/batman.epub", mediaType = "application/epub+zip"),
      )

    unsupportedLinks.forEach { link ->
      val publication = CatalogPublication(title = "Batman", acquisitionLinks = listOf(link))

      assertFailsWith<IllegalArgumentException> {
        service.queue(configuration.id, publication, link)
      }
    }

    assertEquals(emptyList(), records.getAll())
  }

  @Test
  fun `queue rejects templated acquisition links`() {
    val link = CatalogLink(href = "downloads/{id}.cbz", templated = true)
    val publication = CatalogPublication(title = "Batman", acquisitionLinks = listOf(link))

    assertFailsWith<IllegalArgumentException> { service.queue(configuration.id, publication, link) }
  }

  @Test
  fun `queue rejects acquisition link not belonging to publication`() {
    val selectedLink = CatalogLink(href = "downloads/selected.cbz")
    val publication =
      CatalogPublication(
        title = "Batman",
        acquisitionLinks = listOf(CatalogLink(href = "downloads/other.cbz")),
      )

    assertFailsWith<IllegalArgumentException> {
      service.queue(configuration.id, publication, selectedLink)
    }
  }

  @Test
  fun `queue rejects missing catalog`() {
    val link = CatalogLink(href = "downloads/batman.cbz")
    val publication = CatalogPublication(title = "Batman", acquisitionLinks = listOf(link))

    assertFailsWith<IllegalArgumentException> { service.queue("missing", publication, link) }
  }

  @Test
  fun `queue sanitizes publication title for destination filename`() {
    val link = CatalogLink(href = "downloads/batman.cbz")
    val publication =
      CatalogPublication(title = "../Batman: Year One / Deluxe", acquisitionLinks = listOf(link))

    val record = service.queue(configuration.id, publication, link)

    assertNotNull(record.destinationFilename)
    assertEquals(true, record.destinationFilename.endsWith(".cbz"))
    assertEquals(false, record.destinationFilename.contains('/'))
    assertEquals(false, record.destinationFilename.contains('\\'))
  }

  @Test
  fun `queue selects the only supported cbz acquisition`() {
    val cbzLink = CatalogLink(href = "downloads/batman.cbz")
    val publication =
      CatalogPublication(
        title = "Batman",
        acquisitionLinks = listOf(CatalogLink(href = "metadata"), cbzLink),
      )

    val record = service.queue(configuration.id, publication)

    assertEquals(DownloadStatus.QUEUED, record.status)
    assertEquals("https://comixed.example.com/opds/downloads/batman.cbz", record.acquisitionUrl)
  }

  @Test
  fun `queue rejects publication without supported cbz acquisition`() {
    val publication =
      CatalogPublication(
        title = "Batman",
        acquisitionLinks = listOf(CatalogLink(href = "downloads/batman.cbr")),
      )

    assertFailsWith<IllegalArgumentException> { service.queue(configuration.id, publication) }

    assertEquals(emptyList(), records.getAll())
  }

  @Test
  fun `queue rejects publication with multiple supported cbz acquisitions`() {
    val publication =
      CatalogPublication(
        title = "Batman",
        acquisitionLinks =
          listOf(CatalogLink(href = "downloads/one.cbz"), CatalogLink(href = "downloads/two.cbz")),
      )

    assertFailsWith<IllegalArgumentException> { service.queue(configuration.id, publication) }

    assertEquals(emptyList(), records.getAll())
  }
}

private class InMemoryDownloadRecordStore : DownloadRecordStore {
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

private object NoOpDownloadFileStore : DownloadFileStore {
  override fun createWriter(downloadId: String): DownloadFileWriter =
    error("Queue tests must not create files")

  override fun complete(downloadId: String, destinationFilename: String) {
    error("Queue tests must not complete files")
  }

  override fun discard(downloadId: String) {
    error("Queue tests must not discard files")
  }

  override fun exists(destinationFilename: String): Boolean =
    error("Queue tests must not check files")
}
