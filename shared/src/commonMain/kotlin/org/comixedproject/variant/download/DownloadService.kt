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
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Clock
import kotlin.uuid.Uuid
import kotlinx.coroutines.CancellationException
import org.comixedproject.variant.catalog.CatalogConnectionService
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.comixedproject.variant.model.catalog.CatalogLink
import org.comixedproject.variant.model.catalog.CatalogPublication
import org.comixedproject.variant.opds.CatalogUrlResolver

class DownloadService(
  private val httpClient: HttpClient,
  private val connectionService: CatalogConnectionService,
  private val recordStore: DownloadRecordStore,
  private val fileStore: DownloadFileStore,
  private val clock: Clock = Clock.System,
) {
  fun getAll(): List<DownloadItem> = recordStore.getAll()

  fun reconcileCompletedDownloads(): List<DownloadItem> =
    recordStore.getAll().map { record ->
      if (
        record.status == DownloadStatus.COMPLETED && !fileStore.exists(record.destinationFilename)
      ) {
        update(
          record.copy(
            status = DownloadStatus.FAILED,
            errorMessage = "Downloaded file is missing. Download it again.",
          )
        )
      } else {
        record
      }
    }

  fun remove(downloadId: String) {
    val record =
      recordStore.find(downloadId)
        ?: throw IllegalArgumentException("Download not found: $downloadId")
    require(record.status != DownloadStatus.DOWNLOADING) { "An active download cannot be removed" }
    recordStore.delete(downloadId)
  }

  fun recoverInterruptedDownloads(): List<DownloadItem> =
    recordStore
      .getAll()
      .filter { it.status == DownloadStatus.DOWNLOADING }
      .map { record ->
        runCatching { fileStore.discard(record.id) }
        update(
          record.copy(
            status = DownloadStatus.FAILED,
            downloadedBytes = 0,
            totalBytes = null,
            errorMessage = "Download interrupted before completion",
          )
        )
      }

  fun queue(catalogId: String, publication: CatalogPublication): DownloadItem {
    val acquisitions =
      publication.acquisitionLinks.filter {
        ComicArchiveFormat.fromAcquisition(it.mediaType, it.href) == ComicArchiveFormat.CBZ
      }

    require(acquisitions.size == 1) {
      when (acquisitions.size) {
        0 -> "This publication has no supported comic-book download"
        else -> "This publication has multiple supported comic-book downloads"
      }
    }

    return queue(catalogId, publication, acquisitions.single())
  }

  fun queue(
    catalogId: String,
    publication: CatalogPublication,
    acquisitionLink: CatalogLink,
  ): DownloadItem {
    require(acquisitionLink in publication.acquisitionLinks) {
      "The selected acquisition link does not belong to this publication"
    }
    require(acquisitionLink.href.isNotBlank()) { "The acquisition URL is empty" }
    require(!acquisitionLink.templated) { "Templated acquisition links are not supported" }
    val archiveFormat =
      ComicArchiveFormat.fromAcquisition(acquisitionLink.mediaType, acquisitionLink.href)
        ?: throw IllegalArgumentException("Unsupported comic archive format")

    val connection =
      connectionService.findById(catalogId)
        ?: throw IllegalArgumentException("The selected catalog no longer exists")

    val existing =
      recordStore.getAll().firstOrNull { record ->
        record.catalogId == catalogId &&
          record.status in ACTIVE_STATUSES + DownloadStatus.CANCELLED &&
          samePublication(record.publication, publication)
      }

    if (existing != null) {
      return if (existing.status == DownloadStatus.CANCELLED) {
        update(
          existing.copy(
            status = DownloadStatus.QUEUED,
            downloadedBytes = 0,
            totalBytes = null,
            errorMessage = null,
          )
        )
      } else {
        existing
      }
    }

    val now = clock.now().toEpochMilliseconds()
    val id = Uuid.random().toString()

    val record =
      DownloadItem(
        id = id,
        catalogId = catalogId,
        catalogName = connection.configuration.name,
        publication = publication,
        acquisitionUrl =
          CatalogUrlResolver.resolve(connection.configuration.rootUrl, acquisitionLink.href),
        mediaType = acquisitionLink.mediaType,
        destinationFilename = destinationFilename(publication, archiveFormat, id),
        status = DownloadStatus.QUEUED,
        createdAt = now,
        updatedAt = now,
      )

    recordStore.save(record)
    return record
  }

  suspend fun download(downloadId: String, onProgress: (DownloadItem) -> Unit = {}): DownloadItem {
    var record =
      recordStore.find(downloadId)
        ?: throw IllegalArgumentException("Download not found: $downloadId")
    require(
      record.status in setOf(DownloadStatus.QUEUED, DownloadStatus.FAILED, DownloadStatus.CANCELLED)
    ) {
      "Only queued or failed downloads can be started"
    }

    val connection = connectionService.findById(record.catalogId)
    if (connection == null) {
      return update(
        record.copy(status = DownloadStatus.FAILED, errorMessage = "Catalog no longer exists")
      )
    }

    var writer: DownloadFileWriter? = null
    val client = httpClient.config { followRedirects = false }

    try {
      record =
        update(
          record.copy(
            status = DownloadStatus.DOWNLOADING,
            downloadedBytes = 0,
            totalBytes = null,
            errorMessage = null,
          )
        )
      onProgress(record)

      var currentUrl = record.acquisitionUrl
      var redirectCount = 0

      while (true) {
        var redirectTarget: String? = null
        var completed: DownloadItem? = null

        client
          .prepareGet(currentUrl) {
            headers.append(HttpHeaders.Accept, record.mediaType ?: "application/octet-stream")

            val credentials = connection.credentials
            if (credentials != null && sameOrigin(connection.configuration.rootUrl, currentUrl)) {
              headers.append(HttpHeaders.Authorization, basicAuthorization(credentials))
            }
          }
          .execute { response ->
            if (response.status.isRedirect()) {
              val location =
                response.headers[HttpHeaders.Location]
                  ?: throw IllegalStateException("Download redirect did not include a location")
              if (redirectCount >= MAX_REDIRECTS) {
                throw IllegalStateException("Download exceeded the redirect limit")
              }

              redirectTarget = CatalogUrlResolver.resolve(currentUrl, location)
            } else {
              if (!response.status.isSuccess()) {
                throw IllegalStateException(
                  "Download request failed: HTTP ${response.status.value}"
                )
              }

              val totalBytes = response.headers[HttpHeaders.ContentLength]?.toLongOrNull()
              val downloadWriter = fileStore.createWriter(downloadId)
              writer = downloadWriter
              record = update(record.copy(totalBytes = totalBytes))
              onProgress(record)

              val channel = response.bodyAsChannel()
              val buffer = ByteArray(BUFFER_SIZE)

              while (true) {
                val count = channel.readAvailable(buffer, 0, buffer.size)
                if (count == -1) break
                if (count == 0) continue

                downloadWriter.write(buffer, 0, count)
                record = update(record.copy(downloadedBytes = record.downloadedBytes + count))
                onProgress(record)
              }

              downloadWriter.close()
              writer = null
              fileStore.complete(downloadId, record.destinationFilename)

              completed = update(record.copy(status = DownloadStatus.COMPLETED))
            }
          }

        if (redirectTarget != null) {
          currentUrl = redirectTarget!!
          redirectCount++
          continue
        }

        return completed ?: error("Download completed without a result")
      }
    } catch (exception: CancellationException) {
      runCatching { writer?.close() }
      runCatching { fileStore.discard(downloadId) }
      update(record.copy(status = DownloadStatus.CANCELLED))
      throw exception
    } catch (exception: Exception) {
      runCatching { writer?.close() }
      runCatching { fileStore.discard(downloadId) }
      return update(
        record.copy(
          status = DownloadStatus.FAILED,
          errorMessage = exception.message ?: "Download failed",
        )
      )
    } finally {
      client.close()
    }
  }

  private fun samePublication(first: CatalogPublication, second: CatalogPublication): Boolean {
    val firstIdentifier = first.identifier?.takeIf { it.isNotBlank() }
    val secondIdentifier = second.identifier?.takeIf { it.isNotBlank() }

    if (firstIdentifier != null && secondIdentifier != null) {
      return firstIdentifier == secondIdentifier
    }

    val firstHref = first.href?.takeIf { it.isNotBlank() }
    val secondHref = second.href?.takeIf { it.isNotBlank() }

    if (firstHref != null && secondHref != null) {
      return firstHref == secondHref
    }

    val firstAcquisitionHrefs =
      first.acquisitionLinks.mapNotNull { it.href.takeIf(String::isNotBlank) }.toSet()
    val secondAcquisitionHrefs =
      second.acquisitionLinks.mapNotNull { it.href.takeIf(String::isNotBlank) }.toSet()

    return firstAcquisitionHrefs.intersect(secondAcquisitionHrefs).isNotEmpty()
  }

  private fun update(record: DownloadItem): DownloadItem {
    val updated = record.copy(updatedAt = clock.now().toEpochMilliseconds())
    recordStore.save(updated)
    return updated
  }

  private fun destinationFilename(
    publication: CatalogPublication,
    format: ComicArchiveFormat,
    id: String,
  ): String {
    val title =
      publication.title
        .orEmpty()
        .replace(Regex("[^A-Za-z0-9._-]+"), "-")
        .trim('.', '-', '_')
        .ifBlank { "download" }

    return "$title-${id.take(8)}.${format.extension}"
  }

  private fun sameOrigin(firstUrl: String, secondUrl: String): Boolean =
    origin(firstUrl) == origin(secondUrl)

  private fun origin(url: String): Origin {
    val builder = URLBuilder(url)
    val port = if (builder.port == 0) builder.protocol.defaultPort else builder.port
    return Origin(builder.protocol.name.lowercase(), builder.host.lowercase(), port)
  }

  @OptIn(ExperimentalEncodingApi::class)
  private fun basicAuthorization(credentials: CatalogCredentials): String {
    val encoded =
      Base64.encode("${credentials.username}:${credentials.password}".encodeToByteArray())
    return "Basic $encoded"
  }

  private fun HttpStatusCode.isRedirect(): Boolean =
    this == HttpStatusCode.MovedPermanently ||
      this == HttpStatusCode.Found ||
      this == HttpStatusCode.SeeOther ||
      this == HttpStatusCode.TemporaryRedirect ||
      this == HttpStatusCode.PermanentRedirect

  private data class Origin(val scheme: String, val host: String, val port: Int)

  private companion object {
    val ACTIVE_STATUSES = setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING)
    const val BUFFER_SIZE = 64 * 1024
    const val MAX_REDIRECTS = 10
  }
}
