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
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.comixedproject.variant.database.CatalogCacheEntry
import org.comixedproject.variant.database.CatalogResponseStore
import org.comixedproject.variant.model.catalog.CatalogFeed
import org.comixedproject.variant.opds.CatalogParser

class CatalogRepository(
  private val httpClient: HttpClient,
  private val parser: CatalogParser,
  private val cache: CatalogResponseStore,
  private val clock: Clock = Clock.System,
) {
  fun loadCachedCatalog(catalogUrl: String): CatalogFeed? =
    cache.find(catalogUrl)?.let(::parseCached)

  suspend fun loadCatalog(catalogUrl: String, forceRefresh: Boolean = false): CatalogFeed {
    val cached = cache.find(catalogUrl)

    if (!forceRefresh && cached != null && isFresh(cached, clock.now())) {
      return parseCached(cached)
    }

    val response =
      try {
        httpClient.get(catalogUrl) {
          headers.append(HttpHeaders.Accept, "application/opds+json")
          headers.append(HttpHeaders.Accept, "application/atom+xml")
          headers.append(HttpHeaders.Accept, "application/json")
          headers.append(HttpHeaders.Accept, "application/xml")

          cached?.etag?.let { headers.append(HttpHeaders.IfNoneMatch, it) }
          cached?.lastModified?.let { headers.append(HttpHeaders.IfModifiedSince, it) }
        }
      } catch (exception: CancellationException) {
        throw exception
      } catch (exception: Exception) {
        throw CatalogNetworkException(catalogUrl, exception)
      }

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

    val bytes =
      try {
        response.body<ByteArray>()
      } catch (exception: CancellationException) {
        throw exception
      } catch (exception: Exception) {
        throw CatalogNetworkException(catalogUrl, exception)
      }

    val entry =
      CatalogCacheEntry(
        url = catalogUrl,
        responseBody = bytes,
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
  }
}
