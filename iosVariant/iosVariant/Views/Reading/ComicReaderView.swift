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

struct ComicReaderView: View {
  let comic: ComicBook
  let onClose: () -> Void

  @StateObject private var imageLoader: ImageLoader
  @State private var currentPageIndex = 0
  @State private var controlsVisible = false

  init(comic: ComicBook, onClose: @escaping () -> Void) {
    self.comic = comic
    self.onClose = onClose
    _imageLoader = StateObject(
      wrappedValue: ImageLoader(comicBook: comic),
    )
  }

  private var pageCount: Int {
    Int(comic.pages.count)
  }

  var body: some View {
    GeometryReader { geometry in
      ZStack {
        Color.black.ignoresSafeArea()

        if let image = imageLoader.image {
          Image(uiImage: image)
            .resizable()
            .scaledToFit()
            .frame(
              maxWidth: geometry.size.width,
              maxHeight: geometry.size.height,
            )
            .accessibilityLabel(
              AppLocalization.localizedFormat(
                MR.strings().reader_page_accessibility,
                arguments: [comic.filename, currentPageIndex + 1],
              ),
            )
        } else if pageCount == 0 {
          Text(AppLocalization.localized(MR.strings().reader_no_readable_pages))
            .foregroundStyle(.white)
        } else {
          ProgressView()
            .tint(.white)
            .accessibilityLabel(AppLocalization.localized(MR.strings().library_loading))
        }

        HStack(spacing: 0) {
          Color.clear
            .contentShape(Rectangle())
            .onTapGesture { showPreviousPage() }
            .accessibilityLabel(AppLocalization.localized(MR.strings().reader_previous_page))
            .accessibilityAddTraits(.isButton)

          Color.clear
            .contentShape(Rectangle())
            .onTapGesture { controlsVisible.toggle() }
            .accessibilityHidden(true)

          Color.clear
            .contentShape(Rectangle())
            .onTapGesture { showNextPage() }
            .accessibilityLabel(AppLocalization.localized(MR.strings().reader_next_page))
            .accessibilityAddTraits(.isButton)
        }

        if controlsVisible {
          VStack {
            HStack {
              Button(action: onClose) {
                Image(systemName: "xmark")
                  .font(.title3.weight(.semibold))
                  .padding(12)
                  .background(.ultraThinMaterial, in: Circle())
              }
              .accessibilityLabel(AppLocalization.localized(MR.strings().reader_close))
              .accessibilityHint(AppLocalization.localized(MR.strings().reader_stop_reading))

              Spacer()

              Text(
                AppLocalization.localizedFormat(
                  MR.strings().reader_page_indicator,
                  arguments: [currentPageIndex + 1, pageCount],
                ),
              )
              .font(.headline)
              .padding(.horizontal, 14)
              .padding(.vertical, 10)
              .background(.ultraThinMaterial, in: Capsule())
            }
            .padding()

            Spacer()
          }
        }
      }
      .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
    .preferredColorScheme(.dark)
    .statusBarHidden(true)
    .onChange(of: currentPageIndex) { _, index in
      guard index >= 0, index < pageCount else { return }
      let page = comic.pages[index] as! ComicPage
      imageLoader.loadPage(filename: page.filename)
    }
  }

  private func showPreviousPage() {
    currentPageIndex = Int(
      ComicPageNavigation.shared.previousPageIndex(
        currentIndex: Int32(currentPageIndex),
        pageCount: Int32(pageCount),
      ),
    )
  }

  private func showNextPage() {
    currentPageIndex = Int(
      ComicPageNavigation.shared.nextPageIndex(
        currentIndex: Int32(currentPageIndex),
        pageCount: Int32(pageCount),
      ),
    )
  }
}

#Preview {
  ComicReaderView(comic: COMIC_BOOK_LIST[0], onClose: {})
}
