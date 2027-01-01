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
    // Local Documents files do not need iCloud materialization.
    let values = try sourceURL.resourceValues(
      forKeys: [.isUbiquitousItemKey],
    )

    guard values.isUbiquitousItem == true else {
      return sourceURL
    }

    return try await Task.detached(priority: .userInitiated) {
      try Self.copyUbiquitousItemToLocalCache(sourceURL)
    }.value
  }

  private nonisolated static func copyUbiquitousItemToLocalCache(
    _ sourceURL: URL,
  ) throws -> URL {
    let fileManager = FileManager.default

    guard
      let cacheDirectory = fileManager.urls(
        for: .cachesDirectory,
        in: .userDomainMask,
      ).first
    else {
      throw CocoaError(.fileNoSuchFile)
    }

    let directory = cacheDirectory.appendingPathComponent(
      "VariantLibraryCache",
      isDirectory: true,
    )

    try fileManager.createDirectory(
      at: directory,
      withIntermediateDirectories: true,
    )

    let cacheKey = SHA256.hash(
      data: Data(sourceURL.standardizedFileURL.absoluteString.utf8),
    )
    .map { String(format: "%02x", $0) }
    .joined()

    let destinationURL = directory.appendingPathComponent(
      "\(cacheKey).\(sourceURL.pathExtension)",
    )

    try fileManager.startDownloadingUbiquitousItem(at: sourceURL)

    let deadline = Date().addingTimeInterval(120)
    var isAvailable = false

    while Date() < deadline {
      let values = try sourceURL.resourceValues(
        forKeys: [.ubiquitousItemDownloadingStatusKey],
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
        ],
      )
    }

    let coordinator = NSFileCoordinator(filePresenter: nil)
    var coordinationError: NSError?
    var copyError: Error?

    coordinator.coordinate(
      readingItemAt: sourceURL,
      options: .withoutChanges,
      error: &coordinationError,
    ) { coordinatedURL in
      do {
        if fileManager.fileExists(atPath: destinationURL.path) {
          try fileManager.removeItem(at: destinationURL)
        }

        try fileManager.copyItem(
          at: coordinatedURL,
          to: destinationURL,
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

    return destinationURL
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
        attributes: nil,
      )

      let urls = try FileManager.default.contentsOfDirectory(
        at: directory,
        includingPropertiesForKeys: [
          .fileSizeKey, .contentModificationDateKey,
        ],
        options: [.skipsHiddenFiles],
      )

      let archives =
        urls
        .filter { $0.pathExtension.lowercased() == "cbz" }
        .sorted {
          $0.lastPathComponent.localizedCaseInsensitiveCompare(
            $1.lastPathComponent,
          ) == .orderedAscending
        }

      var loadedComics: [ComicBook] = []

      for url in archives {
        do {
          let localURL = try await materializeInLocalCache(url)
          let archive = Kmp_ioFile(
            filePath: localURL.path,
            platformFd: nil,
          )
          let comic = try await ArchiveAPI().loadComicBook(
            archive: archive,
          )
          loadedComics.append(comic)
        } catch {
          print(
            "Unable to read comic archive \(url.lastPathComponent): "
              + error.localizedDescription,
          )
        }
      }

      comics = loadedComics
    } catch {
      errorMessage = error.localizedDescription
    }
  }

  func deleteComics(paths: Set<String>) async throws {
    guard !paths.isEmpty else { return }

    let fileManager = FileManager.default
    let urls = try fileManager.contentsOfDirectory(
      at: directory,
      includingPropertiesForKeys: [.isUbiquitousItemKey],
      options: [.skipsHiddenFiles],
    )
    .filter { $0.pathExtension.lowercased() == "cbz" }

    // Resolve every ComicBook.path to its original archive before deleting.
    // For iCloud files, ComicBook.path points to the materialized cache copy.
    var sourceURLs: [URL] = []

    for path in paths {
      let sourceURL = urls.first { url in
        if url.standardizedFileURL.path == path {
          return true
        }

        let cacheKey = SHA256.hash(
          data: Data(url.standardizedFileURL.absoluteString.utf8),
        )
        .map { String(format: "%02x", $0) }
        .joined()

        return URL(fileURLWithPath: path)
          .deletingPathExtension()
          .lastPathComponent == cacheKey
      }

      guard let sourceURL else {
        throw CocoaError(.fileNoSuchFile)
      }

      sourceURLs.append(sourceURL)
    }

    for sourceURL in sourceURLs {
      let coordinator = NSFileCoordinator(filePresenter: nil)
      var coordinationError: NSError?
      var deletionError: Error?

      coordinator.coordinate(
        writingItemAt: sourceURL,
        options: .forDeleting,
        error: &coordinationError,
      ) { coordinatedURL in
        do {
          try fileManager.removeItem(at: coordinatedURL)
        } catch {
          deletionError = error
        }
      }

      if let coordinationError {
        throw coordinationError
      }

      if let deletionError {
        throw deletionError
      }

      // The original archive has been deleted. It is now safe to remove
      // the corresponding materialized iCloud cache copy.
      let cacheKey = SHA256.hash(
        data: Data(sourceURL.standardizedFileURL.absoluteString.utf8),
      )
      .map { String(format: "%02x", $0) }
      .joined()

      if let cacheDirectory = fileManager.urls(
        for: .cachesDirectory,
        in: .userDomainMask,
      ).first?.appendingPathComponent(
        "VariantLibraryCache",
        isDirectory: true,
      ) {
        let cachedURL = cacheDirectory.appendingPathComponent(
          "\(cacheKey).\(sourceURL.pathExtension)",
        )

        if fileManager.fileExists(atPath: cachedURL.path) {
          try? fileManager.removeItem(at: cachedURL)
        }
      }
    }
  }
}

private struct ComicSelectionOverlay: ViewModifier {
  let isSelected: Bool

  func body(content: Content) -> some View {
    content
      .overlay(alignment: .topTrailing) {
        selectionIndicator
      }
      .overlay {
        selectionBorder
      }
  }

  @ViewBuilder
  private var selectionIndicator: some View {
    if isSelected {
      Image(systemName: "checkmark.circle.fill")
        .font(.title2)
        .foregroundStyle(.tint)
        .padding(8)
    }
  }

  @ViewBuilder
  private var selectionBorder: some View {
    if isSelected {
      RoundedRectangle(cornerRadius: 12)
        .stroke(.tint, lineWidth: 3)
    }
  }
}

private struct LibraryComicGridItem: View {
  let comic: ComicBook
  let isSelected: Bool
  let onTap: () -> Void
  let onLongPress: () -> Void

  var body: some View {
    ComicGridCard(comic: comic)
      .contentShape(Rectangle())
      .modifier(
        ComicSelectionOverlay(
          isSelected: isSelected,
        ),
      )
      .onTapGesture(perform: onTap)
      .onLongPressGesture(perform: onLongPress)
  }
}

private struct MetadataSheetItem: Identifiable {
  let comic: ComicBook

  var id: String {
    comic.path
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
  @State private var selectedComicPaths: Set<String> = []
  @State private var metadataComic: MetadataSheetItem?
  @State private var showingDeleteConfirmation = false
  @State private var libraryDeletionError: String?
  @State private var isInitialLoadComplete = false
  @State private var isSplashAnimationComplete = false

  private let groupingRepository: LibraryGroupingRepository

  init(libraryDirectory: URL) {
    let repository: LibraryGroupingRepository = Koin.instance.get()
    groupingRepository = repository
    _grouping = State(initialValue: repository.getGrouping())
    _layout = State(initialValue: repository.getLayout())
    _library = StateObject(
      wrappedValue: LibraryStore(directory: libraryDirectory),
    )
  }

  private func localizedGroupTitle(_ title: String) -> String {
    if title == "Other" {
      return AppLocalization.localized(MR.strings().library_group_other)
    }

    if grouping == .ungrouped, title == "Ungrouped" {
      return AppLocalization.localized(
        MR.strings().library_group_ungrouped,
      )
    }

    return title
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
      ?? groupingRepository.isGroupExpanded(
        grouping: grouping,
        title: title,
      )
  }

  private func toggleGroup(_ title: String) {
    let expanded = !isGroupExpanded(title)
    expandedGroups[title] = expanded
    groupingRepository.saveGroupExpanded(
      grouping: grouping,
      title: title,
      expanded: expanded,
    )
  }

  private func toggleComicSelection(_ comic: ComicBook) {
    if selectedComicPaths.contains(comic.path) {
      selectedComicPaths.remove(comic.path)
    } else {
      selectedComicPaths.insert(comic.path)
    }
  }

  private func handleComicTap(_ comic: ComicBook) {
    if selectedComicPaths.isEmpty {
      selectedComic = comic
    } else {
      toggleComicSelection(comic)
    }
  }

  private func handleComicLongPress(_ comic: ComicBook) {
    if selectedComicPaths.isEmpty {
      selectedComicPaths.insert(comic.path)
    } else {
      toggleComicSelection(comic)
    }
  }

  private func deleteSelectedComics() {
    let paths = selectedComicPaths

    Task {
      do {
        try await library.deleteComics(paths: paths)
        await library.refresh()
        selectedComicPaths.removeAll()
      } catch {
        libraryDeletionError = error.localizedDescription
      }
    }
  }

  @MainActor
  private func performInitialLoad() async {
    let startTime = Date()

    await library.refresh()

    let elapsed = Date().timeIntervalSince(startTime)
    let remaining = max(0, 1.5 - elapsed)

    if remaining > 0 {
      try? await Task.sleep(
        nanoseconds: UInt64(remaining * 1_000_000_000),
      )
    }

    isInitialLoadComplete = true
  }

  var body: some View {
    Group {
      if isInitialLoadComplete && isSplashAnimationComplete {
        ZStack {
          NavigationSplitView {
            List(selection: $selection) {
              ForEach(AppDestination.allCases) { destination in
                NavigationLink(value: destination) {
                  Label(
                    destination.title,
                    systemImage: destination.systemImage,
                  )
                }
              }
            }
            .navigationTitle(
              AppLocalization.localized(MR.strings().app_name),
            )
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
      } else {
        AnimatedSplashView {
          isSplashAnimationComplete = true
        }
        .ignoresSafeArea()
      }
    }
    .task {
      await performInitialLoad()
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
        downloadsViewModel: downloadsViewModel,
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
        ProgressView(
          AppLocalization.localized(MR.strings().library_loading),
        )
        .frame(maxWidth: .infinity, maxHeight: .infinity)

      } else if let error = library.errorMessage,
        library.comics.isEmpty
      {
        ContentStateView(
          title: AppLocalization.localized(
            MR.strings().library_unable_to_load,
          ),
          message: error,
          image: "exclamationmark.triangle",
        ) {
          Task { await library.refresh() }
        }

      } else if library.comics.isEmpty {
        ContentStateView(
          title: AppLocalization.localized(
            MR.strings().library_empty_title,
          ),
          message: AppLocalization.localized(
            MR.strings().library_empty_description,
          ),
          image: "books.vertical",
        ) {
          Task { await library.refresh() }
        }

      } else if filteredComics.isEmpty {
        ContentStateView(
          title: AppLocalization.localized(
            MR.strings().library_no_search_results_title,
          ),
          message: AppLocalization.localizedFormat(
            MR.strings().library_no_search_results,
            arguments: [searchText],
          ),
          image: "magnifyingglass",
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
            spacing: 24,
          ) {
            ForEach(comicGroups, id: \.title) { group in
              Section {
                if isGroupExpanded(group.title) {
                  ForEach(group.comics, id: \.path) { comic in
                    LibraryComicGridItem(
                      comic: comic,
                      isSelected: selectedComicPaths.contains(comic.path),
                      onTap: {
                        handleComicTap(comic)
                      },
                      onLongPress: {
                        handleComicLongPress(comic)
                      },
                    )
                  }
                }
              } header: {
                Button {
                  toggleGroup(group.title)
                } label: {
                  HStack {
                    Image(
                      systemName: isGroupExpanded(
                        group.title,
                      )
                        ? "chevron.down"
                        : "chevron.right",
                    )
                    Text(localizedGroupTitle(group.title))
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
                    .overlay(alignment: .trailing) {
                      if selectedComicPaths.contains(
                        comic.path,
                      ) {
                        Image(
                          systemName: "checkmark.circle.fill",
                        )
                        .foregroundStyle(.tint)
                        .padding(.trailing, 8)
                      }
                    }
                    .onTapGesture {
                      handleComicTap(comic)
                    }
                    .onLongPressGesture {
                      handleComicLongPress(comic)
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
                      : "chevron.right",
                  )
                  Text(localizedGroupTitle(group.title))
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
    .navigationTitle(AppLocalization.localized(MR.strings().library_title))
    .searchable(
      text: $searchText,
      prompt: AppLocalization.localized(
        MR.strings().library_search_placeholder,
      ),
    )
    .onChange(of: grouping) { _, newGrouping in
      expandedGroups.removeAll()
      groupingRepository.saveGrouping(grouping: newGrouping)
    }
    .toolbar {
      ToolbarItemGroup(placement: .navigationBarTrailing) {
        if !selectedComicPaths.isEmpty {
          Button {
            selectedComicPaths.removeAll()
          } label: {
            Text("Cancel")
          }

          Text("\(selectedComicPaths.count) selected")

          if selectedComicPaths.count == 1 {
            Button {
              if let comic = library.comics.first(where: {
                selectedComicPaths.contains($0.path)
              }) {
                metadataComic = MetadataSheetItem(comic: comic)
              }
            } label: {
              Image(systemName: "info.circle")
            }
            .accessibilityLabel(
              AppLocalization.localized(
                MR.strings().comic_metadata_action,
              ),
            )
          }

          Button(role: .destructive) {
            showingDeleteConfirmation = true
          } label: {
            Image(systemName: "trash")
          }
          .accessibilityLabel("Delete selected comics")
        } else {
          Menu {
            Picker(
              AppLocalization.localized(
                MR.strings().library_group_by,
              ),
              selection: $grouping,
            ) {
              Text(
                AppLocalization.localized(
                  MR.strings().library_group_publisher,
                ),
              )
              .tag(LibraryGrouping.publisher)
              Text(
                AppLocalization.localized(
                  MR.strings().library_group_series,
                ),
              )
              .tag(LibraryGrouping.series)
              Text(
                AppLocalization.localized(
                  MR.strings().library_group_cover_year,
                ),
              )
              .tag(LibraryGrouping.coverYear)
              Text(
                AppLocalization.localized(
                  MR.strings().library_group_ungrouped,
                ),
              )
              .tag(LibraryGrouping.ungrouped)
            }
          } label: {
            Image(systemName: "rectangle.3.group")
          }
          .accessibilityLabel(
            AppLocalization.localized(MR.strings().library_group),
          )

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
                : "square.grid.2x2",
            )
          }
          .accessibilityLabel(
            AppLocalization.localized(
              layout == .grid
                ? MR.strings().library_switch_to_list
                : MR.strings().library_switch_to_grid,
            ),
          )

          Button {
            Task { await library.refresh() }
          } label: {
            Image(systemName: "arrow.clockwise")
          }
          .disabled(library.isLoading)
          .accessibilityLabel(
            AppLocalization.localized(MR.strings().library_refresh),
          )
        }
      }
    }
    .confirmationDialog(
      "Delete \(selectedComicPaths.count) selected comics?",
      isPresented: $showingDeleteConfirmation,
      titleVisibility: .visible,
    ) {
      Button("Delete", role: .destructive) {
        deleteSelectedComics()
      }
      Button("Cancel", role: .cancel) {}
    } message: {
      Text(
        "The selected comic archives will be permanently deleted from your library.",
      )
    }
    .alert(
      "Unable to delete comics",
      isPresented: Binding(
        get: { libraryDeletionError != nil },
        set: { if !$0 { libraryDeletionError = nil } },
      ),
    ) {
      Button("OK", role: .cancel) {
        libraryDeletionError = nil
      }
    } message: {
      Text(libraryDeletionError ?? "")
    }
    .sheet(item: $metadataComic) { item in
      ComicMetadataView(comic: item.comic)
    }
  }
}

#Preview {
  HomeView(
    libraryDirectory: FileManager.default.temporaryDirectory
      .appendingPathComponent("VariantPreviewLibrary"),
  )
}
