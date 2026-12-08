/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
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
import kotlin.test.assertFails
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class Opds1CatalogParserTest {

  @Test
  fun `parse OPDS 1 feed and publication`() {
    val xml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <feed xmlns="http://www.w3.org/2005/Atom"
            xmlns:dc="http://purl.org/dc/elements/1.1/">
        <id>https://example.com/catalog</id>
        <title>Example Comic Catalog</title>
        <link rel="self"
              href="opds.xml"
              type="application/atom+xml"/>
        <link rel="search"
              href="search.xml"
              type="application/opensearchdescription+xml"
              title="Search"/>
        <link href="browse.xml"
              type="application/atom+xml"
              title="Browse Catalog"/>
        <updated>2026-12-08T12:00:00Z</updated>
        <entry>
          <id>urn:comic:123</id>
          <title>Example Comic #1</title>
          <subtitle>A sample comic subtitle</subtitle>
          <author>
            <name>Jane Writer</name>
          </author>
          <dc:creator>Jane Writer</dc:creator>
          <dc:creator>John Artist</dc:creator>
          <dc:description>A comic book description</dc:description>
          <dc:publisher>Example Publisher</dc:publisher>
          <dc:date>2026-01-15</dc:date>
          <dc:subject>Superhero</dc:subject>
          <link rel="self"
                href="books/123.xml"
                type="application/atom+xml"/>
          <link rel="http://opds-spec.org/acquisition"
                href="books/123.epub"
                type="application/epub+zip"/>
        </entry>
      </feed>
      """
        .trimIndent()

    val feed =
      Opds1CatalogParser.parse(
        bytes = xml.encodeToByteArray(),
        catalogUrl = "https://example.com/catalog/opds.xml",
      )

    assertEquals("Example Comic Catalog", feed.title)
    assertEquals("https://example.com/catalog/opds.xml", feed.href)
    assertTrue(feed.navigation.isEmpty())
    assertTrue(feed.groups.isEmpty())
    assertEquals(1, feed.publications.size)

    val publication = feed.publications.single()

    assertEquals("urn:comic:123", publication.identifier)
    assertEquals("https://example.com/catalog/books/123.xml", publication.href)
    assertEquals("Example Comic #1", publication.title)
    assertEquals("A sample comic subtitle", publication.subtitle)
    assertEquals(3, feed.links.size)
    assertEquals("https://example.com/catalog/opds.xml", feed.links[0].href)
    assertEquals(listOf("self"), feed.links[0].relations)
    assertEquals("https://example.com/catalog/search.xml", feed.links[1].href)
    assertEquals("Search", feed.links[1].title)
    assertEquals(listOf("search"), feed.links[1].relations)
    assertEquals("https://example.com/catalog/browse.xml", feed.links[2].href)
    assertEquals("Browse Catalog", feed.links[2].title)
    assertEquals(listOf("alternate"), feed.links[2].relations)
    assertEquals("A comic book description", publication.description)
    assertEquals("2026-01-15", publication.published)
    assertEquals(listOf("Superhero"), publication.subjects)

    assertEquals(1, publication.authors.size)
    assertEquals("Jane Writer", publication.authors.single().name)
    assertEquals(2, publication.creators.size)
    assertEquals(listOf("Jane Writer", "John Artist"), publication.creators.map { it.name })

    assertEquals(1, publication.publishers.size)
    assertEquals("Example Publisher", publication.publishers.single().name)

    assertEquals(1, publication.acquisitionLinks.size)
    assertEquals(
      "https://example.com/catalog/books/123.epub",
      publication.acquisitionLinks.single().href,
    )
    assertEquals("application/epub+zip", publication.acquisitionLinks.single().mediaType)
  }

  @Test
  fun `parse OPDS 1 navigation groups and publication cover images`() {
    val xml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <feed xmlns="http://www.w3.org/2005/Atom"
            xmlns:dc="http://purl.org/dc/elements/1.1/">
        <id>https://example.com/catalog</id>
        <title>Example Comic Catalog</title>

        <entry>
          <title>All Comics</title>
          <link rel="subsection"
                href="all.xml"
                type="application/atom+xml;profile=opds-catalog"/>
        </entry>

        <entry>
          <title>Superhero Comics</title>
          <link rel="collection"
                href="groups/superheroes"
                title="Superheroes"/>
          <link rel="subsection"
                href="groups/superheroes.xml"
                type="application/atom+xml;profile=opds-catalog"/>
        </entry>

        <entry>
          <id>urn:comic:123</id>
          <title>Example Comic #1</title>
          <author>
            <name>Jane Writer</name>
          </author>
          <link rel="collection"
                href="groups/superheroes"
                title="Superheroes"/>
          <link rel="http://opds-spec.org/acquisition"
                href="downloads/123.epub"
                type="application/epub+zip"/>
          <link rel="http://opds-spec.org/image"
                href="covers/123.jpg"
                type="image/jpeg"/>
        </entry>
      </feed>
      """
        .trimIndent()

    val feed =
      Opds1CatalogParser.parse(
        bytes = xml.encodeToByteArray(),
        catalogUrl = "https://example.com/catalog/",
      )

    assertEquals(1, feed.navigation.size)
    assertEquals("All Comics", feed.navigation.single().title)
    assertEquals("https://example.com/catalog/all.xml", feed.navigation.single().href)

    assertTrue(feed.publications.isEmpty())
    assertEquals(1, feed.groups.size)

    val group = feed.groups.single()

    assertEquals("Superheroes", group.title)
    assertEquals(1, group.links.size)
    assertEquals("https://example.com/catalog/groups/superheroes", group.links.single().href)
    assertEquals(listOf("collection", "self"), group.links.single().relations.sorted())

    assertEquals(1, group.navigation.size)
    assertEquals("Superhero Comics", group.navigation.single().title)
    assertEquals(
      "https://example.com/catalog/groups/superheroes.xml",
      group.navigation.single().href,
    )

    assertEquals(1, group.publications.size)

    val publication = group.publications.single()

    assertEquals("urn:comic:123", publication.identifier)
    assertEquals("Example Comic #1", publication.title)
    assertEquals("https://example.com/catalog/covers/123.jpg", publication.coverUrl)
    assertEquals(
      "https://example.com/catalog/downloads/123.epub",
      publication.acquisitionLinks.single().href,
    )
  }

  @Test
  fun `reject standalone OPDS 1 publication entry`() {
    val xml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <entry xmlns="http://www.w3.org/2005/Atom">
        <id>urn:comic:123</id>
        <title>Example Comic #1</title>
      </entry>
      """
        .trimIndent()

    assertFails {
      Opds1CatalogParser.parse(
        bytes = xml.encodeToByteArray(),
        catalogUrl = "https://example.com/catalog/",
      )
    }
  }

  @Test
  fun `reject invalid catalog URL`() {
    val xml =
      """
      <feed xmlns="http://www.w3.org/2005/Atom">
        <title>Example Catalog</title>
      </feed>
      """
        .trimIndent()

    assertFailsWith<IllegalArgumentException> {
      Opds1CatalogParser.parse(bytes = xml.encodeToByteArray(), catalogUrl = "not a valid URL")
    }
  }

  @Test
  fun `reject malformed OPDS 1 XML`() {
    val xml =
      """
      <feed xmlns="http://www.w3.org/2005/Atom">
        <title>Example Catalog</title>
        <entry>
      </feed>
      """
        .trimIndent()

    assertFailsWith<IllegalArgumentException> {
      Opds1CatalogParser.parse(
        bytes = xml.encodeToByteArray(),
        catalogUrl = "https://example.com/catalog/",
      )
    }
  }

  @Test
  fun `reject OPDS 1 feed without title`() {
    val xml =
      """
      <feed xmlns="http://www.w3.org/2005/Atom">
        <id>https://example.com/catalog</id>
      </feed>
      """
        .trimIndent()

    assertFailsWith<IllegalArgumentException> {
      Opds1CatalogParser.parse(
        bytes = xml.encodeToByteArray(),
        catalogUrl = "https://example.com/catalog/",
      )
    }
  }

  @Test
  fun `use thumbnail image when full cover image is unavailable`() {
    val xml =
      """
      <feed xmlns="http://www.w3.org/2005/Atom">
        <title>Example Catalog</title>
        <entry>
          <id>urn:comic:123</id>
          <title>Example Comic</title>
          <link rel="http://opds-spec.org/acquisition"
                href="books/123.epub"/>
          <link rel="http://opds-spec.org/image-thumbnail"
                href="covers/123-small.jpg"
                type="image/jpeg"/>
        </entry>
      </feed>
      """
        .trimIndent()

    val feed =
      Opds1CatalogParser.parse(
        bytes = xml.encodeToByteArray(),
        catalogUrl = "https://example.com/catalog/",
      )

    assertEquals(
      "https://example.com/catalog/covers/123-small.jpg",
      feed.publications.single().coverUrl,
    )
  }
}
