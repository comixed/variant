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

import org.comixedproject.variant.model.catalog.CatalogFeed

object ReadiumCatalogParserAdapter : CatalogParser {

  override fun parse(bytes: ByteArray, catalogUrl: String): CatalogFeed {
    val firstByte = firstContentByte(bytes)

    return when (firstByte) {
      '{'.code,
      '['.code -> ReadiumCatalogParser.parseOpds2(bytes, catalogUrl)
      '<'.code -> ReadiumCatalogParser.parseOpds1(bytes, catalogUrl)
      else -> throw IllegalArgumentException("Unrecognized OPDS catalog response format")
    } ?: throw IllegalArgumentException("The response does not contain an OPDS feed")
  }

  private fun firstContentByte(bytes: ByteArray): Int {
    var index = 0

    // Skip an optional UTF-8 byte-order mark.
    if (
      bytes.size >= 3 &&
        bytes[0] == 0xEF.toByte() &&
        bytes[1] == 0xBB.toByte() &&
        bytes[2] == 0xBF.toByte()
    ) {
      index = 3
    }

    while (index < bytes.size) {
      val value = bytes[index].toInt() and 0xFF

      if (value != ' '.code && value != '\t'.code && value != '\r'.code && value != '\n'.code) {
        return value
      }

      index++
    }

    throw IllegalArgumentException("The OPDS catalog response is empty")
  }
}
