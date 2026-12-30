/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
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

import SwiftUI
import shared

struct DownloadsContent: View {
  let state: DownloadsState
  let onRefresh: () -> Void
  let onStart: (String) -> Void
  let onCancel: (String) -> Void
  let onRemove: (String) -> Void

  private var inProgress: [DownloadItem] {
    state.downloads.filter {
      $0.status == .queued || $0.status == .downloading
    }
  }

  private var completed: [DownloadItem] {
    state.downloads.filter { $0.status == .completed }
  }

  private var needsAttention: [DownloadItem] {
    state.downloads.filter {
      $0.status == .failed || $0.status == .cancelled
    }
  }

  var body: some View {
    VStack(spacing: 16) {
      HStack {
        Text(AppLocalization.localized(MR.strings().downloads_title))
          .font(.largeTitle)
          .fontWeight(.semibold)

        Spacer()

        Button(action: onRefresh) {
          Image(systemName: "arrow.clockwise")
        }
        .accessibilityLabel(
          AppLocalization.localized(MR.strings().downloads_refresh),
        )
      }
      .padding(.horizontal)

      if let error = state.error {
        Text(error)
          .font(.callout)
          .foregroundStyle(.red)
          .frame(maxWidth: .infinity, alignment: .leading)
          .padding(.horizontal)
      }

      if state.downloads.isEmpty {
        ContentUnavailableView(
          AppLocalization.localized(MR.strings().downloads_empty_title),
          systemImage: "arrow.down.circle",
          description: Text(
            AppLocalization.localized(MR.strings().downloads_empty_description),
          ),
        )
        .frame(maxWidth: .infinity, maxHeight: .infinity)
      } else {
        ScrollView {
          LazyVStack(alignment: .leading, spacing: 20) {
            downloadSection(
              AppLocalization.localized(
                MR.strings().downloads_section_in_progress,
              ),
              downloads: inProgress,
            )
            downloadSection(
              AppLocalization.localized(
                MR.strings().downloads_section_completed,
              ),
              downloads: completed,
            )
            downloadSection(
              AppLocalization.localized(
                MR.strings().downloads_section_needs_attention,
              ),
              downloads: needsAttention,
            )
          }
          .padding(.horizontal)
          .padding(.bottom)
        }
      }
    }
    .padding(.vertical)
  }

  @ViewBuilder
  private func downloadSection(
    _ title: String,
    downloads: [DownloadItem],
  ) -> some View {
    if !downloads.isEmpty {
      LazyVStack(alignment: .leading, spacing: 8) {
        Text(title)
          .font(.title2)
          .fontWeight(.semibold)

        ForEach(Array(downloads.enumerated()), id: \.element.id) { _, download in
          DownloadRow(
            download: download,
            onStart: { onStart(download.id) },
            onCancel: { onCancel(download.id) },
            onRemove: { onRemove(download.id) },
          )
        }
      }
    }
  }
}

#Preview("Empty downloads") {
  DownloadsContent(
    state: DownloadsState(downloads: [], error: nil),
    onRefresh: {},
    onStart: { _ in },
    onCancel: { _ in },
    onRemove: { _ in },
  )
}
