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

package org.comixedproject.variant.catalog

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.comixedproject.variant.database.CatalogCacheEntry
import org.comixedproject.variant.database.CatalogResponseStore
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.comixedproject.variant.model.catalog.CatalogFeed
import org.comixedproject.variant.opds.CatalogParser
import org.comixedproject.variant.opds.CommonCatalogParserAdapter

class CatalogRepositoryTest {
  private val catalogUrl = "https://example.com/opds"

  @Test
  fun `loadCatalog returns parsed feed`() = runTest {
    val expected = CatalogFeed(title = "Test catalog", href = catalogUrl)
    val repository =
      repository(
        responseBody = """{"metadata":{"title":"Test catalog"}}""",
        parser = { _, url ->
          assertEquals(catalogUrl, url)
          expected
        },
      )

    val actual = repository.loadCatalog(catalogUrl)

    assertEquals(expected, actual)
  }

  @Test
  fun `loadCatalog throws HTTP exception for unsuccessful response`() = runTest {
    val repository =
      repository(
        status = HttpStatusCode.NotFound,
        parser = { _, _ -> error("Parser should not be called") },
      )

    val exception = assertFailsWith<CatalogHttpException> { repository.loadCatalog(catalogUrl) }

    assertEquals(catalogUrl, exception.catalogUrl)
    assertEquals(404, exception.statusCode)
  }

  @Test
  fun `loadCatalog wraps network failures`() = runTest {
    val cause = IllegalStateException("Connection failed")
    val client = HttpClient(MockEngine { throw cause })
    val repository =
      CatalogRepository(
        client,
        FakeCatalogParser { _, _ -> error("Parser should not be called") },
        InMemoryCatalogResponseStore(),
      )

    val exception = assertFailsWith<CatalogNetworkException> { repository.loadCatalog(catalogUrl) }

    assertEquals(catalogUrl, exception.catalogUrl)
    assertEquals(IllegalStateException::class, exception.cause!!::class)
    assertEquals("Connection failed", exception.cause?.message)

    client.close()
  }

  @Test
  fun `loadCatalog wraps parser failures`() = runTest {
    val cause = IllegalArgumentException("Invalid OPDS document")
    val repository = repository(parser = { _, _ -> throw cause })

    val exception = assertFailsWith<InvalidCatalogException> { repository.loadCatalog(catalogUrl) }

    assertEquals(catalogUrl, exception.catalogUrl)
    assertSame(cause, exception.cause)
  }

  @Test
  fun `loadCatalog propagates parser cancellation`() = runTest {
    val cause = CancellationException("Parsing cancelled")
    val repository = repository(parser = { _, _ -> throw cause })

    val exception = assertFailsWith<CancellationException> { repository.loadCatalog(catalogUrl) }

    assertSame(cause, exception)
  }

  @Test
  fun `loadCatalog requests supported OPDS media types`() = runTest {
    var acceptHeaders: List<String> = emptyList()

    val client =
      HttpClient(
        MockEngine { request ->
          acceptHeaders = request.headers.getAll(HttpHeaders.Accept).orEmpty()

          respond(
            content = "<feed/>",
            status = HttpStatusCode.OK,
            headers = headersOf(HttpHeaders.ContentType, "application/octet-stream"),
          )
        }
      )

    val repository =
      CatalogRepository(
        client,
        FakeCatalogParser { _, _ -> CatalogFeed(title = "Test catalog", href = catalogUrl) },
        InMemoryCatalogResponseStore(),
      )

    repository.loadCatalog(catalogUrl)

    val acceptedTypes = acceptHeaders.joinToString(",")

    assertEquals(true, acceptedTypes.contains("application/opds+json"))
    assertEquals(true, acceptedTypes.contains("application/atom+xml"))
    assertEquals(true, acceptedTypes.contains("application/json"))
    assertEquals(true, acceptedTypes.contains("application/xml"))

    client.close()
  }

  @Test
  fun `loadCatalog parses OPDS 2 response using common parser`() = runTest {
    val responseBody =
      """
      {
        "metadata": {
          "title": "Integration Test Catalog",
          "numberOfItems": 1
        },
        "publications": [
          {
            "metadata": {
              "identifier": "urn:comic:123",
              "title": "Example Comic #1"
            },
            "links": [
              {
                "rel": "http://opds-spec.org/acquisition",
                "href": "books/123.epub",
                "type": "application/epub+zip"
              }
            ]
          }
        ]
      }
      """
        .trimIndent()

    val client =
      HttpClient(
        MockEngine {
          respond(
            content = responseBody,
            status = HttpStatusCode.OK,
            headers = headersOf(HttpHeaders.ContentType, "application/opds+json"),
          )
        }
      )

    val repository =
      CatalogRepository(client, CommonCatalogParserAdapter, InMemoryCatalogResponseStore())

    val feed = repository.loadCatalog(catalogUrl)

    assertEquals("Integration Test Catalog", feed.title)
    assertEquals(1, feed.numberOfItems)
    assertEquals(1, feed.publications.size)
    assertEquals("Example Comic #1", feed.publications.single().title)
    assertEquals(
      "https://example.com/books/123.epub",
      feed.publications.single().acquisitionLinks.single().href,
    )

    client.close()
  }

  @Test
  fun `loadCatalog reuses a fresh cached response`() = runTest {
    val now = Instant.parse("2026-01-01T00:30:00Z")
    val cache = InMemoryCatalogResponseStore()
    cache.save(
      CatalogCacheEntry(
        url = catalogUrl,
        responseBody = "cached".encodeToByteArray(),
        fetchedAt = Instant.parse("2026-01-01T00:00:00Z").toEpochMilliseconds(),
        cacheControl = "max-age=3600",
      )
    )

    var requestCount = 0
    val client =
      HttpClient(
        MockEngine {
          requestCount++
          error("A fresh cached response should not trigger a request")
        }
      )

    val expected = CatalogFeed(title = "Cached", href = catalogUrl)
    val repository =
      CatalogRepository(client, FakeCatalogParser { _, _ -> expected }, cache, MutableClock(now))

    try {
      assertEquals(expected, repository.loadCatalog(catalogUrl))
      assertEquals(0, requestCount)
    } finally {
      client.close()
    }
  }

  @Test
  fun `loadCatalog honors Expires when max age is absent`() = runTest {
    val now = Instant.parse("2026-01-01T00:30:00Z")
    val cache = InMemoryCatalogResponseStore()
    cache.save(
      CatalogCacheEntry(
        url = catalogUrl,
        responseBody = "cached".encodeToByteArray(),
        fetchedAt = Instant.parse("2026-01-01T00:00:00Z").toEpochMilliseconds(),
        expires = "Thu, 01 Jan 2026 01:00:00 GMT",
      )
    )

    val client =
      HttpClient(MockEngine { error("An unexpired Expires header should allow cache reuse") })
    val expected = CatalogFeed(title = "Cached", href = catalogUrl)
    val repository =
      CatalogRepository(client, FakeCatalogParser { _, _ -> expected }, cache, MutableClock(now))

    try {
      assertEquals(expected, repository.loadCatalog(catalogUrl))
    } finally {
      client.close()
    }
  }

  @Test
  fun `loadCatalog gives max age precedence over Expires`() = runTest {
    val now = Instant.parse("2026-01-01T00:30:00Z")
    val cache = InMemoryCatalogResponseStore()
    cache.save(
      CatalogCacheEntry(
        url = catalogUrl,
        responseBody = "cached".encodeToByteArray(),
        fetchedAt = Instant.parse("2026-01-01T00:00:00Z").toEpochMilliseconds(),
        cacheControl = "max-age=60",
        expires = "Thu, 01 Jan 2026 23:00:00 GMT",
      )
    )

    var requestCount = 0
    val client =
      HttpClient(
        MockEngine {
          requestCount++
          respond(
            content = "fresh",
            status = HttpStatusCode.OK,
            headers = headersOf(HttpHeaders.ContentType, "application/octet-stream"),
          )
        }
      )
    val repository =
      CatalogRepository(
        client,
        FakeCatalogParser { _, _ -> CatalogFeed(title = "Fresh", href = catalogUrl) },
        cache,
        MutableClock(now),
      )

    try {
      val feed = repository.loadCatalog(catalogUrl)

      assertEquals("Fresh", feed.title)
      assertEquals(1, requestCount)
    } finally {
      client.close()
    }
  }

  @Test
  fun `loadCatalog does not reuse a response marked no cache`() = runTest {
    val now = Instant.parse("2026-01-01T00:30:00Z")
    val cache = InMemoryCatalogResponseStore()
    cache.save(
      CatalogCacheEntry(
        url = catalogUrl,
        responseBody = "cached".encodeToByteArray(),
        fetchedAt = Instant.parse("2026-01-01T00:00:00Z").toEpochMilliseconds(),
        cacheControl = "max-age=3600, no-cache",
        etag = "\"catalog-v1\"",
      )
    )

    var conditionalHeader: String? = null
    val client =
      HttpClient(
        MockEngine { request ->
          conditionalHeader = request.headers[HttpHeaders.IfNoneMatch]
          respond(content = "", status = HttpStatusCode.NotModified)
        }
      )
    val repository =
      CatalogRepository(
        client,
        FakeCatalogParser { _, _ -> CatalogFeed(title = "Cached", href = catalogUrl) },
        cache,
        MutableClock(now),
      )

    try {
      repository.loadCatalog(catalogUrl)

      assertEquals("\"catalog-v1\"", conditionalHeader)
    } finally {
      client.close()
    }
  }

  @Test
  fun `loadCatalog does not store a response marked no store`() = runTest {
    val cache = InMemoryCatalogResponseStore()
    val client =
      HttpClient(
        MockEngine {
          respond(
            content = "fresh",
            status = HttpStatusCode.OK,
            headers =
              headersOf(
                HttpHeaders.ContentType to listOf("application/octet-stream"),
                HttpHeaders.CacheControl to listOf("no-store"),
              ),
          )
        }
      )
    val repository =
      CatalogRepository(
        client,
        FakeCatalogParser { _, _ -> CatalogFeed(title = "Fresh", href = catalogUrl) },
        cache,
      )

    try {
      repository.loadCatalog(catalogUrl)

      assertEquals(null, cache.find(catalogUrl))
    } finally {
      client.close()
    }
  }

  @Test
  fun `loadCatalog preserves cached response when refresh fails`() = runTest {
    val cachedEntry =
      CatalogCacheEntry(
        url = catalogUrl,
        responseBody = "cached".encodeToByteArray(),
        fetchedAt = Instant.parse("2026-01-01T00:00:00Z").toEpochMilliseconds(),
        etag = "\"catalog-v1\"",
        cacheControl = "max-age=3600",
      )
    val cache = InMemoryCatalogResponseStore()
    cache.save(cachedEntry)

    val client =
      HttpClient(
        MockEngine {
          respond(content = "Server unavailable", status = HttpStatusCode.ServiceUnavailable)
        }
      )
    val repository =
      CatalogRepository(
        client,
        FakeCatalogParser { _, _ -> CatalogFeed(title = "Cached", href = catalogUrl) },
        cache,
        MutableClock(Instant.parse("2026-01-01T00:30:00Z")),
      )

    try {
      assertFailsWith<CatalogHttpException> {
        repository.loadCatalog(catalogUrl, forceRefresh = true)
      }

      assertEquals(cachedEntry, cache.find(catalogUrl))
    } finally {
      client.close()
    }
  }

  @Test
  fun `loadCatalog does not reuse cache older than seven days`() = runTest {
    val now = Instant.parse("2026-01-10T00:00:00Z")
    val cache = InMemoryCatalogResponseStore()
    cache.save(
      CatalogCacheEntry(
        url = catalogUrl,
        responseBody = "cached".encodeToByteArray(),
        fetchedAt = Instant.parse("2026-01-01T00:00:00Z").toEpochMilliseconds(),
        expires = "Sat, 31 Jan 2026 00:00:00 GMT",
      )
    )

    var requestCount = 0
    val client =
      HttpClient(
        MockEngine {
          requestCount++
          respond(
            content = "fresh",
            status = HttpStatusCode.OK,
            headers = headersOf(HttpHeaders.ContentType, "application/octet-stream"),
          )
        }
      )
    val repository =
      CatalogRepository(
        client,
        FakeCatalogParser { _, _ -> CatalogFeed(title = "Fresh", href = catalogUrl) },
        cache,
        MutableClock(now),
      )

    try {
      repository.loadCatalog(catalogUrl)

      assertEquals(1, requestCount)
    } finally {
      client.close()
    }
  }

  @Test
  fun `loadCatalog sends basic authentication to configured catalog origin`() = runTest {
    var authorization: String? = null
    val client =
      HttpClient(
        MockEngine { request ->
          authorization = request.headers[HttpHeaders.Authorization]
          respond(content = "<feed/>", status = HttpStatusCode.OK)
        }
      )
    val connection =
      CatalogConnection(
        configuration = CatalogConfiguration(name = "Test", rootUrl = catalogUrl),
        credentials = CatalogCredentials(username = "reader", password = "secret"),
      )
    val repository =
      CatalogRepository(
        client,
        FakeCatalogParser { _, _ -> CatalogFeed(title = "Authenticated", href = catalogUrl) },
        InMemoryCatalogResponseStore(),
      )

    try {
      repository.loadCatalog(connection, catalogUrl)

      assertEquals("Basic cmVhZGVyOnNlY3JldA==", authorization)
    } finally {
      client.close()
    }
  }

  @Test
  fun `loadCatalog does not send basic authentication to a different origin`() = runTest {
    val externalUrl = "https://other.example.com/opds"
    var authorization: String? = null
    val client =
      HttpClient(
        MockEngine { request ->
          authorization = request.headers[HttpHeaders.Authorization]
          respond(content = "<feed/>", status = HttpStatusCode.OK)
        }
      )
    val connection =
      CatalogConnection(
        configuration = CatalogConfiguration(name = "Test", rootUrl = catalogUrl),
        credentials = CatalogCredentials(username = "reader", password = "secret"),
      )
    val repository =
      CatalogRepository(
        client,
        FakeCatalogParser { _, _ -> CatalogFeed(title = "External", href = externalUrl) },
        InMemoryCatalogResponseStore(),
      )

    try {
      repository.loadCatalog(connection, externalUrl)

      assertEquals(null, authorization)
    } finally {
      client.close()
    }
  }

  @Test
  fun `loadCatalog does not forward authentication across redirects`() = runTest {
    val externalUrl = "https://other.example.com/opds"
    val requests = mutableListOf<Pair<String, String?>>()
    val client =
      HttpClient(
        MockEngine { request ->
          requests.add(request.url.toString() to request.headers[HttpHeaders.Authorization])

          if (request.url.toString() == catalogUrl) {
            respond(
              content = "",
              status = HttpStatusCode.Found,
              headers = headersOf(HttpHeaders.Location, externalUrl),
            )
          } else {
            respond(content = "<feed/>", status = HttpStatusCode.OK)
          }
        }
      )
    val connection =
      CatalogConnection(
        configuration = CatalogConfiguration(name = "Test", rootUrl = catalogUrl),
        credentials = CatalogCredentials(username = "reader", password = "secret"),
      )
    val repository =
      CatalogRepository(
        client,
        FakeCatalogParser { _, _ -> CatalogFeed(title = "External", href = externalUrl) },
        InMemoryCatalogResponseStore(),
      )

    try {
      repository.loadCatalog(connection, catalogUrl)

      assertEquals(
        listOf(catalogUrl to "Basic cmVhZGVyOnNlY3JldA==", externalUrl to null),
        requests,
      )
    } finally {
      client.close()
    }
  }

  @Test
  fun `loadCover returns image bytes and sends basic authentication`() = runTest {
    val expectedBytes = byteArrayOf(1, 2, 3, 4)
    var authorization: String? = null
    var accept: String? = null
    val client =
      HttpClient(
        MockEngine { request ->
          authorization = request.headers[HttpHeaders.Authorization]
          accept = request.headers[HttpHeaders.Accept]
          respond(
            content = expectedBytes,
            status = HttpStatusCode.OK,
            headers = headersOf(HttpHeaders.ContentType, "image/png"),
          )
        }
      )
    val connection =
      CatalogConnection(
        configuration = CatalogConfiguration(name = "Test", rootUrl = catalogUrl),
        credentials = CatalogCredentials(username = "reader", password = "secret"),
      )
    val repository =
      CatalogRepository(
        client,
        FakeCatalogParser { _, _ -> CatalogFeed(title = "Test", href = catalogUrl) },
        InMemoryCatalogResponseStore(),
      )

    try {
      val actual = repository.loadCover(connection, "$catalogUrl/covers/1.png")

      assertEquals(expectedBytes.toList(), actual?.toList())
      assertEquals("image/*", accept)
      assertEquals("Basic cmVhZGVyOnNlY3JldA==", authorization)
    } finally {
      client.close()
    }
  }

  @Test
  fun `loadCover does not send basic authentication to a different origin`() = runTest {
    val externalUrl = "https://images.example.net/covers/1.png"
    var authorization: String? = null
    val client =
      HttpClient(
        MockEngine { request ->
          authorization = request.headers[HttpHeaders.Authorization]
          respond(content = byteArrayOf(5, 6, 7), status = HttpStatusCode.OK)
        }
      )
    val connection =
      CatalogConnection(
        configuration = CatalogConfiguration(name = "Test", rootUrl = catalogUrl),
        credentials = CatalogCredentials(username = "reader", password = "secret"),
      )
    val repository =
      CatalogRepository(
        client,
        FakeCatalogParser { _, _ -> CatalogFeed(title = "Test", href = catalogUrl) },
        InMemoryCatalogResponseStore(),
      )

    try {
      repository.loadCover(connection, externalUrl)

      assertEquals(null, authorization)
    } finally {
      client.close()
    }
  }

  private fun repository(
    responseBody: String = "<feed/>",
    status: HttpStatusCode = HttpStatusCode.OK,
    parser: (ByteArray, String) -> CatalogFeed,
  ): CatalogRepository {
    val client =
      HttpClient(
        MockEngine {
          respond(
            content = responseBody,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, "application/octet-stream"),
          )
        }
      )

    return CatalogRepository(client, FakeCatalogParser(parser), InMemoryCatalogResponseStore())
  }

  private class InMemoryCatalogResponseStore : CatalogResponseStore {
    private val entries = mutableMapOf<String, CatalogCacheEntry>()

    override fun find(url: String): CatalogCacheEntry? = entries[url]

    override fun save(entry: CatalogCacheEntry) {
      entries[entry.url] = entry
    }

    override fun delete(url: String) {
      entries.remove(url)
    }

    override fun clear() {
      entries.clear()
    }
  }

  private class FakeCatalogParser(private val parseFunction: (ByteArray, String) -> CatalogFeed) :
    CatalogParser {
    override fun parse(bytes: ByteArray, catalogUrl: String): CatalogFeed =
      parseFunction(bytes, catalogUrl)
  }

  private class MutableClock(private val instant: Instant) : Clock {
    override fun now(): Instant = instant
  }
}
