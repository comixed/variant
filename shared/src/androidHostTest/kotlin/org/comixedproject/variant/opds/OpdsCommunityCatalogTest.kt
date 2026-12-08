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
 * along with this program. If not, see <http://www.gnu.org/licenses\>
 */

package org.comixedproject.variant.opds

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OpdsCommunityCatalogTest {

  @Test
  fun `parse OPDS Community home catalog`() {
    val bytes =
      assertNotNull(javaClass.classLoader?.getResourceAsStream("opds/opds-community/2.0/home.json"))
        .use { it.readBytes() }

    val feed =
      CommonCatalogParserAdapter.parse(
        bytes = bytes,
        catalogUrl = "https://test.opds.io/2.0/home.json",
      )

    assertEquals("OPDS 2.0 Test Catalog", feed.title)
    assertEquals("https://test.opds.io/2.0/home.json", feed.href)

    assertEquals(1, feed.links.size)
    assertEquals("self", feed.links.single().relations.single())
    assertEquals("https://test.opds.io/2.0/home.json", feed.links.single().href)

    assertEquals(8, feed.navigation.size)
    assertEquals("https://test.opds.io/2.0/navigation.json", feed.navigation.first().href)
    assertEquals("Explore (Navigation Feed)", feed.navigation.first().title)

    assertEquals(3, feed.groups.size)

    val frenchClassics = feed.groups.first { it.title == "French Classics" }
    assertEquals(1, frenchClassics.links.size)
    assertEquals(5, frenchClassics.publications.size)

    val moreNavigation = feed.groups.first { it.title == "More Navigation" }
    assertEquals(2, moreNavigation.navigation.size)
    assertTrue(moreNavigation.publications.isEmpty())

    val englishClassics = feed.groups.first { it.title == "English Classics" }
    assertEquals(3, englishClassics.publications.size)

    assertEquals(2, feed.publications.size)

    val mobyDick = feed.publications.first { it.title == "Moby-Dick" }
    assertEquals("http://www.feedbooks.com/book/54/moby-dick", mobyDick.identifier)
    assertEquals("Herman Melville", mobyDick.authors.single().name)
    assertEquals(1, mobyDick.acquisitionLinks.size)
    assertEquals(
      "https://test.opds.io/assets/moby/file.epub",
      mobyDick.acquisitionLinks.single().href,
    )

    val voyage = frenchClassics.publications.first { it.title == "Voyage au centre de la Terre" }

    assertEquals("Jules Verne", voyage.authors.single().name)
    assertEquals("1864-01-01", voyage.published)
    assertEquals(listOf("Science Fiction", "Action & Aventure"), voyage.subjects)
    assertEquals("https://test.opds.io/assets/centredelaterre/small.jpg", voyage.coverUrl)
    assertEquals(
      "https://test.opds.io/assets/centredelaterre/file.epub",
      voyage.acquisitionLinks.single().href,
    )
  }

  @Test
  fun `parse OPDS Community publication metadata variations`() {
    val bytes =
      assertNotNull(
          javaClass.classLoader?.getResourceAsStream("opds/opds-community/2.0/publications.json")
        )
        .use { it.readBytes() }

    val feed =
      CommonCatalogParserAdapter.parse(
        bytes = bytes,
        catalogUrl = "https://test.opds.io/2.0/publications.json",
      )

    assertEquals(14, feed.publications.size)

    val localizedTitle = feed.publications.first { it.title == "Title in multiple languages" }
    assertEquals("Title in multiple languages", localizedTitle.title)

    val multipleAuthors = feed.publications.first { it.title == "Multiple Authors" }
    assertEquals(listOf("Jules Verne", "Second Author"), multipleAuthors.authors.map { it.name })

    val objectAuthor = feed.publications.first { it.title == "Author Using an Object" }
    assertEquals("Jules Verne", objectAuthor.authors.single().name)
  }
}
