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

package org.comixedproject.variant.database

import app.cash.sqldelight.db.SqlDriver

class CatalogCache(sqlDriver: SqlDriver) : CatalogResponseStore {
  private val database = VariantDb(sqlDriver)

  override fun find(url: String): CatalogCacheEntry? =
    database.tableQueries.findCatalogResponse(url).executeAsOneOrNull()?.let {
      CatalogCacheEntry(
        url = it.url,
        responseBody = it.response_body,
        fetchedAt = it.fetched_at,
        etag = it.etag,
        lastModified = it.last_modified,
        cacheControl = it.cache_control,
        expires = it.expires,
        contentType = it.content_type,
      )
    }

  override fun save(entry: CatalogCacheEntry) {
    database.tableQueries.saveCatalogResponse(
      url = entry.url,
      response_body = entry.responseBody,
      fetched_at = entry.fetchedAt,
      etag = entry.etag,
      last_modified = entry.lastModified,
      cache_control = entry.cacheControl,
      expires = entry.expires,
      content_type = entry.contentType,
    )
  }

  override fun delete(url: String) {
    database.tableQueries.deleteCatalogResponse(url)
  }

  override fun clear() {
    database.tableQueries.deleteAllCatalogResponses()
  }
}
