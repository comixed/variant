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
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class Opds2CatalogParserTest {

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
                "href": "books/123.json",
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
      Opds2CatalogParser.parse(
        bytes = json.encodeToByteArray(),
        catalogUrl = "https://example.com/catalog/",
      )

    assertEquals("Example Comic Catalog", feed.title)
    assertEquals("https://example.com/catalog/", feed.href)
    assertEquals(1, feed.currentPage)
    assertEquals(20, feed.itemsPerPage)
    assertEquals(1, feed.numberOfItems)

    assertEquals(1, feed.links.size)
    assertEquals("https://example.com/catalog/opds.json", feed.links.single().href)

    assertEquals(1, feed.navigation.size)
    assertEquals("Superheroes", feed.navigation.single().title)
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
  fun `parse OPDS 2 groups and publication cover images`() {
    val json =
      """
      {
        "metadata": {
          "title": "Example Comic Catalog"
        },
        "navigation": [
          {
            "href": "all.json",
            "title": "All Comics"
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
                "href": "groups/featured.json",
                "title": "Featured"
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
                  ],
                  "subject": [
                    {
                      "name": "Superhero"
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
      Opds2CatalogParser.parse(
        bytes = json.encodeToByteArray(),
        catalogUrl = "https://example.com/catalog/",
      )

    assertEquals(1, feed.navigation.size)
    assertEquals("https://example.com/catalog/all.json", feed.navigation.single().href)

    assertTrue(feed.publications.isEmpty())
    assertEquals(1, feed.groups.size)

    val group = feed.groups.single()

    assertEquals("Superheroes", group.title)
    assertEquals(1, group.links.size)
    assertEquals("https://example.com/catalog/groups/superheroes.json", group.links.single().href)

    assertEquals(1, group.navigation.size)
    assertEquals("Featured", group.navigation.single().title)
    assertEquals("https://example.com/catalog/groups/featured.json", group.navigation.single().href)

    assertEquals(1, group.publications.size)

    val publication = group.publications.single()

    assertEquals("urn:comic:456", publication.identifier)
    assertEquals("Example Comic #2", publication.title)
    assertEquals("https://example.com/catalog/books/456.json", publication.href)
    assertEquals("John Artist", publication.authors.single().name)
    assertEquals(listOf("Superhero"), publication.subjects)

    assertEquals("https://example.com/catalog/books/covers/456.jpg", publication.coverUrl)

    assertEquals(
      "https://example.com/catalog/books/downloads/456.epub",
      publication.acquisitionLinks.single().href,
    )
  }

  @Test
  fun `parse localized feed and group titles and templated links`() {
    val json =
      """
      {
        "metadata": {
          "title": {
            "fr": "Catalogue de bandes dessinées",
            "en": "Comic Book Catalog"
          }
        },
        "navigation": [
          {
            "href": "search{?query}",
            "title": "Search",
            "templated": true
          },
          {
            "href": "categories/all.json",
            "title": "All Comics"
          }
        ],
        "groups": [
          {
            "metadata": {
              "title": {
                "fr": "Super-héros",
                "en-US": "Superheroes"
              }
            },
            "links": [
              {
                "rel": "self",
                "href": "groups/{id}.json",
                "templated": true
              }
            ]
          }
        ]
      }
      """
        .trimIndent()

    val feed =
      Opds2CatalogParser.parse(
        bytes = json.encodeToByteArray(),
        catalogUrl = "https://example.com/catalog/",
      )

    assertEquals("Comic Book Catalog", feed.title)

    assertEquals("search{?query}", feed.navigation[0].href)
    assertTrue(feed.navigation[0].templated)

    assertEquals("https://example.com/catalog/categories/all.json", feed.navigation[1].href)

    val group = feed.groups.single()

    assertEquals("Superheroes", group.title)
    assertEquals("groups/{id}.json", group.links.single().href)
    assertTrue(group.links.single().templated)
  }

  @Test
  fun `parse OPDS 2 publication metadata`() {
    val json =
      """
      {
        "metadata": {
          "title": "Metadata Catalog"
        },
        "publications": [
          {
            "metadata": {
              "identifier": "urn:comic:789",
              "title": "Metadata Example",
              "subtitle": "A subtitle",
              "description": "A description",
              "author": {
                "name": "Writer",
                "role": ["aut", "cre"],
                "position": 1
              },
              "artist": [
                {
                  "name": "Artist",
                  "role": "art",
                  "position": 2
                }
              ],
              "publisher": {
                "name": "Publisher"
              },
              "belongsTo": {
                "series": {
                  "name": "Example Series"
                }
              },
              "published": "2026-01-15",
              "subject": [
                {
                  "name": "Adventure"
                },
                {
                  "name": "Fantasy"
                }
              ]
            }
          }
        ]
      }
      """
        .trimIndent()

    val feed =
      Opds2CatalogParser.parse(
        bytes = json.encodeToByteArray(),
        catalogUrl = "https://example.com/catalog/",
      )

    val publication = feed.publications.single()

    assertEquals("urn:comic:789", publication.identifier)
    assertEquals("Metadata Example", publication.title)
    assertEquals("A subtitle", publication.subtitle)
    assertEquals("A description", publication.description)
    assertEquals("2026-01-15", publication.published)

    assertEquals("Writer", publication.authors.single().name)
    assertEquals(listOf("aut", "cre"), publication.authors.single().roles)
    assertEquals(1.0, publication.authors.single().position)

    assertEquals("Artist", publication.artists.single().name)
    assertEquals(listOf("art"), publication.artists.single().roles)
    assertEquals(2.0, publication.artists.single().position)

    assertEquals("Publisher", publication.publishers.single().name)
    assertEquals("Example Series", publication.series.single().name)

    assertEquals(listOf("Adventure", "Fantasy"), publication.subjects)
  }

  @Test
  fun `reject OPDS 2 document without feed metadata`() {
    val json = """{"publications": []}"""

    val exception =
      kotlin.test.assertFailsWith<IllegalArgumentException> {
        Opds2CatalogParser.parse(
          bytes = json.encodeToByteArray(),
          catalogUrl = "https://example.com/catalog/",
        )
      }

    assertNotNull(exception.message)
  }

  @Test
  fun `parse OPDS 2 real world metadata variations`() {
    val json =
      """
      {
        "metadata": {
          "title": "Metadata Variations"
        },
        "publications": [
          {
            "metadata": {
              "title": {
                "fr": "Titre français",
                "en-US": "English title"
              },
              "author": ["First Author", {"name": "Second Author"}],
              "artist": "Comic Artist",
              "publisher": "Publisher",
              "belongsTo": {
                "series": [
                  "First Series",
                  {"name": "Second Series", "position": 5}
                ]
              },
              "subject": [
                "Fiction",
                {"name": "Science Fiction"}
              ]
            }
          },
          {
            "metadata": {
              "title": {
                "fr": "Titre français",
                "de": "Deutscher Titel"
              }
            }
          },
          {
            "metadata": {
              "title": "Ordinary title"
            }
          }
        ]
      }
      """
        .trimIndent()

    val feed =
      Opds2CatalogParser.parse(
        bytes = json.encodeToByteArray(),
        catalogUrl = "https://example.com/catalog/",
      )

    val englishTitle = feed.publications[0]

    assertEquals("English title", englishTitle.title)
    assertEquals(listOf("First Author", "Second Author"), englishTitle.authors.map { it.name })
    assertEquals("Comic Artist", englishTitle.artists.single().name)
    assertEquals("Publisher", englishTitle.publishers.single().name)
    assertEquals(listOf("First Series", "Second Series"), englishTitle.series.map { it.name })
    assertEquals(5.0, englishTitle.series[1].position)
    assertEquals(listOf("Fiction", "Science Fiction"), englishTitle.subjects)

    assertEquals("Titre français", feed.publications[1].title)
    assertEquals("Ordinary title", feed.publications[2].title)
  }
}
