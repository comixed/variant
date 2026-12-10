/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2025, The ComiXed Project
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
  @State private var selection: AppDestination? = .library
  @State private var searchText = ""
  @State private var sortOrder: LibrarySortOrder = .recentlyAdded
  @State private var layout: LibraryLayout = .grid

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
      placeholderView(
        title: "Discover",
        message: "Browse your OPDS catalogs here.",
        image: "safari"
      )

    case .downloads:
      placeholderView(
        title: "Downloads",
        message: "Your downloaded comics will appear here.",
        image: "arrow.down.circle"
      )

    case .settings:
      placeholderView(
        title: "Settings",
        message: "Manage your Variant preferences here.",
        image: "gear"
      )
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
            }
          }
          .padding(24)
        }

      } else {
        List(filteredComics, id: \.path) { comic in
          ComicListRow(comic: comic)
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

private struct ComicGridCard: View {
  let comic: ComicBook

  private var displayTitle: String {
    let series = comic.metadata.series.trimmingCharacters(
      in: .whitespacesAndNewlines
    )
    if !series.isEmpty { return series }

    let title = comic.metadata.title.trimmingCharacters(
      in: .whitespacesAndNewlines
    )
    return title.isEmpty ? comic.filename : title
  }

  var body: some View {
    VStack(alignment: .leading, spacing: 8) {
      ComicCoverView(comic: comic)
        .aspectRatio(2.0 / 3.0, contentMode: .fit)
        .frame(maxWidth: .infinity)
        .clipShape(RoundedRectangle(cornerRadius: 8))

      Text(displayTitle)
        .font(.headline)
        .lineLimit(2)
        .frame(maxWidth: .infinity, alignment: .leading)

      if !comic.metadata.issueNumber.isEmpty {
        Text("#\(comic.metadata.issueNumber)")
          .font(.subheadline)
          .foregroundStyle(.secondary)
      }
    }
  }
}

private struct ComicListRow: View {
  let comic: ComicBook

  private var displayTitle: String {
    let series = comic.metadata.series.trimmingCharacters(
      in: .whitespacesAndNewlines
    )
    if !series.isEmpty { return series }

    let title = comic.metadata.title.trimmingCharacters(
      in: .whitespacesAndNewlines
    )
    return title.isEmpty ? comic.filename : title
  }

  private var details: String {
    [
      comic.metadata.issueNumber.isEmpty
        ? nil : "#\(comic.metadata.issueNumber)",
      comic.metadata.publisher.isEmpty
        ? nil : comic.metadata.publisher,
      comic.metadata.year > 0
        ? String(comic.metadata.year) : nil,
    ]
    .compactMap { $0 }
    .joined(separator: " · ")
  }

  var body: some View {
    HStack(spacing: 14) {
      ComicCoverView(comic: comic)
        .frame(width: 64, height: 96)
        .clipShape(RoundedRectangle(cornerRadius: 6))

      VStack(alignment: .leading, spacing: 5) {
        Text(displayTitle)
          .font(.headline)
          .lineLimit(2)

        if !details.isEmpty {
          Text(details)
            .font(.subheadline)
            .foregroundStyle(.secondary)
            .lineLimit(2)
        }

        Text(comic.filename)
          .font(.caption)
          .foregroundStyle(.tertiary)
          .lineLimit(1)
      }
    }
    .padding(.vertical, 4)
  }
}

private struct ComicCoverView: View {
  let comic: ComicBook
  @State private var image: UIImage?

  var body: some View {
    Group {
      if let image {
        Image(uiImage: image)
          .resizable()
          .scaledToFit()
      } else {
        ZStack {
          RoundedRectangle(cornerRadius: 8)
            .fill(Color.secondary.opacity(0.12))

          Image(systemName: "book.closed")
            .font(.largeTitle)
            .foregroundStyle(.tertiary)
        }
      }
    }
    .task(id: comic.path) {
      Log().debug(
        tag: TAG,
        message:
          "Cover debug: \(comic.filename), pages: \(comic.pages.count)"
      )

      guard comic.pages.count > 0 else {
        Log().info(tag: TAG, message: "Cover debug: comic has no pages")
        return
      }

      let firstPage = comic.pages[0]
      Log().debug(
        tag: TAG,
        message: "Cover debug: first page type: \(type(of: firstPage))"
      )

      guard let page = firstPage as? ComicPage else {
        Log().error(
          tag: TAG,
          message: "Cover debug: first page is not a ComicPage"
        )
        return
      }

      Log().debug(
        tag: TAG,
        message:
          "Cover debug: loading \(page.filename) from \(comic.path)"
      )

      do {
        guard
          let bytes = try await ArchiveAPI().loadCover(
            comicFilename: comic.path,
            pageFilename: page.filename
          )
        else {
          Log().error(
            tag: TAG,
            message: "Cover debug: ArchiveAPI returned nil"
          )
          return
        }

        print("Cover debug: received \(bytes.size) bytes")

        guard let decodedImage = bytes.toUIImage() else {
          Log().error(
            tag: TAG,
            message: "Cover debug: UIImage conversion failed"
          )
          return
        }

        Log().debug(
          tag: TAG,
          message: "Cover debug: image decoded successfully"
        )
        image = decodedImage
      } catch {
        Log().error(
          tag: TAG,
          message:
            "Cover debug: load failed: \(error.localizedDescription)"
        )
      }
    }
  }
}

private struct ContentStateView: View {
  let title: String
  let message: String
  let image: String
  let action: (() -> Void)?

  var body: some View {
    VStack(spacing: 12) {
      Image(systemName: image)
        .font(.system(size: 42))
        .foregroundStyle(.secondary)

      Text(title)
        .font(.title3.weight(.semibold))

      Text(message)
        .font(.body)
        .foregroundStyle(.secondary)
        .multilineTextAlignment(.center)

      if let action {
        Button("Try again", action: action)
          .buttonStyle(.borderedProminent)
          .padding(.top, 4)
      }
    }
    .padding(32)
    .frame(maxWidth: .infinity, maxHeight: .infinity)
  }
}
