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

struct ComicListRow: View {
  let comic: ComicBook

  private var displayTitle: String {
    let series = comic.metadata.series.trimmingCharacters(
      in: .whitespacesAndNewlines,
    )
    if !series.isEmpty { return series }

    let title = comic.metadata.title.trimmingCharacters(
      in: .whitespacesAndNewlines,
    )
    return title.isEmpty ? comic.filename : title
  }

  private var localizedIssueNumber: String {
    AppLocalization.localizedFormat(
      MR.strings().comic_issue_number,
      arguments: [comic.metadata.issueNumber],
    )
  }

  private var details: String {
    [
      comic.metadata.issueNumber.isEmpty
        ? nil : localizedIssueNumber,
      comic.metadata.publisher.isEmpty
        ? nil : comic.metadata.publisher,
      comic.metadata.year > 0
        ? String(comic.metadata.year) : nil,
    ]
    .compactMap(\.self)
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

#Preview {
  List {
    ComicListRow(comic: COMIC_BOOK_LIST[0])
  }
  .listStyle(.plain)
  .padding()
}
