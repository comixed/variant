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
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReadiumCatalogParserTest {

  @Test
  fun `parse OPDS 1 feed`() {
    val xml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <feed xmlns="http://www.w3.org/2005/Atom"
            xmlns:dc="http://purl.org/dc/elements/1.1/">
        <id>https://example.com/catalog</id>
        <title>Example Comic Catalog</title>
        <updated>2026-12-08T12:00:00Z</updated>
        <entry>
          <id>urn:comic:123</id>
          <title>Example Comic #1</title>
          <author>
            <name>Jane Writer</name>
          </author>
          <link rel="http://opds-spec.org/acquisition"
                href="books/123.epub"
                type="application/epub+zip"/>
        </entry>
      </feed>
      """
        .trimIndent()

    val feed =
      assertNotNull(
        ReadiumCatalogParser.parseOpds1(
          bytes = xml.toByteArray(),
          url = "https://example.com/catalog/opds.xml",
        )
      )

    assertEquals("Example Comic Catalog", feed.title)
    assertEquals("https://example.com/catalog/opds.xml", feed.href)

    assertEquals(1, feed.publications.size)

    val publication = feed.publications.single()

    assertEquals("urn:comic:123", publication.identifier)
    assertEquals("Example Comic #1", publication.title)
    assertNull(publication.href)

    assertEquals(1, publication.authors.size)
    assertEquals("Jane Writer", publication.authors.single().name)

    assertEquals(1, publication.acquisitionLinks.size)
    assertEquals(
      "https://example.com/catalog/books/123.epub",
      publication.acquisitionLinks.single().href,
    )
  }

  @Test
  fun `parse OPDS 2 feed`() {
    val json =
      """
      {
        "metadata": {
          "title": "Example Comic Catalog",
          "numberOfItems": 1,
          "itemsPerPage": 20,
          "currentPage": 1
        },
        "links": [
          {
            "rel": "self",
            "href": "opds.json",
            "type": "application/opds+json"
          }
        ],
        "navigation": [
          {
            "href": "categories/superheroes.json",
            "title": "Superheroes",
            "type": "application/opds+json"
          }
        ],
        "publications": [
          {
            "metadata": {
              "identifier": "urn:comic:123",
              "title": "Example Comic #1",
              "author": [
                {
                  "name": "Jane Writer"
                }
              ]
            },
            "links": [
              {
                "rel": "self",
                "href": "https://example.com/catalog/books/123.json",
                "type": "application/opds+json"
              },
              {
                "rel": "http://opds-spec.org/acquisition",
                "href": "downloads/123.epub",
                "type": "application/epub+zip"
              }
            ]
          }
        ]
      }
      """
        .trimIndent()

    val feed =
      assertNotNull(
        ReadiumCatalogParser.parseOpds2(
          bytes = json.toByteArray(),
          url = "https://example.com/catalog/",
        )
      )

    assertEquals("Example Comic Catalog", feed.title)
    assertEquals(1, feed.currentPage)
    assertEquals(20, feed.itemsPerPage)
    assertEquals(1, feed.numberOfItems)

    assertEquals(1, feed.navigation.size)
    assertEquals(
      "https://example.com/catalog/categories/superheroes.json",
      feed.navigation.single().href,
    )

    assertEquals(1, feed.publications.size)

    val publication = feed.publications.single()

    assertEquals("urn:comic:123", publication.identifier)
    assertEquals("Example Comic #1", publication.title)
    assertEquals("https://example.com/catalog/books/123.json", publication.href)

    assertEquals(1, publication.authors.size)
    assertEquals("Jane Writer", publication.authors.single().name)

    assertEquals(1, publication.acquisitionLinks.size)
    assertEquals(
      "https://example.com/catalog/books/downloads/123.epub",
      publication.acquisitionLinks.single().href,
    )
  }

  @Test
  fun `parse OPDS 1 publication returns null`() {
    val xml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <entry xmlns="http://www.w3.org/2005/Atom">
        <id>urn:comic:123</id>
        <title>Example Comic #1</title>
      </entry>
      """
        .trimIndent()

    assertNull(
      ReadiumCatalogParser.parseOpds1(
        bytes = xml.toByteArray(),
        url = "https://example.com/catalog/books/123.xml",
      )
    )
  }

  @Test
  fun `parse OPDS 2 publication returns null`() {
    val json =
      """
      {
        "metadata": {
          "identifier": "urn:comic:123",
          "title": "Example Comic #1"
        }
      }
      """
        .trimIndent()

    assertNull(
      ReadiumCatalogParser.parseOpds2(
        bytes = json.toByteArray(),
        url = "https://example.com/catalog/books/123.json",
      )
    )
  }

  @Test
  fun `parse OPDS 1 rejects invalid URL`() {
    val exception =
      assertFailsWith<IllegalArgumentException> {
        ReadiumCatalogParser.parseOpds1(bytes = ByteArray(0), url = "not a valid URL")
      }

    assertEquals("Invalid OPDS catalog URL: not a valid URL", exception.message)
  }

  @Test
  fun `parse OPDS 2 rejects invalid URL`() {
    val exception =
      assertFailsWith<IllegalArgumentException> {
        ReadiumCatalogParser.parseOpds2(bytes = ByteArray(0), url = "not a valid URL")
      }

    assertEquals("Invalid OPDS catalog URL: not a valid URL", exception.message)
  }

  @Test
  fun `parse OPDS 1 navigation groups and cover images`() {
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
      assertNotNull(
        ReadiumCatalogParser.parseOpds1(
          bytes = xml.toByteArray(),
          url = "https://example.com/catalog/opds.xml",
        )
      )

    assertEquals(1, feed.navigation.size)
    assertEquals("All Comics", feed.navigation.single().title)
    assertEquals("https://example.com/catalog/all.xml", feed.navigation.single().href)

    assertEquals(1, feed.groups.size)

    val group = feed.groups.single()

    assertEquals("Superheroes", group.title)
    assertEquals(1, group.links.size)
    assertEquals(listOf("collection", "self"), group.links.single().relations.sorted())

    assertEquals(1, group.navigation.size)
    assertEquals("Superhero Comics", group.navigation.single().title)
    assertEquals("https://example.com/catalog/groups/superheroes", group.navigation.single().href)

    assertEquals(1, group.publications.size)

    val publication = group.publications.single()

    assertEquals("urn:comic:123", publication.identifier)
    assertEquals("Example Comic #1", publication.title)
    assertEquals("https://example.com/catalog/covers/123.jpg", publication.coverUrl)
    assertEquals(
      "https://example.com/catalog/downloads/123.epub",
      publication.acquisitionLinks.single().href,
    )

    assertEquals(0, feed.publications.size)
  }

  @Test
  fun `parse OPDS 2 groups navigation and cover images`() {
    val json =
      """
      {
        "metadata": {
          "title": "Example Comic Catalog"
        },
        "navigation": [
          {
            "href": "all.json",
            "title": "All Comics",
            "type": "application/opds+json"
          }
        ],
        "groups": [
          {
            "metadata": {
              "title": "Superheroes"
            },
            "links": [
              {
                "rel": "self",
                "href": "groups/superheroes.json",
                "type": "application/opds+json"
              }
            ],
            "navigation": [
              {
                "href": "groups/superheroes/featured.json",
                "title": "Featured Comics",
                "type": "application/opds+json"
              }
            ],
            "publications": [
              {
                "metadata": {
                  "identifier": "urn:comic:456",
                  "title": "Example Comic #2",
                  "author": [
                    {
                      "name": "John Artist"
                    }
                  ]
                },
                "images": [
                  {
                    "href": "covers/456.jpg",
                    "type": "image/jpeg"
                  }
                ],
                "links": [
                  {
                    "rel": "self",
                    "href": "books/456.json",
                    "type": "application/opds+json"
                  },
                  {
                    "rel": "http://opds-spec.org/acquisition",
                    "href": "downloads/456.epub",
                    "type": "application/epub+zip"
                  }
                ]
              }
            ]
          }
        ]
      }
      """
        .trimIndent()

    val feed =
      assertNotNull(
        ReadiumCatalogParser.parseOpds2(
          bytes = json.toByteArray(),
          url = "https://example.com/catalog/",
        )
      )

    assertEquals(1, feed.navigation.size)
    assertEquals("All Comics", feed.navigation.single().title)
    assertEquals("https://example.com/catalog/all.json", feed.navigation.single().href)

    assertEquals(1, feed.groups.size)

    val group = feed.groups.single()

    assertEquals("Superheroes", group.title)

    assertEquals(1, group.links.size)
    assertEquals("https://example.com/catalog/groups/superheroes.json", group.links.single().href)

    assertEquals(1, group.navigation.size)
    assertEquals("Featured Comics", group.navigation.single().title)
    assertEquals(
      "https://example.com/catalog/groups/superheroes/featured.json",
      group.navigation.single().href,
    )

    assertEquals(1, group.publications.size)

    val publication = group.publications.single()

    assertEquals("urn:comic:456", publication.identifier)
    assertEquals("Example Comic #2", publication.title)
    assertEquals("John Artist", publication.authors.single().name)

    assertEquals("https://example.com/catalog/books/covers/456.jpg", publication.coverUrl)

    assertEquals(
      "https://example.com/catalog/books/downloads/456.epub",
      publication.acquisitionLinks.single().href,
    )

    assertEquals(0, feed.publications.size)
  }
}
