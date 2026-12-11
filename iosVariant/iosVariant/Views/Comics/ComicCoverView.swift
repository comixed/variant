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

struct ComicCoverView: View {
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
        tag: "ComicCoverView",
        message:
          "Cover debug: \(comic.filename), pages: \(comic.pages.count)"
      )

      guard comic.pages.count > 0 else {
        Log().info(tag: "ComicCoverView", message: "Cover debug: comic has no pages")
        return
      }

      let firstPage = comic.pages[0]
      Log().debug(
        tag: "ComicCoverView",
        message: "Cover debug: first page type: \(type(of: firstPage))"
      )

      guard let page = firstPage as? ComicPage else {
        Log().error(
          tag: "ComicCoverView",
          message: "Cover debug: first page is not a ComicPage"
        )
        return
      }

      Log().debug(
        tag: "ComicCoverView",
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
            tag: "ComicCoverView",
            message: "Cover debug: ArchiveAPI returned nil"
          )
          return
        }

        print("Cover debug: received \(bytes.size) bytes")

        guard let decodedImage = bytes.toUIImage() else {
          Log().error(
            tag: "ComicCoverView",
            message: "Cover debug: UIImage conversion failed"
          )
          return
        }

        Log().debug(
          tag: "ComicCoverView",
          message: "Cover debug: image decoded successfully"
        )
        image = decodedImage
      } catch {
        Log().error(
          tag: "ComicCoverView",
          message:
            "Cover debug: load failed: \(error.localizedDescription)"
        )
      }
    }
  }
}

#Preview {
  ComicCoverView(comic: COMIC_BOOK_LIST[0])
    .frame(width: 160, height: 240)
    .padding()
}
