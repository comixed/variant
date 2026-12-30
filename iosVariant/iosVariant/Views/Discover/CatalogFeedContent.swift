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

import SwiftUI
import shared

struct CatalogFeedContent: View {
  let feed: CatalogFeed
  let searchQuery: String
  let onLinkSelected: (CatalogLink) -> Void
  let onLoadCover: (String) async -> UIImage?
  let onDownload: (CatalogPublication) -> Void
  let downloadForPublication: (CatalogPublication) -> DownloadItem?

  init(
    feed: CatalogFeed,
    searchQuery: String = "",
    onLinkSelected: @escaping (CatalogLink) -> Void,
    onLoadCover: @escaping (String) async -> UIImage?,
    onDownload: @escaping (CatalogPublication) -> Void,
    downloadForPublication: @escaping (CatalogPublication) -> DownloadItem?,
  ) {
    self.feed = feed
    self.searchQuery = searchQuery
    self.onLinkSelected = onLinkSelected
    self.onLoadCover = onLoadCover
    self.onDownload = onDownload
    self.downloadForPublication = downloadForPublication
  }

  private var filteredFeed: CatalogFeed {
    CatalogFeedSearch.shared.filter(
      feed: feed,
      searchQuery: searchQuery,
    )
  }

  private var hasEntries: Bool {
    !filteredFeed.navigation.isEmpty
      || !filteredFeed.groups.isEmpty
      || !filteredFeed.publications.isEmpty
  }

  var body: some View {
    LazyVStack(alignment: .leading, spacing: 20) {
      Text(filteredFeed.title)
        .font(.title2)
        .fontWeight(.semibold)

      if !filteredFeed.navigation.isEmpty {
        LazyVStack(alignment: .leading, spacing: 8) {
          Text(
            Utils.shared.localizedString(
              stringRes: MR.strings().catalog_browse,
            ),
          )
          .font(.headline)

          ForEach(Array(filteredFeed.navigation.enumerated()), id: \.offset) { _, link in
            CatalogNavigationRow(link: link) {
              onLinkSelected(link)
            }
          }
        }
      }

      ForEach(Array(filteredFeed.groups.enumerated()), id: \.offset) { _, group in
        LazyVStack(alignment: .leading, spacing: 8) {
          Text(group.title)
            .font(.headline)

          ForEach(Array(group.navigation.enumerated()), id: \.offset) { _, link in
            CatalogNavigationRow(link: link) {
              onLinkSelected(link)
            }
          }

          ForEach(Array(group.publications.enumerated()), id: \.offset) { _, publication in
            CatalogPublicationCard(
              publication: publication,
              download: downloadForPublication(publication),
              onLoadCover: onLoadCover,
              onDownload: { onDownload(publication) },
            )
          }
        }
      }

      if !filteredFeed.publications.isEmpty {
        LazyVStack(alignment: .leading, spacing: 8) {
          Text(
            Utils.shared.localizedString(
              stringRes: MR.strings().catalog_publications,
            ),
          )
          .font(.headline)

          ForEach(Array(filteredFeed.publications.enumerated()), id: \.offset) { _, publication in
            CatalogPublicationCard(
              publication: publication,
              download: downloadForPublication(publication),
              onLoadCover: onLoadCover,
              onDownload: { onDownload(publication) },
            )
          }
        }
      }

      if !hasEntries {
        Text(
          Utils.shared.localizedString(
            stringRes: searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
              ? MR.strings().catalog_no_browseable_entries
              : MR.strings().discover_search_no_results,
          ),
        )
        .foregroundStyle(.secondary)
      }
    }
    .frame(maxWidth: .infinity, alignment: .leading)
  }
}

#Preview {
  let feed = CatalogFeed(
    title: "Featured Comics",
    href: "https://example.com/opds",
    links: [],
    navigation: [
      CatalogLink(
        href: "https://example.com/new",
        title: "New Releases",
        relations: [],
        mediaType: nil,
        templated: false,
      ),
      CatalogLink(
        href: "https://example.com/popular",
        title: "Popular",
        relations: [],
        mediaType: nil,
        templated: false,
      ),
    ],
    groups: [
      CatalogGroup(
        title: "Staff Picks",
        links: [],
        navigation: [],
        publications: [
          CatalogPublication(
            href: "https://example.com/comics/adventures.cbz",
            identifier: nil,
            title: "The Amazing Adventures",
            subtitle: nil,
            description: "A sample comic publication.",
            authors: [
              CatalogContributor(name: "A. Author", roles: [], position: nil)
            ],
            creators: [],
            artists: [],
            publishers: [],
            series: [],
            published: "2026",
            coverUrl: nil,
            subjects: [],
            acquisitionLinks: [],
          )
        ],
      )
    ],
    publications: [
      CatalogPublication(
        href: "https://example.com/comics/another-world.cbz",
        identifier: nil,
        title: "Another World",
        subtitle: nil,
        description: nil,
        authors: [
          CatalogContributor(name: "B. Creator", roles: [], position: nil)
        ],
        creators: [],
        artists: [],
        publishers: [],
        series: [],
        published: "2025",
        coverUrl: nil,
        subjects: [],
        acquisitionLinks: [],
      )
    ],
    currentPage: 1,
    itemsPerPage: 20,
    numberOfItems: 2,
  )

  ScrollView {
    CatalogFeedContent(
      feed: feed,
      onLinkSelected: { _ in },
      onLoadCover: { _ in nil },
      onDownload: { _ in },
      downloadForPublication: { _ in nil },
    )
    .padding()
  }
}
