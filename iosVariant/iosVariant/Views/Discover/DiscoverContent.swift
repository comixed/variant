/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License
 * as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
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
  let downloads: [DownloadItem]
  let downloadConfirmation: String?
  let onViewDownloads: () -> Void
  let onCatalogSelected: (CatalogConnection) -> Void
  let onLinkSelected: (CatalogLink) -> Void
  let onRefresh: () -> Void
  let onBack: () -> Void
  let onLoadCover: (String) async -> UIImage?
  let onDownload: (CatalogPublication) -> Void
  let downloadError: String?

  @State private var searchQueries: [String: String] = [:]

  private func downloadForPublication(
    _ publication: CatalogPublication,
  ) -> DownloadItem? {
    guard let catalogID = selectedConnection?.configuration.id else {
      return nil
    }

    let publicationIdentifier = publication.identifier?
      .trimmingCharacters(in: .whitespacesAndNewlines)
    let publicationHref = publication.href?
      .trimmingCharacters(in: .whitespacesAndNewlines)

    return downloads.first { download in
      guard download.catalogId == catalogID else {
        return false
      }

      let downloadIdentifier = download.publication.identifier?
        .trimmingCharacters(in: .whitespacesAndNewlines)

      if let publicationIdentifier, !publicationIdentifier.isEmpty,
        let downloadIdentifier, !downloadIdentifier.isEmpty
      {
        return publicationIdentifier == downloadIdentifier
      }

      let downloadHref = download.publication.href?
        .trimmingCharacters(in: .whitespacesAndNewlines)

      if let publicationHref, !publicationHref.isEmpty,
        let downloadHref, !downloadHref.isEmpty
      {
        return publicationHref == downloadHref
      }

      let publicationAcquisitionHrefs = Set(
        publication.acquisitionLinks
          .map { $0.href.trimmingCharacters(in: .whitespacesAndNewlines) }
          .filter { !$0.isEmpty },
      )
      let downloadAcquisitionHrefs = Set(
        download.publication.acquisitionLinks
          .map { $0.href.trimmingCharacters(in: .whitespacesAndNewlines) }
          .filter { !$0.isEmpty },
      )

      return !publicationAcquisitionHrefs.isDisjoint(with: downloadAcquisitionHrefs)
    }
  }

  var body: some View {
    VStack(spacing: 16) {
      HStack {
        if state.canGoBack {
          Button(action: onBack) {
            Image(systemName: "arrow.left")
          }
          .accessibilityLabel(
            Utils.shared.localizedString(
              stringRes: MR.strings().discover_go_back,
            ),
          )
        }

        Text(
          Utils.shared.localizedString(
            stringRes: MR.strings().discover_title,
          ),
        )
        .font(.largeTitle)
        .fontWeight(.semibold)

        Spacer()

        if state.feed != nil {
          Button(action: onRefresh) {
            Image(systemName: "arrow.clockwise")
          }
          .disabled(state.isLoading)
          .accessibilityLabel(
            Utils.shared.localizedString(
              stringRes: MR.strings().discover_refresh_catalog,
            ),
          )
        }
      }
      .padding(.horizontal)

      if connections.isEmpty {
        ContentUnavailableView(
          Utils.shared.localizedString(
            stringRes: MR.strings().discover_no_catalogs,
          ),
          systemImage: "books.vertical",
          description: Text(
            Utils.shared.localizedString(
              stringRes: MR.strings().discover_add_catalog_description,
            ),
          ),
        )
        .padding()
      } else {
        VStack(alignment: .leading, spacing: 8) {
          Text(
            Utils.shared.localizedString(
              stringRes: MR.strings().discover_catalog_label,
            ),
          )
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
              Text(
                selectedConnection?.configuration.name
                  ?? Utils.shared.localizedString(
                    stringRes: MR.strings().discover_select_catalog,
                  ),
              )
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

        if let downloadConfirmation {
          HStack {
            Label(downloadConfirmation, systemImage: "checkmark.circle")
              .font(.callout)

            Spacer()

            Button(
              Utils.shared.localizedString(
                stringRes: MR.strings().discover_view_downloads,
              ),
              action: onViewDownloads,
            )
            .buttonStyle(.bordered)
          }
          .padding(.horizontal)
        }

        if let downloadError {
          Text(downloadError)
            .font(.callout)
            .foregroundStyle(.red)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal)
        }

        if state.isLoading && state.feed == nil {
          Spacer()
          ProgressView()
          Spacer()
        } else if let error = state.error, state.feed == nil {
          ContentUnavailableView {
            Label(
              Utils.shared.localizedString(
                stringRes: MR.strings().discover_unable_to_load_catalog,
              ),
              systemImage: "exclamationmark.triangle",
            )
          } description: {
            Text(error)
          } actions: {
            Button(
              Utils.shared.localizedString(
                stringRes: MR.strings().discover_retry,
              ),
              action: onRefresh,
            )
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

          let searchKey =
            "\(selectedConnection?.configuration.id ?? "")|\(state.currentUrl ?? feed.href)"
          let searchPlaceholder = Utils.shared.localizedString(
            stringRes: MR.strings().discover_search_placeholder,
          )
          let searchBinding = Binding(
            get: { searchQueries[searchKey, default: ""] },
            set: { searchQueries[searchKey] = $0 },
          )

          TextField(searchPlaceholder, text: searchBinding)
            .textFieldStyle(.roundedBorder)
            .accessibilityLabel(searchPlaceholder)
            .padding(.horizontal)

          ScrollView {
            CatalogFeedContent(
              feed: feed,
              searchQuery: searchBinding.wrappedValue,
              onLinkSelected: onLinkSelected,
              onLoadCover: onLoadCover,
              onDownload: onDownload,
              downloadForPublication: downloadForPublication,
            )
            .padding(.horizontal)
            .padding(.bottom)
          }
        } else {
          Spacer()
          Text(
            Utils.shared.localizedString(
              stringRes: MR.strings().discover_choose_catalog,
            ),
          )
          .foregroundStyle(.secondary)
          Spacer()
        }
      }
    }
    .padding(.vertical)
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
      error: nil,
    ),
    downloads: [],
    downloadConfirmation: nil,
    onViewDownloads: {},
    onCatalogSelected: { _ in },
    onLinkSelected: { _ in },
    onRefresh: {},
    onBack: {},
    onLoadCover: { _ in nil },
    onDownload: { _ in },
    downloadError: nil,
  )
}

#Preview("Configured catalog") {
  let connection = CatalogConnection(
    configuration: CatalogConfiguration(
      id: "preview-catalog",
      name: "Example Comics",
      rootUrl: "https://example.com/opds",
    ),
    credentials: nil,
  )

  return DiscoverContent(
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
        groups: [],
        publications: [],
        currentPage: nil,
        itemsPerPage: nil,
        numberOfItems: nil,
      ),
      history: [],
      isLoading: false,
      error: nil,
    ),
    downloads: [],
    downloadConfirmation: nil,
    onViewDownloads: {},
    onCatalogSelected: { _ in },
    onLinkSelected: { _ in },
    onRefresh: {},
    onBack: {},
    onLoadCover: { _ in nil },
    onDownload: { _ in },
    downloadError: nil,
  )
}
