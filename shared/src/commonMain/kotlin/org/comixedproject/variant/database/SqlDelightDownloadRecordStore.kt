/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License
 * as published by the Free Software Foundation, either version 3 of the License, or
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

package org.comixedproject.variant.database

import app.cash.sqldelight.db.SqlDriver
import kotlinx.serialization.json.Json
import org.comixedproject.variant.download.DownloadItem as DomainDownloadItem
import org.comixedproject.variant.download.DownloadRecordStore
import org.comixedproject.variant.download.DownloadStatus
import org.comixedproject.variant.model.catalog.CatalogPublication

class SqlDelightDownloadRecordStore(sqlDriver: SqlDriver, private val json: Json = Json) :
  DownloadRecordStore {
  private val database = VariantDb(sqlDriver)

  override fun find(id: String): DomainDownloadItem? =
    database.tableQueries.findDownload(id).executeAsOneOrNull()?.toDomain()

  override fun getAll(): List<DomainDownloadItem> =
    database.tableQueries.listDownloads().executeAsList().map { it.toDomain() }

  override fun save(record: DomainDownloadItem) {
    database.tableQueries.saveDownload(
      id = record.id,
      catalog_id = record.catalogId,
      catalog_name = record.catalogName,
      publication_json = json.encodeToString(CatalogPublication.serializer(), record.publication),
      acquisition_url = record.acquisitionUrl,
      media_type = record.mediaType,
      destination_filename = record.destinationFilename,
      status = record.status.name,
      downloaded_bytes = record.downloadedBytes,
      total_bytes = record.totalBytes,
      error_message = record.errorMessage,
      created_at = record.createdAt,
      updated_at = record.updatedAt,
    )
  }

  override fun delete(id: String) {
    database.tableQueries.deleteDownload(id)
  }

  override fun clear() {
    database.tableQueries.deleteAllDownloads()
  }

  private fun DownloadRecord.toDomain() =
    DomainDownloadItem(
      id = id,
      catalogId = catalog_id,
      catalogName = catalog_name,
      publication = json.decodeFromString(CatalogPublication.serializer(), publication_json),
      acquisitionUrl = acquisition_url,
      mediaType = media_type,
      destinationFilename = destination_filename,
      status = DownloadStatus.valueOf(status),
      downloadedBytes = downloaded_bytes,
      totalBytes = total_bytes,
      errorMessage = error_message,
      createdAt = created_at,
      updatedAt = updated_at,
    )
}
