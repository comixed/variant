/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License
 * as published by the Free Software Foundation, either version 3 of the License,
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

package org.comixedproject.variant.download

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.comixedproject.variant.catalog.CatalogConfigurationRepository
import org.comixedproject.variant.catalog.CatalogConnectionService
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.comixedproject.variant.model.catalog.CatalogLink
import org.comixedproject.variant.model.catalog.CatalogPublication
import org.comixedproject.variant.test.InMemoryCatalogCredentialStore
import org.comixedproject.variant.test.InMemorySettings

class DownloadServiceTransferTest {
  private val configuration =
    CatalogConfiguration(
      id = "catalog-1",
      name = "ComiXed",
      rootUrl = "https://comixed.example.com/opds/",
    )

  private val connectionService =
    CatalogConnectionService(
        CatalogConfigurationRepository(InMemorySettings()),
        InMemoryCatalogCredentialStore(),
      )
      .apply { save(configuration, CatalogCredentials("reader", "secret")) }

  @Test
  fun `reconciliation preserves completed downloads when files exist`() = runTest {
    val fileStore = RecordingDownloadFileStore()
    val client = HttpClient(MockEngine { error("Reconciliation must not make HTTP requests") })
    val records = TransferTestDownloadRecordStore()
    val service = service(client, records, fileStore)
    val completed =
      queue(service)
        .copy(status = DownloadStatus.COMPLETED, downloadedBytes = 512, totalBytes = 512)
    records.save(completed)
    fileStore.complete(completed.id, completed.destinationFilename)

    val reconciled = service.reconcileCompletedDownloads()

    assertEquals(DownloadStatus.COMPLETED, reconciled.single().status)
    assertEquals(completed, records.find(completed.id))
  }

  @Test
  fun `reconciliation fails completed downloads when files are missing`() = runTest {
    val fileStore = RecordingDownloadFileStore()
    val client = HttpClient(MockEngine { error("Reconciliation must not make HTTP requests") })
    val records = TransferTestDownloadRecordStore()
    val service = service(client, records, fileStore)
    val completed =
      queue(service)
        .copy(status = DownloadStatus.COMPLETED, downloadedBytes = 512, totalBytes = 512)
    records.save(completed)

    val reconciled = service.reconcileCompletedDownloads()
    val updated = reconciled.single()

    assertEquals(DownloadStatus.FAILED, updated.status)
    assertEquals("Downloaded file is missing. Download it again.", updated.errorMessage)
    assertEquals(completed.destinationFilename, updated.destinationFilename)
    assertEquals(completed.downloadedBytes, updated.downloadedBytes)
    assertEquals(completed.totalBytes, updated.totalBytes)
    assertEquals(updated, records.find(completed.id))
  }

  @Test
  fun `download streams response and persists progress`() = runTest {
    val payload = byteArrayOf(1, 2, 3, 4, 5)
    val fileStore = RecordingDownloadFileStore()
    val client =
      HttpClient(
        MockEngine {
          respond(
            content = payload,
            status = HttpStatusCode.OK,
            headers = headersOf(HttpHeaders.ContentLength, payload.size.toString()),
          )
        }
      )
    val records = TransferTestDownloadRecordStore()
    val service = service(client, records, fileStore)
    val queued = queue(service)
    val progress = mutableListOf<DownloadItem>()

    val completed = service.download(queued.id) { progress.add(it) }

    assertEquals(DownloadStatus.COMPLETED, completed.status)
    assertEquals(payload.toList(), fileStore.bytes.toList())
    assertEquals(queued.destinationFilename, fileStore.completedFilename)
    assertEquals(null, fileStore.discardedId)
    assertEquals(payload.size.toLong(), completed.downloadedBytes)
    assertEquals(payload.size.toLong(), completed.totalBytes)
    assertEquals(DownloadStatus.DOWNLOADING, progress.first().status)
    assertEquals(payload.size.toLong(), progress.last().downloadedBytes)
    assertEquals(completed, records.find(queued.id))
  }

  @Test
  fun `download marks record failed when server returns an error`() = runTest {
    val fileStore = RecordingDownloadFileStore()
    val client =
      HttpClient(
        MockEngine { respond(content = "Unavailable", status = HttpStatusCode.ServiceUnavailable) }
      )
    val records = TransferTestDownloadRecordStore()
    val service = service(client, records, fileStore)
    val queued = queue(service)

    val failed = service.download(queued.id)

    assertEquals(DownloadStatus.FAILED, failed.status)
    assertEquals("Download request failed: HTTP 503", failed.errorMessage)
    assertEquals(queued.id, fileStore.discardedId)
    assertEquals(null, fileStore.completedFilename)
    assertEquals(failed, records.find(queued.id))
  }

  @Test
  fun `download marks record cancelled and discards temporary file`() = runTest {
    val fileStore = RecordingDownloadFileStore()
    val client = HttpClient(MockEngine { throw CancellationException("Transfer cancelled") })
    val records = TransferTestDownloadRecordStore()
    val service = service(client, records, fileStore)
    val queued = queue(service)

    assertFailsWith<CancellationException> { service.download(queued.id) }

    assertEquals(DownloadStatus.CANCELLED, records.find(queued.id)?.status)
    assertEquals(queued.id, fileStore.discardedId)
    assertEquals(null, fileStore.completedFilename)
  }

  @Test
  fun `cancelled download can be retried successfully`() = runTest {
    val fileStore = RecordingDownloadFileStore()
    val records = TransferTestDownloadRecordStore()
    val queued =
      queue(
        service(
          HttpClient(MockEngine { throw CancellationException("Transfer cancelled") }),
          records,
          fileStore,
        )
      )

    assertFailsWith<CancellationException> {
      service(
          HttpClient(MockEngine { throw CancellationException("Transfer cancelled") }),
          records,
          fileStore,
        )
        .download(queued.id)
    }

    assertEquals(DownloadStatus.CANCELLED, records.find(queued.id)?.status)

    val payload = byteArrayOf(1, 2, 3, 4)
    val retryService =
      service(
        HttpClient(
          MockEngine {
            respond(
              content = payload,
              status = HttpStatusCode.OK,
              headers = headersOf(HttpHeaders.ContentLength, payload.size.toString()),
            )
          }
        ),
        records,
        fileStore,
      )
    val progress = mutableListOf<DownloadItem>()

    val completed = retryService.download(queued.id) { progress.add(it) }

    assertEquals(DownloadStatus.COMPLETED, completed.status)
    assertEquals(payload.toList(), fileStore.bytes.toList())
    assertEquals(payload.size.toLong(), completed.downloadedBytes)
    assertEquals(payload.size.toLong(), completed.totalBytes)
    assertEquals(DownloadStatus.DOWNLOADING, progress.first().status)
    assertEquals(completed, records.find(queued.id))
  }

  @Test
  fun `recovery fails interrupted downloads and preserves other statuses`() = runTest {
    val client = HttpClient(MockEngine { error("Recovery must not make HTTP requests") })
    val records = TransferTestDownloadRecordStore()
    val fileStore = RecordingDownloadFileStore()
    val service = service(client, records, fileStore)
    val interrupted =
      queue(service, "Interrupted")
        .copy(status = DownloadStatus.DOWNLOADING, downloadedBytes = 128, totalBytes = 512)
    val queued = queue(service, "Queued")
    val completed = queue(service, "Completed").copy(status = DownloadStatus.COMPLETED)
    records.save(interrupted)
    records.save(completed)

    val recovered = service.recoverInterruptedDownloads()

    assertEquals(1, recovered.size)
    assertEquals(DownloadStatus.FAILED, recovered.single().status)
    assertEquals(0L, recovered.single().downloadedBytes)
    assertEquals(null, recovered.single().totalBytes)
    assertEquals("Download interrupted before completion", recovered.single().errorMessage)
    assertEquals(interrupted.id, fileStore.discardedId)
    assertEquals(DownloadStatus.QUEUED, records.find(queued.id)?.status)
    assertEquals(DownloadStatus.COMPLETED, records.find(completed.id)?.status)
  }

  @Test
  fun `download does not forward credentials to a different origin`() = runTest {
    var authorization: String? = null
    val client =
      HttpClient(
        MockEngine { request ->
          authorization = request.headers[HttpHeaders.Authorization]
          respond(content = byteArrayOf(1), status = HttpStatusCode.OK)
        }
      )
    val records = TransferTestDownloadRecordStore()
    val fileStore = RecordingDownloadFileStore()
    val service = service(client, records, fileStore)
    val link = CatalogLink("https://other.example.com/batman.cbz")
    val publication = CatalogPublication(title = "Batman", acquisitionLinks = listOf(link))
    val queued = service.queue(configuration.id, publication, link)

    service.download(queued.id)

    assertEquals(null, authorization)
  }

  private fun service(
    client: HttpClient,
    records: TransferTestDownloadRecordStore,
    fileStore: RecordingDownloadFileStore,
  ) = DownloadService(client, connectionService, records, fileStore)

  private fun queue(service: DownloadService, title: String = "Batman"): DownloadItem {
    val link = CatalogLink("downloads/${title.lowercase()}.cbz")
    val publication = CatalogPublication(title = title, acquisitionLinks = listOf(link))
    return service.queue(configuration.id, publication, link)
  }
}

internal class TransferTestDownloadRecordStore : DownloadRecordStore {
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

internal class RecordingDownloadFileStore : DownloadFileStore {
  private val output = mutableListOf<Byte>()

  val bytes: ByteArray
    get() = output.toByteArray()

  var completedFilename: String? = null
    private set

  var discardedId: String? = null
    private set

  override fun createWriter(downloadId: String): DownloadFileWriter =
    object : DownloadFileWriter {
      override fun write(bytes: ByteArray, offset: Int, length: Int) {
        repeat(length) { output.add(bytes[offset + it]) }
      }

      override fun close() = Unit
    }

  override fun complete(downloadId: String, destinationFilename: String) {
    completedFilename = destinationFilename
  }

  override fun exists(destinationFilename: String): Boolean =
    completedFilename == destinationFilename

  override fun discard(downloadId: String) {
    discardedId = downloadId
    output.clear()
  }
}
