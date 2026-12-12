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

struct DiscoverContent: View {
  let connections: [CatalogConnection]
  let selectedConnection: CatalogConnection?
  let state: CatalogBrowsingState
  let onCatalogSelected: (CatalogConnection) -> Void
  let onLinkSelected: (CatalogLink) -> Void
  let onRefresh: () -> Void
  let onBack: () -> Void
  let onLoadCover: (String) async -> UIImage?

  var body: some View {
    VStack(spacing: 16) {
      HStack {
        if state.canGoBack {
          Button(action: onBack) {
            Image(systemName: "arrow.left")
          }
          .accessibilityLabel("Go back")
        }

        Text("Discover")
          .font(.largeTitle)
          .fontWeight(.semibold)

        Spacer()

        if state.feed != nil {
          Button(action: onRefresh) {
            Image(systemName: "arrow.clockwise")
          }
          .disabled(state.isLoading)
          .accessibilityLabel("Refresh catalog")
        }
      }
      .padding(.horizontal)

      if connections.isEmpty {
        ContentUnavailableView(
          "No Catalogs Configured",
          systemImage: "books.vertical",
          description: Text("Add an OPDS catalog in Settings to browse its publications.")
        )
        .padding()
      } else {
        VStack(alignment: .leading, spacing: 8) {
          Text("Catalog")
            .font(.subheadline)
            .foregroundStyle(.secondary)

          Menu {
            ForEach(Array(connections.enumerated()), id: \.offset) { _, connection in
              Button(connection.configuration.name) {
                onCatalogSelected(connection)
              }
            }
          } label: {
            HStack {
              Text(selectedConnection?.configuration.name ?? "Choose a catalog")
              Spacer()
              Image(systemName: "chevron.down")
                .font(.caption)
            }
            .padding()
            .frame(maxWidth: .infinity)
            .background(.quaternary, in: RoundedRectangle(cornerRadius: 8))
          }
        }
        .padding(.horizontal)

        if state.isLoading && state.feed == nil {
          Spacer()
          ProgressView()
          Spacer()
        } else if let error = state.error, state.feed == nil {
          ContentUnavailableView {
            Label("Unable to Load Catalog", systemImage: "exclamationmark.triangle")
          } description: {
            Text(error)
          } actions: {
            Button("Retry", action: onRefresh)
              .buttonStyle(.borderedProminent)
          }
          .padding()
        } else if let feed = state.feed {
          if state.isLoading {
            ProgressView()
              .padding(.top, 4)
          }

          if let error = state.error {
            Text(error)
              .font(.callout)
              .foregroundStyle(.red)
              .frame(maxWidth: .infinity, alignment: .leading)
              .padding(.horizontal)
          }

          ScrollView {
            CatalogFeedContent(feed: feed, onLinkSelected: onLinkSelected, onLoadCover: onLoadCover)
              .padding(.horizontal)
              .padding(.bottom)
          }
        } else {
          Spacer()
          Text("Choose a catalog to start browsing.")
            .foregroundStyle(.secondary)
          Spacer()
        }
      }
    }
    .padding(.vertical)
  }
}

private struct CatalogFeedContent: View {
  let feed: CatalogFeed
  let onLinkSelected: (CatalogLink) -> Void
  let onLoadCover: (String) async -> UIImage?

  var body: some View {
    LazyVStack(alignment: .leading, spacing: 20) {
      Text(feed.title)
        .font(.title2)
        .fontWeight(.semibold)

      if !feed.navigation.isEmpty {
        LazyVStack(alignment: .leading, spacing: 8) {
          Text("Browse")
            .font(.headline)

          ForEach(Array(feed.navigation.enumerated()), id: \.offset) { _, link in
            CatalogNavigationRow(link: link) {
              onLinkSelected(link)
            }
          }
        }
      }

      ForEach(Array(feed.groups.enumerated()), id: \.offset) { _, group in
        LazyVStack(alignment: .leading, spacing: 8) {
          Text(group.title)
            .font(.headline)

          ForEach(Array(group.navigation.enumerated()), id: \.offset) { _, link in
            CatalogNavigationRow(link: link) {
              onLinkSelected(link)
            }
          }

          ForEach(Array(group.publications.enumerated()), id: \.offset) { _, publication in
            CatalogPublicationCard(publication: publication, onLoadCover: onLoadCover)
          }
        }
      }

      if !feed.publications.isEmpty {
        LazyVStack(alignment: .leading, spacing: 8) {
          Text("Publications")
            .font(.headline)

          ForEach(Array(feed.publications.enumerated()), id: \.offset) { _, publication in
            CatalogPublicationCard(publication: publication, onLoadCover: onLoadCover)
          }
        }
      }

      if feed.navigation.isEmpty && feed.groups.isEmpty && feed.publications.isEmpty {
        Text("This catalog contains no browseable entries.")
          .foregroundStyle(.secondary)
      }
    }
    .frame(maxWidth: .infinity, alignment: .leading)
  }
}

private struct CatalogNavigationRow: View {
  let link: CatalogLink
  let action: () -> Void

  var body: some View {
    Button(action: action) {
      HStack {
        Text(link.title ?? link.href)
          .frame(maxWidth: .infinity, alignment: .leading)
        Image(systemName: "chevron.right")
          .font(.caption)
          .foregroundStyle(.secondary)
      }
      .padding()
      .background(.quaternary, in: RoundedRectangle(cornerRadius: 8))
    }
    .buttonStyle(.plain)
  }
}

#Preview("Choose a catalog") {
  DiscoverContent(
    connections: [],
    selectedConnection: nil,
    state: CatalogBrowsingState(
      currentUrl: nil,
      feed: nil,
      history: [],
      isLoading: false,
      error: nil
    ),
    onCatalogSelected: { _ in },
    onLinkSelected: { _ in },
    onRefresh: {},
    onBack: {},
    onLoadCover: { _ in nil }
  )
}

private struct ConfiguredCatalogDiscoverPreview: View {
  private let connection = CatalogConnection(
    configuration: CatalogConfiguration(
      id: "preview-catalog",
      name: "Example Comics",
      rootUrl: "https://example.com/opds"
    ),
    credentials: nil
  )

  var body: some View {
    DiscoverContent(
      connections: [connection],
      selectedConnection: connection,
      state: CatalogBrowsingState(
        currentUrl: nil,
        feed: CatalogFeed(
          title: "Featured Comics",
          href: "https://example.com/opds",
          links: [],
          navigation: [
            CatalogLink(
              href: "https://example.com/new",
              title: "New Releases",
              relations: [],
              mediaType: nil,
              templated: false
            ),
            CatalogLink(
              href: "https://example.com/popular",
              title: "Popular",
              relations: [],
              mediaType: nil,
              templated: false
            ),
          ],
          groups: [],
          publications: [],
          currentPage: nil,
          itemsPerPage: nil,
          numberOfItems: nil
        ),
        history: [],
        isLoading: false,
        error: nil
      ),
      onCatalogSelected: { _ in },
      onLinkSelected: { _ in },
      onRefresh: {},
      onBack: {},
      onLoadCover: { _ in nil }
    )
  }
}

#Preview("Configured catalog") {
  ConfiguredCatalogDiscoverPreview()
}
