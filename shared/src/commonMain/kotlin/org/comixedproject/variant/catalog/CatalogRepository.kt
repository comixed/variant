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
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.isSuccess
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.comixedproject.variant.database.CatalogCacheEntry
import org.comixedproject.variant.database.CatalogResponseStore
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.comixedproject.variant.model.catalog.CatalogFeed
import org.comixedproject.variant.opds.CatalogParser
import org.comixedproject.variant.opds.CatalogUrlResolver

class CatalogRepository(
  private val httpClient: HttpClient,
  private val parser: CatalogParser,
  private val cache: CatalogResponseStore,
  private val clock: Clock = Clock.System,
) {
  fun loadCachedCatalog(catalogUrl: String): CatalogFeed? =
    cache.find(catalogUrl)?.let(::parseCached)

  suspend fun loadCatalog(catalogUrl: String, forceRefresh: Boolean = false): CatalogFeed =
    loadCatalogInternal(catalogUrl, forceRefresh, null)

  suspend fun loadCatalog(
    connection: CatalogConnection,
    catalogUrl: String = connection.configuration.rootUrl,
    forceRefresh: Boolean = false,
  ): CatalogFeed = loadCatalogInternal(catalogUrl, forceRefresh, connection)

  suspend fun loadCover(connection: CatalogConnection, imageUrl: String): ByteArray? {
    val response = executeGet(imageUrl, null, connection, imageAccept = true)

    if (!response.status.isSuccess()) {
      throw CatalogHttpException(imageUrl, response.status.value)
    }

    return response.body
  }

  private suspend fun loadCatalogInternal(
    catalogUrl: String,
    forceRefresh: Boolean,
    connection: CatalogConnection?,
  ): CatalogFeed {
    val cached = cache.find(catalogUrl)

    if (!forceRefresh && cached != null && isFresh(cached, clock.now())) {
      return parseCached(cached)
    }

    val response = executeGet(catalogUrl, cached, connection)

    val fetchedAt = clock.now().toEpochMilliseconds()

    if (response.status == HttpStatusCode.NotModified && cached != null) {
      val refreshed =
        cached.copy(
          fetchedAt = fetchedAt,
          etag = response.headers[HttpHeaders.ETag] ?: cached.etag,
          lastModified = response.headers[HttpHeaders.LastModified] ?: cached.lastModified,
          cacheControl = response.headers[HttpHeaders.CacheControl] ?: cached.cacheControl,
          expires = response.headers[HttpHeaders.Expires] ?: cached.expires,
        )

      if (hasDirective(refreshed.cacheControl, "no-store")) {
        cache.delete(catalogUrl)
      } else {
        cache.save(refreshed)
      }

      return parseCached(refreshed)
    }

    if (!response.status.isSuccess()) {
      throw CatalogHttpException(catalogUrl, response.status.value)
    }

    val entry =
      CatalogCacheEntry(
        url = catalogUrl,
        responseBody = response.body,
        fetchedAt = fetchedAt,
        etag = response.headers[HttpHeaders.ETag],
        lastModified = response.headers[HttpHeaders.LastModified],
        cacheControl = response.headers[HttpHeaders.CacheControl],
        expires = response.headers[HttpHeaders.Expires],
        contentType = response.headers[HttpHeaders.ContentType],
      )

    val feed = parse(entry.responseBody, catalogUrl)

    if (hasDirective(entry.cacheControl, "no-store")) {
      cache.delete(catalogUrl)
    } else {
      cache.save(entry)
    }

    return feed
  }

  private suspend fun executeGet(
    catalogUrl: String,
    cached: CatalogCacheEntry?,
    connection: CatalogConnection?,
    imageAccept: Boolean = false,
  ): CatalogHttpResponse {
    val client = httpClient.config { followRedirects = false }

    try {
      var currentUrl = catalogUrl
      var redirectCount = 0

      while (true) {
        val response =
          client.get(currentUrl) {
            if (imageAccept) {
              headers.append(HttpHeaders.Accept, "image/*")
            } else {
              headers.append(HttpHeaders.Accept, "application/opds+json")
              headers.append(HttpHeaders.Accept, "application/atom+xml")
              headers.append(HttpHeaders.Accept, "application/json")
              headers.append(HttpHeaders.Accept, "application/xml")
            }

            if (redirectCount == 0) {
              cached?.etag?.let { headers.append(HttpHeaders.IfNoneMatch, it) }
              cached?.lastModified?.let { headers.append(HttpHeaders.IfModifiedSince, it) }
            }

            val credentials = connection?.credentials
            if (credentials != null && sameOrigin(connection.configuration.rootUrl, currentUrl)) {
              headers.append(HttpHeaders.Authorization, basicAuthorization(credentials))
            }
          }

        val bytes = response.body<ByteArray>()
        if (!response.status.isRedirect()) {
          return CatalogHttpResponse(response.status, response.headers, bytes)
        }

        val location =
          response.headers[HttpHeaders.Location]
            ?: return CatalogHttpResponse(response.status, response.headers, bytes)

        if (redirectCount >= MAX_REDIRECTS) {
          throw IllegalStateException("Catalog request exceeded the redirect limit")
        }

        currentUrl = CatalogUrlResolver.resolve(currentUrl, location)
        redirectCount++
      }
    } catch (exception: CancellationException) {
      throw exception
    } catch (exception: Exception) {
      throw CatalogNetworkException(catalogUrl, exception)
    } finally {
      client.close()
    }
  }

  private fun sameOrigin(firstUrl: String, secondUrl: String): Boolean =
    origin(firstUrl) == origin(secondUrl)

  private fun origin(url: String): Origin {
    val builder = URLBuilder(url)
    val port = if (builder.port == 0) builder.protocol.defaultPort else builder.port
    return Origin(
      scheme = builder.protocol.name.lowercase(),
      host = builder.host.lowercase(),
      port = port,
    )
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

  private data class CatalogHttpResponse(
    val status: HttpStatusCode,
    val headers: Headers,
    val body: ByteArray,
  )

  private fun parseCached(entry: CatalogCacheEntry): CatalogFeed =
    parse(entry.responseBody, entry.url)

  private fun parse(bytes: ByteArray, catalogUrl: String): CatalogFeed =
    try {
      parser.parse(bytes, catalogUrl)
    } catch (exception: CancellationException) {
      throw exception
    } catch (exception: Exception) {
      throw InvalidCatalogException(catalogUrl, exception)
    }

  private fun isFresh(entry: CatalogCacheEntry, now: Instant): Boolean {
    if (hasDirective(entry.cacheControl, "no-cache")) return false

    val fetchedAt = Instant.fromEpochMilliseconds(entry.fetchedAt)
    val age = now - fetchedAt

    if (age.isNegative()) return false

    val maxAge =
      entry.cacheControl
        ?.split(',')
        ?.map { it.trim() }
        ?.firstNotNullOfOrNull { directive ->
          if (directive.startsWith("max-age=", ignoreCase = true)) {
            directive.substringAfter('=').trim().trim('"').toLongOrNull()
          } else {
            null
          }
        }

    val serverLifetime =
      when {
        maxAge != null -> maxAge.coerceAtLeast(0) * 1000L
        entry.expires != null -> {
          val expiresAt = parseHttpDate(entry.expires) ?: return false
          (expiresAt - fetchedAt).inWholeMilliseconds.coerceAtLeast(0)
        }
        else -> MAX_CACHE_AGE_MILLIS
      }

    val lifetime = serverLifetime.coerceAtMost(MAX_CACHE_AGE_MILLIS)
    return age.inWholeMilliseconds < lifetime
  }

  private fun hasDirective(cacheControl: String?, name: String): Boolean =
    cacheControl?.split(',')?.any { it.trim().substringBefore('=').equals(name, ignoreCase = true) }
      ?: false

  private fun parseHttpDate(value: String): Instant? {
    // RFC 1123: Wed, 21 Oct 2015 07:28:00 GMT
    return try {
      val parts = value.trim().split(Regex("\\s+"))
      if (parts.size != 6 || parts[5] != "GMT") return null

      val day = parts[1].toInt()
      val month =
        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
          .indexOf(parts[2]) + 1
      if (month == 0) return null

      val year = parts[3].toInt()
      val time = parts[4].split(':')
      if (time.size != 3) return null

      LocalDateTime(
          year = year,
          month = kotlinx.datetime.Month(month),
          day = day,
          hour = time[0].toInt(),
          minute = time[1].toInt(),
          second = time[2].toInt(),
        )
        .toInstant(TimeZone.UTC)
    } catch (_: Exception) {
      null
    }
  }

  private companion object {
    const val MAX_CACHE_AGE_MILLIS = 7L * 24 * 60 * 60 * 1000
    const val MAX_REDIRECTS = 10
  }
}
