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
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class CatalogCacheTest {

  @Test
  fun `save and find cached response`() {
    val context = RuntimeEnvironment.getApplication()
    val driver = AndroidSqliteDriver(VariantDb.Schema, context, null)
    val cache = CatalogCache(driver)

    try {
      val entry =
        CatalogCacheEntry(
          url = "https://example.com/catalog.json",
          responseBody = """{"metadata":{"title":"Example Catalog"}}""".toByteArray(),
          fetchedAt = 1_765_200_000_000L,
          etag = "\"catalog-v1\"",
          lastModified = "Tue, 08 Dec 2026 12:00:00 GMT",
          cacheControl = "max-age=3600",
          expires = "Tue, 08 Dec 2026 13:00:00 GMT",
          contentType = "application/opds+json",
        )

      cache.save(entry)

      val result = cache.find(entry.url)

      assertEquals(entry.url, result?.url)
      assertContentEquals(entry.responseBody, result?.responseBody)
      assertEquals(entry.fetchedAt, result?.fetchedAt)
      assertEquals(entry.etag, result?.etag)
      assertEquals(entry.lastModified, result?.lastModified)
      assertEquals(entry.cacheControl, result?.cacheControl)
      assertEquals(entry.expires, result?.expires)
      assertEquals(entry.contentType, result?.contentType)
    } finally {
      driver.close()
    }
  }

  @Test
  fun `find returns null when response is not cached`() {
    val context = RuntimeEnvironment.getApplication()
    val driver = AndroidSqliteDriver(VariantDb.Schema, context, null)
    val cache = CatalogCache(driver)

    try {
      assertNull(cache.find("https://example.com/missing.json"))
    } finally {
      driver.close()
    }
  }

  @Test
  fun `save replaces existing response for the same URL`() {
    val context = RuntimeEnvironment.getApplication()
    val driver = AndroidSqliteDriver(VariantDb.Schema, context, null)
    val cache = CatalogCache(driver)

    try {
      val url = "https://example.com/catalog.json"

      cache.save(
        CatalogCacheEntry(url = url, responseBody = "original".toByteArray(), fetchedAt = 100L)
      )

      cache.save(
        CatalogCacheEntry(
          url = url,
          responseBody = "updated".toByteArray(),
          fetchedAt = 200L,
          etag = "\"v2\"",
        )
      )

      val result = cache.find(url)

      assertContentEquals("updated".toByteArray(), result?.responseBody)
      assertEquals(200L, result?.fetchedAt)
      assertEquals("\"v2\"", result?.etag)
    } finally {
      driver.close()
    }
  }

  @Test
  fun `delete removes only the requested response`() {
    val context = RuntimeEnvironment.getApplication()
    val driver = AndroidSqliteDriver(VariantDb.Schema, context, null)
    val cache = CatalogCache(driver)

    try {
      val firstUrl = "https://example.com/first.json"
      val secondUrl = "https://example.com/second.json"

      cache.save(
        CatalogCacheEntry(url = firstUrl, responseBody = "first".toByteArray(), fetchedAt = 100L)
      )
      cache.save(
        CatalogCacheEntry(url = secondUrl, responseBody = "second".toByteArray(), fetchedAt = 200L)
      )

      cache.delete(firstUrl)

      assertNull(cache.find(firstUrl))
      assertEquals(secondUrl, cache.find(secondUrl)?.url)
    } finally {
      driver.close()
    }
  }

  @Test
  fun `clear removes all cached responses`() {
    val context = RuntimeEnvironment.getApplication()
    val driver = AndroidSqliteDriver(VariantDb.Schema, context, null)
    val cache = CatalogCache(driver)

    try {
      val firstUrl = "https://example.com/first.json"
      val secondUrl = "https://example.com/second.json"

      cache.save(
        CatalogCacheEntry(url = firstUrl, responseBody = "first".toByteArray(), fetchedAt = 100L)
      )
      cache.save(
        CatalogCacheEntry(url = secondUrl, responseBody = "second".toByteArray(), fetchedAt = 200L)
      )

      cache.clear()

      assertNull(cache.find(firstUrl))
      assertNull(cache.find(secondUrl))
    } finally {
      driver.close()
    }
  }
}
