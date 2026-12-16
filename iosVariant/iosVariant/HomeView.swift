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

import CryptoKit
import KMPObservableViewModelSwiftUI
import SwiftUI
import shared

private let TAG = "HomeView"

@MainActor
private final class LibraryStore: ObservableObject {
  @Published private(set) var comics: [ComicBook] = []
  @Published private(set) var isLoading = false
  @Published private(set) var errorMessage: String?

  private let directory: URL

  init(directory: URL) {
    self.directory = directory
  }

  private func materializeInLocalCache(_ sourceURL: URL) async throws -> URL {
    let fileManager = FileManager.default

    // Local Documents files do not need iCloud materialization.
    let values = try sourceURL.resourceValues(
      forKeys: [.isUbiquitousItemKey]
    )

    guard values.isUbiquitousItem == true else {
      return sourceURL
    }

    return try await withCheckedThrowingContinuation {
      (continuation: CheckedContinuation<URL, Error>) in
      DispatchQueue.global(qos: .userInitiated).async {
        do {
          guard
            let cacheDirectory = fileManager.urls(
              for: .cachesDirectory,
              in: .userDomainMask
            ).first
          else {
            throw CocoaError(.fileNoSuchFile)
          }

          let directory = cacheDirectory.appendingPathComponent(
            "VariantLibraryCache",
            isDirectory: true
          )
          try fileManager.createDirectory(
            at: directory,
            withIntermediateDirectories: true
          )

          let cacheKey = SHA256.hash(
            data: Data(sourceURL.standardizedFileURL.absoluteString.utf8)
          )
          .map { String(format: "%02x", $0) }
          .joined()

          let destinationURL = directory.appendingPathComponent(
            "\(cacheKey).\(sourceURL.pathExtension)"
          )

          try fileManager.startDownloadingUbiquitousItem(at: sourceURL)

          let deadline = Date().addingTimeInterval(120)
          var isAvailable = false

          while Date() < deadline {
            let values = try sourceURL.resourceValues(
              forKeys: [.ubiquitousItemDownloadingStatusKey]
            )

            if let status = values.ubiquitousItemDownloadingStatus,
              status == .current || status == .downloaded
            {
              isAvailable = true
              break
            }

            Thread.sleep(forTimeInterval: 0.5)
          }

          guard isAvailable else {
            throw NSError(
              domain: NSCocoaErrorDomain,
              code: NSFileReadUnknownError,
              userInfo: [
                NSLocalizedDescriptionKey:
                  "Timed out waiting for iCloud to download \(sourceURL.lastPathComponent)."
              ]
            )
          }

          let coordinator = NSFileCoordinator(filePresenter: nil)
          var coordinationError: NSError?
          var copyError: Error?

          coordinator.coordinate(
            readingItemAt: sourceURL,
            options: .withoutChanges,
            error: &coordinationError
          ) { coordinatedURL in
            do {
              if fileManager.fileExists(atPath: destinationURL.path) {
                try fileManager.removeItem(at: destinationURL)
              }

              try fileManager.copyItem(
                at: coordinatedURL,
                to: destinationURL
              )
            } catch {
              copyError = error
            }
          }

          if let coordinationError {
            throw coordinationError
          }

          if let copyError {
            throw copyError
          }

          continuation.resume(returning: destinationURL)
        } catch {
          continuation.resume(throwing: error)
        }
      }
    }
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
          let localURL = try await materializeInLocalCache(url)
          let archive = Kmp_ioFile(
            filePath: localURL.path,
            platformFd: nil
          )
          let comic = try await ArchiveAPI().loadComicBook(
            archive: archive
          )
          loadedComics.append(comic)
        } catch {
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
  @State private var grouping: LibraryGrouping
  @State private var layout: LibraryLayoutPreference
  @State private var expandedGroups: [String: Bool] = [:]
  @State private var selectedComic: ComicBook?

  private let groupingRepository: LibraryGroupingRepository

  init(libraryDirectory: URL) {
    let repository: LibraryGroupingRepository = Koin.instance.get()
    groupingRepository = repository
    _grouping = State(initialValue: repository.getGrouping())
    _layout = State(initialValue: repository.getLayout())
    _library = StateObject(
      wrappedValue: LibraryStore(directory: libraryDirectory)
    )
  }

  private var filteredComics: [ComicBook] {
    let query = searchText.trimmingCharacters(in: .whitespacesAndNewlines)

    return library.comics.filter { comic in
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
  }

  private var comicGroups: [LibraryComicGroup] {
    grouping.group(comics: filteredComics)
  }

  private func isGroupExpanded(_ title: String) -> Bool {
    expandedGroups[title]
      ?? groupingRepository.isGroupExpanded(grouping: grouping, title: title)
  }

  private func toggleGroup(_ title: String) {
    let expanded = !isGroupExpanded(title)
    expandedGroups[title] = expanded
    groupingRepository.saveGroupExpanded(
      grouping: grouping,
      title: title,
      expanded: expanded
    )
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
            ForEach(comicGroups, id: \.title) { group in
              Section {
                if isGroupExpanded(group.title) {
                  ForEach(group.comics, id: \.path) { comic in
                    ComicGridCard(comic: comic)
                      .contentShape(Rectangle())
                      .onTapGesture {
                        selectedComic = comic
                      }
                  }
                }
              } header: {
                Button {
                  toggleGroup(group.title)
                } label: {
                  HStack {
                    Image(
                      systemName: isGroupExpanded(group.title)
                        ? "chevron.down"
                        : "chevron.right"
                    )
                    Text(group.title)
                      .font(.headline)
                    Spacer()
                  }
                  .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .frame(maxWidth: .infinity, alignment: .leading)
              }
            }
          }
          .padding(24)
        }

      } else {
        List {
          ForEach(comicGroups, id: \.title) { group in
            Section {
              if isGroupExpanded(group.title) {
                ForEach(group.comics, id: \.path) { comic in
                  ComicListRow(comic: comic)
                    .contentShape(Rectangle())
                    .onTapGesture {
                      selectedComic = comic
                    }
                }
              }
            } header: {
              Button {
                toggleGroup(group.title)
              } label: {
                HStack {
                  Image(
                    systemName: isGroupExpanded(group.title)
                      ? "chevron.down"
                      : "chevron.right"
                  )
                  Text(group.title)
                  Spacer()
                }
                .contentShape(Rectangle())
              }
              .buttonStyle(.plain)
              .frame(maxWidth: .infinity, alignment: .leading)
            }
          }
        }
        .listStyle(.plain)
      }
    }
    .navigationTitle("Your Library")
    .searchable(text: $searchText, prompt: "Search comics")
    .onChange(of: grouping) { _, newGrouping in
      expandedGroups.removeAll()
      groupingRepository.saveGrouping(grouping: newGrouping)
    }
    .toolbar {
      ToolbarItemGroup(placement: .navigationBarTrailing) {
        Menu {
          Picker("Group by", selection: $grouping) {
            Text("Publisher").tag(LibraryGrouping.publisher)
            Text("Series").tag(LibraryGrouping.series)
            Text("Cover Year").tag(LibraryGrouping.coverYear)
            Text("Ungrouped").tag(LibraryGrouping.ungrouped)
          }
        } label: {
          Image(systemName: "rectangle.3.group")
        }
        .accessibilityLabel("Group library")

        Button {
          layout =
            layout == .grid
            ? .list
            : .grid
          groupingRepository.saveLayout(layout: layout)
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
}

#Preview {
  HomeView(
    libraryDirectory: FileManager.default.temporaryDirectory
      .appendingPathComponent("VariantPreviewLibrary")
  )
}
