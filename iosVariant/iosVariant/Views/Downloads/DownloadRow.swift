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

struct DownloadRow: View {
  let download: DownloadItem
  let onStart: () -> Void
  let onCancel: () -> Void
  let onRemove: () -> Void

  private var statusTitle: String {
    switch download.status {
    case .queued: "Queued"
    case .downloading: "Downloading"
    case .completed: "Completed"
    case .failed: "Failed"
    case .cancelled: "Cancelled"
    default: "Unknown"
    }
  }

  private var downloadedSize: String {
    ByteCountFormatter.string(
      fromByteCount: download.downloadedBytes,
      countStyle: .file
    )
  }

  private var totalSize: String {
    guard let totalBytes = download.totalBytes?.int64Value else {
      return "unknown size"
    }
    return ByteCountFormatter.string(fromByteCount: totalBytes, countStyle: .file)
  }

  var body: some View {
    VStack(alignment: .leading, spacing: 8) {
      Text(download.publication.title ?? download.destinationFilename)
        .font(.headline)

      Text(download.catalogName)
        .font(.caption)
        .foregroundStyle(.secondary)

      Text(statusTitle)
        .font(.subheadline.weight(.medium))

      if download.status == .downloading {
        if let totalBytes = download.totalBytes?.int64Value, totalBytes > 0 {
          ProgressView(
            value: Double(download.downloadedBytes),
            total: Double(totalBytes)
          )
        } else {
          ProgressView()
        }

        Text("\(downloadedSize) of \(totalSize)")
          .font(.caption)
          .foregroundStyle(.secondary)
      }

      if let errorMessage = download.errorMessage {
        Text(errorMessage)
          .font(.caption)
          .foregroundStyle(.red)
      }

      HStack {
        switch download.status {
        case .queued, .failed, .cancelled:
          Button(download.status == .queued ? "Start" : "Retry", action: onStart)
            .buttonStyle(.borderedProminent)
        case .downloading:
          Button("Cancel", action: onCancel)
            .buttonStyle(.bordered)
        case .completed:
          EmptyView()
        default:
          EmptyView()
        }

        Button("Remove", action: onRemove)
          .buttonStyle(.bordered)
      }
    }
    .padding()
    .frame(maxWidth: .infinity, alignment: .leading)
    .background(.background, in: RoundedRectangle(cornerRadius: 12))
    .overlay {
      RoundedRectangle(cornerRadius: 12)
        .strokeBorder(.quaternary, lineWidth: 1)
    }
  }
}
