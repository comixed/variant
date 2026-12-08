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

package org.comixedproject.variant.opds

import io.ktor.http.URLBuilder
import io.ktor.http.takeFrom

internal object CatalogUrlResolver {

  fun resolve(baseUrl: String, href: String): String {
    val builder = URLBuilder(baseUrl).takeFrom(href)
    val segments = builder.encodedPathSegments
    val normalized = mutableListOf<String>()

    segments.forEachIndexed { index, segment ->
      when (segment) {
        "." -> {
          if (index == segments.lastIndex) normalized.add("")
        }
        ".." -> {
          val lastSegment = normalized.indexOfLast { it.isNotEmpty() }
          if (lastSegment >= 0) normalized.removeAt(lastSegment)
          if (index == segments.lastIndex) normalized.add("")
        }
        else -> normalized.add(segment)
      }
    }

    builder.encodedPathSegments = normalized
    return builder.build().toString()
  }
}
