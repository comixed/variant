/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2025, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3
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

import KMPObservableViewModelSwiftUI
import SwiftUI
import shared

private let TAG = "HomeView"

private enum LibraryLayout {
  case grid
  case list
}

private enum LibrarySortOrder: String, CaseIterable, Identifiable {
  case recentlyAdded = "Recently added"
  case series = "Series"
  case issueNumber = "Issue number"
  case title = "Title"

  var id: String { rawValue }
}

@MainActor
private final class LibraryStore: ObservableObject {
  @Published private(set) var comics: [ComicBook] = []
  @Published private(set) var isLoading = false
  @Published private(set) var errorMessage: String?

  private let directory: URL

  init(directory: URL) {
    self.directory = directory
  }

  func refresh() async {
    guard !isLoading else { return }
    isLoading = true
    errorMessage = nil
    defer { isLoading = false }

    do {
      try FileManager.default.createDirectory(
        at: directory,
        withIntermediateDirectories: true,
        attributes: nil
      )

      let urls = try FileManager.default.contentsOfDirectory(
        at: directory,
        includingPropertiesForKeys: [
          .fileSizeKey, .contentModificationDateKey,
        ],
        options: [.skipsHiddenFiles]
      )

      let archives =
        urls
        .filter { $0.pathExtension.lowercased() == "cbz" }
        .sorted {
          $0.lastPathComponent.localizedCaseInsensitiveCompare(
            $1.lastPathComponent
          ) == .orderedAscending
        }

      var loadedComics: [ComicBook] = []

      for url in archives {
        do {
          let archive = Kmp_ioFile(
            filePath: url.path,
            platformFd: nil
          )
          let comic = try await ArchiveAPI().loadComicBook(
            archive: archive
          )
          loadedComics.append(comic)
        } catch {
          // A damaged archive should not prevent other comics from loading.
          print(
            "Unable to read comic archive \(url.lastPathComponent): "
              + error.localizedDescription
          )
        }
      }

      comics = loadedComics
    } catch {
      errorMessage = error.localizedDescription
    }
  }
}

struct HomeView: View {
  @StateObject private var library: LibraryStore
  @StateViewModel private var downloadsViewModel: DownloadsViewModel =
    Koin.instance.get()
  @State private var selection: AppDestination? = .library
  @State private var searchText = ""
  @State private var sortOrder: LibrarySortOrder = .recentlyAdded
  @State private var layout: LibraryLayout = .grid
  @State private var selectedComic: ComicBook?

  init(libraryDirectory: URL) {
    _library = StateObject(
      wrappedValue: LibraryStore(directory: libraryDirectory)
    )
  }

  private var filteredComics: [ComicBook] {
    let query = searchText.trimmingCharacters(in: .whitespacesAndNewlines)

    let matching = library.comics.filter { comic in
      guard !query.isEmpty else { return true }

      let metadata = comic.metadata
      return [
        metadata.series,
        metadata.title,
        metadata.issueNumber,
        metadata.publisher,
        comic.filename,
      ].contains {
        $0.localizedCaseInsensitiveContains(query)
      }
    }

    switch sortOrder {
    case .recentlyAdded:
      return matching.sorted { $0.lastModified > $1.lastModified }

    case .series:
      return matching.sorted {
        seriesName($0).localizedStandardCompare(seriesName($1))
          == .orderedAscending
      }

    case .issueNumber:
      return matching.sorted {
        let lhs =
          Double($0.metadata.issueNumber)
          ?? Double.greatestFiniteMagnitude
        let rhs =
          Double($1.metadata.issueNumber)
          ?? Double.greatestFiniteMagnitude

        if lhs != rhs { return lhs < rhs }

        return $0.metadata.issueNumber.localizedStandardCompare(
          $1.metadata.issueNumber
        ) == .orderedAscending
      }

    case .title:
      return matching.sorted {
        titleName($0).localizedStandardCompare(titleName($1))
          == .orderedAscending
      }
    }
  }

  var body: some View {
    ZStack {
      NavigationSplitView {
        List(selection: $selection) {
          ForEach(AppDestination.allCases) { destination in
            NavigationLink(value: destination) {
              Label(
                destination.title,
                systemImage: destination.systemImage
              )
            }
          }
        }
        .navigationTitle("Variant")
        .listStyle(.sidebar)
      } detail: {
        NavigationStack {
          destinationView
        }
      }

      if let comic = selectedComic {
        ComicReaderView(comic: comic) {
          selectedComic = nil
        }
        .ignoresSafeArea()
        .zIndex(1)
      }
    }
    .task {
      await library.refresh()
    }
  }

  @ViewBuilder
  private var destinationView: some View {
    switch selection ?? .library {
    case .library:
      libraryView

    case .discover:
      DiscoverView(
        onViewDownloads: {
          selection = .downloads
        },
        downloadsViewModel: downloadsViewModel
      )

    case .downloads:
      DownloadsView(viewModel: downloadsViewModel)

    case .settings:
      CatalogSettingsView()
    }
  }

  private var libraryView: some View {
    Group {
      if library.isLoading && library.comics.isEmpty {
        ProgressView("Loading your library…")
          .frame(maxWidth: .infinity, maxHeight: .infinity)

      } else if let error = library.errorMessage,
        library.comics.isEmpty
      {
        ContentStateView(
          title: "Unable to load library",
          message: error,
          image: "exclamationmark.triangle"
        ) {
          Task { await library.refresh() }
        }

      } else if library.comics.isEmpty {
        ContentStateView(
          title: "Your library is empty",
          message: "Add CBZ files to get started.",
          image: "books.vertical"
        ) {
          Task { await library.refresh() }
        }

      } else if filteredComics.isEmpty {
        ContentStateView(
          title: "No matching comics",
          message: "No comics match ‘\(searchText)’.",
          image: "magnifyingglass"
        ) {
          searchText = ""
        }

      } else if layout == .grid {
        ScrollView {
          LazyVGrid(
            columns: [
              GridItem(.adaptive(minimum: 160), spacing: 20)
            ],
            alignment: .leading,
            spacing: 24
          ) {
            ForEach(filteredComics, id: \.path) { comic in
              ComicGridCard(comic: comic)
                .contentShape(Rectangle())
                .onTapGesture {
                  selectedComic = comic
                }
            }
          }
          .padding(24)
        }

      } else {
        List(filteredComics, id: \.path) { comic in
          ComicListRow(comic: comic)
            .contentShape(Rectangle())
            .onTapGesture {
              selectedComic = comic
            }
        }
        .listStyle(.plain)
      }
    }
    .navigationTitle("Your Library")
    .searchable(text: $searchText, prompt: "Search comics")
    .toolbar {
      ToolbarItemGroup(placement: .navigationBarTrailing) {
        Menu {
          Picker("Sort by", selection: $sortOrder) {
            ForEach(LibrarySortOrder.allCases) { order in
              Text(order.rawValue).tag(order)
            }
          }
        } label: {
          Image(systemName: "arrow.up.arrow.down")
        }
        .accessibilityLabel("Sort library")

        Button {
          layout = layout == .grid ? .list : .grid
        } label: {
          Image(
            systemName: layout == .grid
              ? "list.bullet"
              : "square.grid.2x2"
          )
        }
        .accessibilityLabel(
          layout == .grid ? "Show as list" : "Show as grid"
        )

        Button {
          Task { await library.refresh() }
        } label: {
          Image(systemName: "arrow.clockwise")
        }
        .disabled(library.isLoading)
        .accessibilityLabel("Refresh library")
      }
    }
  }

  private func placeholderView(
    title: String,
    message: String,
    image: String
  ) -> some View {
    ContentStateView(
      title: title,
      message: message,
      image: image,
      action: nil
    )
    .navigationTitle(title)
  }

  private func seriesName(_ comic: ComicBook) -> String {
    let series = comic.metadata.series.trimmingCharacters(
      in: .whitespacesAndNewlines
    )
    return series.isEmpty ? titleName(comic) : series
  }

  private func titleName(_ comic: ComicBook) -> String {
    let title = comic.metadata.title.trimmingCharacters(
      in: .whitespacesAndNewlines
    )
    if !title.isEmpty { return title }

    let series = comic.metadata.series.trimmingCharacters(
      in: .whitespacesAndNewlines
    )
    return series.isEmpty ? comic.filename : series
  }
}

#Preview {
  HomeView(
    libraryDirectory: FileManager.default.temporaryDirectory
      .appendingPathComponent("VariantPreviewLibrary")
  )
}
