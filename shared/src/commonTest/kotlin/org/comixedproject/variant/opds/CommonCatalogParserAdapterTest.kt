/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License
 * as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CommonCatalogParserAdapterTest {

  private val catalogUrl = "https://example.com/catalog/"

  private val opds1 =
    """
    <?xml version="1.0" encoding="UTF-8"?>
    <feed xmlns="http://www.w3.org/2005/Atom">
      <id>https://example.com/catalog</id>
      <title>OPDS 1 Catalog</title>
    </feed>
    """
      .trimIndent()

  private val opds2 =
    """
    {
      "metadata": {
        "title": "OPDS 2 Catalog"
      }
    }
    """
      .trimIndent()

  @Test
  fun `parse dispatches OPDS 1 XML`() {
    val feed =
      CommonCatalogParserAdapter.parse(bytes = opds1.encodeToByteArray(), catalogUrl = catalogUrl)

    assertEquals("OPDS 1 Catalog", feed.title)
  }

  @Test
  fun `parse dispatches OPDS 2 JSON`() {
    val feed =
      CommonCatalogParserAdapter.parse(bytes = opds2.encodeToByteArray(), catalogUrl = catalogUrl)

    assertEquals("OPDS 2 Catalog", feed.title)
  }

  @Test
  fun `parse skips leading whitespace`() {
    val feed =
      CommonCatalogParserAdapter.parse(
        bytes = " \t\r\n$opds2".encodeToByteArray(),
        catalogUrl = catalogUrl,
      )

    assertEquals("OPDS 2 Catalog", feed.title)
  }

  @Test
  fun `parse skips UTF-8 byte order mark`() {
    val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + opds1.encodeToByteArray()

    val feed = CommonCatalogParserAdapter.parse(bytes = bytes, catalogUrl = catalogUrl)

    assertEquals("OPDS 1 Catalog", feed.title)
  }

  @Test
  fun `parse rejects empty response`() {
    assertFailsWith<IllegalArgumentException> {
      CommonCatalogParserAdapter.parse(bytes = byteArrayOf(), catalogUrl = catalogUrl)
    }
  }

  @Test
  fun `parse rejects unsupported response format`() {
    assertFailsWith<IllegalArgumentException> {
      CommonCatalogParserAdapter.parse(
        bytes = "not an OPDS catalog".encodeToByteArray(),
        catalogUrl = catalogUrl,
      )
    }
  }
}
