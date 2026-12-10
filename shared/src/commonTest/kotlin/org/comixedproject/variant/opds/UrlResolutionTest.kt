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

import kotlin.test.Test
import kotlin.test.assertEquals

class UrlResolutionTest {

  private val baseUrl = "https://example.com/catalog/books/123.json"

  @Test
  fun `resolve relative URL`() {
    assertEquals(
      "https://example.com/catalog/books/downloads/123.epub",
      CatalogUrlResolver.resolve(baseUrl, "downloads/123.epub"),
    )
  }

  @Test
  fun `resolve root relative URL`() {
    assertEquals(
      "https://example.com/downloads/123.epub",
      CatalogUrlResolver.resolve(baseUrl, "/downloads/123.epub"),
    )
  }

  @Test
  fun `resolve parent directory URL`() {
    assertEquals(
      "https://example.com/catalog/downloads/123.epub",
      CatalogUrlResolver.resolve(baseUrl, "../downloads/123.epub"),
    )
  }

  @Test
  fun `resolve multiple parent directories`() {
    assertEquals(
      "https://example.com/downloads/123.epub",
      CatalogUrlResolver.resolve(baseUrl, "../../downloads/123.epub"),
    )
  }

  @Test
  fun `preserve absolute URL`() {
    assertEquals(
      "https://other.example.com/book.epub",
      CatalogUrlResolver.resolve(baseUrl, "https://other.example.com/book.epub"),
    )
  }

  @Test
  fun `preserve query and fragment`() {
    assertEquals(
      "https://example.com/catalog/downloads/123.epub?token=abc#page",
      CatalogUrlResolver.resolve(baseUrl, "../downloads/123.epub?token=abc#page"),
    )
  }

  @Test
  fun `resolve scheme relative URL`() {
    assertEquals(
      "https://other.example.com/catalog",
      CatalogUrlResolver.resolve(baseUrl, "//other.example.com/catalog"),
    )
  }

  @Test
  fun `resolve query only reference`() {
    assertEquals(
      "https://example.com/catalog/books/123.json?page=2",
      CatalogUrlResolver.resolve(baseUrl, "?page=2"),
    )
  }

  @Test
  fun `resolve fragment only reference`() {
    assertEquals(
      "https://example.com/catalog/books/123.json#section",
      CatalogUrlResolver.resolve(baseUrl, "#section"),
    )
  }

  @Test
  fun `resolve empty reference`() {
    assertEquals(baseUrl, CatalogUrlResolver.resolve(baseUrl, ""))
  }
}
