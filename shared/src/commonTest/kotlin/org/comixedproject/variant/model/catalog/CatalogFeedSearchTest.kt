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

package org.comixedproject.variant.model.catalog

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class CatalogFeedSearchTest {
  private val publication =
    CatalogPublication(
      href = "https://example.com/comics/adventures.cbz",
      identifier = "comic-identifier",
      title = "The Amazing Adventures",
      subtitle = "A Heroic Journey",
      description = "A story about a mysterious world.",
      authors = listOf(CatalogContributor(name = "Author Name")),
      creators = listOf(CatalogContributor(name = "Creator Name")),
      artists = listOf(CatalogContributor(name = "Artist Name")),
      publishers = listOf(CatalogContributor(name = "Publisher Name")),
      series = listOf(CatalogContributor(name = "Series Name")),
      published = "2026",
      coverUrl = "https://example.com/images/cover.jpg",
      subjects = listOf("Adventure", "Fantasy"),
      acquisitionLinks =
        listOf(
          CatalogLink(
            href = "https://example.com/download/adventures",
            title = "Download Link",
            relations = listOf("http://opds-spec.org/acquisition"),
            mediaType = "application/zip",
          )
        ),
    )

  private val feed =
    CatalogFeed(
      title = "Featured Comics",
      href = "https://example.com/opds",
      links = listOf(CatalogLink(href = "https://example.com/feed-link", title = "Feed Link")),
      navigation =
        listOf(
          CatalogLink(href = "https://example.com/new", title = "New Releases"),
          CatalogLink(href = "https://example.com/popular", title = "Popular"),
        ),
      groups =
        listOf(
          CatalogGroup(
            title = "Staff Picks",
            links = listOf(CatalogLink(href = "https://example.com/group-link")),
            navigation =
              listOf(
                CatalogLink(href = "https://example.com/group-new", title = "New Group Entries")
              ),
            publications = listOf(publication),
          ),
          CatalogGroup(title = "Empty Group"),
        ),
      publications = listOf(publication.copy(title = "Standalone Comic")),
      currentPage = 2,
      itemsPerPage = 20,
      numberOfItems = 42,
    )

  @Test
  fun `empty query returns original feed`() {
    assertSame(feed, CatalogFeedSearch.filter(feed, ""))
  }

  @Test
  fun `whitespace-only query returns original feed`() {
    assertSame(feed, CatalogFeedSearch.filter(feed, "   \t\n"))
  }

  @Test
  fun `query is trimmed and matching is case insensitive`() {
    val result = CatalogFeedSearch.filter(feed, "  aMaZiNg  ")

    assertEquals(emptyList(), result.navigation)
    assertEquals(listOf(publication), result.groups.single().publications)
    assertEquals(emptyList(), result.publications)
  }

  @Test
  fun `navigation matches title only`() {
    val result =
      CatalogFeedSearch.filter(
        feed.copy(
          navigation =
            listOf(
              CatalogLink(
                href = "https://example.com/needle",
                title = "Unrelated",
                relations = listOf("needle"),
                mediaType = "application/needle",
              ),
              CatalogLink(href = "https://example.com/other", title = "Needle Navigation"),
              CatalogLink(href = "https://example.com/no-title"),
            ),
          groups = emptyList(),
          publications = emptyList(),
        ),
        "needle",
      )

    assertEquals(
      listOf(CatalogLink(href = "https://example.com/other", title = "Needle Navigation")),
      result.navigation,
    )
  }

  @Test
  fun `publication descriptive fields and contributor names are searchable`() {
    val matchingPublications =
      listOf(
        publication.copy(title = "needle"),
        publication.copy(subtitle = "needle"),
        publication.copy(description = "needle"),
        publication.copy(published = "needle"),
        publication.copy(authors = listOf(CatalogContributor("needle"))),
        publication.copy(creators = listOf(CatalogContributor("needle"))),
        publication.copy(artists = listOf(CatalogContributor("needle"))),
        publication.copy(publishers = listOf(CatalogContributor("needle"))),
        publication.copy(series = listOf(CatalogContributor("needle"))),
        publication.copy(subjects = listOf("needle")),
      )

    matchingPublications.forEach { matchingPublication ->
      val result =
        CatalogFeedSearch.filter(
          feed.copy(
            navigation = emptyList(),
            groups = emptyList(),
            publications = listOf(matchingPublication),
          ),
          "needle",
        )

      assertEquals(listOf(matchingPublication), result.publications)
    }
  }

  @Test
  fun `publication URLs identifiers acquisition links and contributor roles are not searchable`() {
    val nonMatchingPublication =
      publication.copy(
        href = "https://example.com/needle.cbz",
        identifier = "needle",
        title = "Unrelated title",
        subtitle = null,
        description = null,
        authors = listOf(CatalogContributor(name = "Unrelated author", roles = listOf("needle"))),
        creators = emptyList(),
        artists = emptyList(),
        publishers = emptyList(),
        series = emptyList(),
        published = null,
        coverUrl = "https://example.com/needle-cover.jpg",
        subjects = emptyList(),
        acquisitionLinks =
          listOf(
            CatalogLink(
              href = "https://example.com/needle-download",
              title = "needle",
              relations = listOf("needle"),
              mediaType = "application/needle",
            )
          ),
      )

    val result =
      CatalogFeedSearch.filter(
        feed.copy(
          navigation = emptyList(),
          groups = emptyList(),
          publications = listOf(nonMatchingPublication),
        ),
        "needle",
      )

    assertEquals(emptyList(), result.publications)
  }

  @Test
  fun `group title and group links are not searchable`() {
    val nonMatchingGroup =
      CatalogGroup(
        title = "needle",
        links = listOf(CatalogLink(href = "https://example.com/needle")),
        navigation = emptyList(),
        publications = emptyList(),
      )

    val result =
      CatalogFeedSearch.filter(
        feed.copy(
          navigation = emptyList(),
          groups = listOf(nonMatchingGroup),
          publications = emptyList(),
        ),
        "needle",
      )

    assertEquals(emptyList(), result.groups)
  }

  @Test
  fun `groups are retained when they contain matching navigation or publications`() {
    val navigationGroup =
      CatalogGroup(
        title = "Navigation Group",
        navigation = listOf(CatalogLink(href = "https://example.com/nav", title = "Needle Entry")),
        publications = listOf(publication.copy(title = "Unrelated")),
      )
    val publicationGroup =
      CatalogGroup(
        title = "Publication Group",
        navigation = listOf(CatalogLink(href = "https://example.com/nav", title = "Unrelated")),
        publications = listOf(publication.copy(title = "Needle Comic")),
      )
    val nonMatchingGroup =
      CatalogGroup(
        title = "Unrelated Group",
        navigation = listOf(CatalogLink(href = "https://example.com/nav", title = "Unrelated")),
        publications = listOf(publication.copy(title = "Unrelated")),
      )

    val result =
      CatalogFeedSearch.filter(
        feed.copy(
          navigation = emptyList(),
          groups = listOf(navigationGroup, publicationGroup, nonMatchingGroup),
          publications = emptyList(),
        ),
        "needle",
      )

    assertEquals(
      listOf(
        navigationGroup.copy(publications = emptyList()),
        publicationGroup.copy(navigation = emptyList()),
      ),
      result.groups,
    )
  }

  @Test
  fun `empty query preserves groups with no entries`() {
    val emptyGroup = CatalogGroup(title = "No Entries")

    val result =
      CatalogFeedSearch.filter(
        feed.copy(
          navigation = emptyList(),
          groups = listOf(emptyGroup),
          publications = emptyList(),
        ),
        "",
      )

    assertEquals(listOf(emptyGroup), result.groups)
  }

  @Test
  fun `filter preserves feed metadata`() {
    val result = CatalogFeedSearch.filter(feed, "amazing")

    assertEquals(feed.title, result.title)
    assertEquals(feed.href, result.href)
    assertEquals(feed.links, result.links)
    assertEquals(feed.currentPage, result.currentPage)
    assertEquals(feed.itemsPerPage, result.itemsPerPage)
    assertEquals(feed.numberOfItems, result.numberOfItems)
  }

  @Test
  fun `no matches returns empty entry collections`() {
    val result = CatalogFeedSearch.filter(feed, "no-such-entry")

    assertEquals(emptyList(), result.navigation)
    assertEquals(emptyList(), result.groups)
    assertEquals(emptyList(), result.publications)
  }
}
