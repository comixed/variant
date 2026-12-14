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
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

package org.comixedproject.variant.database

import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.comixedproject.variant.download.DownloadItem
import org.comixedproject.variant.download.DownloadStatus
import org.comixedproject.variant.model.catalog.CatalogPublication
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DownloadRecordStoreTest {

  @Test
  fun `save and find download preserves publication and progress`() {
    val context = RuntimeEnvironment.getApplication()
    val driver = AndroidSqliteDriver(VariantDb.Schema, context, null)
    val store = SqlDelightDownloadRecordStore(driver)

    try {
      val record = sampleRecord()

      store.save(record)

      assertEquals(record, store.find(record.id))
    } finally {
      driver.close()
    }
  }

  @Test
  fun `get all returns downloads newest first`() {
    val context = RuntimeEnvironment.getApplication()
    val driver = AndroidSqliteDriver(VariantDb.Schema, context, null)
    val store = SqlDelightDownloadRecordStore(driver)

    try {
      val older = sampleRecord(id = "older", createdAt = 100L)
      val newer = sampleRecord(id = "newer", createdAt = 200L)

      store.save(older)
      store.save(newer)

      assertEquals(listOf(newer, older), store.getAll())
    } finally {
      driver.close()
    }
  }

  @Test
  fun `save replaces existing download`() {
    val context = RuntimeEnvironment.getApplication()
    val driver = AndroidSqliteDriver(VariantDb.Schema, context, null)
    val store = SqlDelightDownloadRecordStore(driver)

    try {
      val original = sampleRecord()
      val updated =
        original.copy(
          status = DownloadStatus.DOWNLOADING,
          downloadedBytes = 512L,
          totalBytes = 1024L,
          updatedAt = 200L,
        )

      store.save(original)
      store.save(updated)

      assertEquals(updated, store.find(original.id))
    } finally {
      driver.close()
    }
  }

  @Test
  fun `delete removes only requested download`() {
    val context = RuntimeEnvironment.getApplication()
    val driver = AndroidSqliteDriver(VariantDb.Schema, context, null)
    val store = SqlDelightDownloadRecordStore(driver)

    try {
      val first = sampleRecord(id = "first")
      val second = sampleRecord(id = "second")

      store.save(first)
      store.save(second)
      store.delete(first.id)

      assertNull(store.find(first.id))
      assertEquals(listOf(second), store.getAll())
    } finally {
      driver.close()
    }
  }

  @Test
  fun `clear removes all downloads`() {
    val context = RuntimeEnvironment.getApplication()
    val driver = AndroidSqliteDriver(VariantDb.Schema, context, null)
    val store = SqlDelightDownloadRecordStore(driver)

    try {
      store.save(sampleRecord(id = "first"))
      store.save(sampleRecord(id = "second"))

      store.clear()

      assertEquals(emptyList(), store.getAll())
    } finally {
      driver.close()
    }
  }

  private fun sampleRecord(id: String = "download-1", createdAt: Long = 100L) =
    DownloadItem(
      id = id,
      catalogId = "catalog-1",
      catalogName = "Example Catalog",
      publication =
        CatalogPublication(identifier = "comic-1", title = "Example Comic", authors = emptyList()),
      acquisitionUrl = "https://example.com/comic.cbz",
      mediaType = "application/vnd.comicbook+zip",
      destinationFilename = "Example Comic.cbz",
      status = DownloadStatus.QUEUED,
      downloadedBytes = 0L,
      totalBytes = null,
      errorMessage = null,
      createdAt = createdAt,
      updatedAt = createdAt,
    )
}
