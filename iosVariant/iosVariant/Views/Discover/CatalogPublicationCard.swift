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

struct CatalogPublicationCard: View {
  let publication: CatalogPublication
  let download: DownloadItem?
  let onLoadCover: (String) async -> UIImage?
  let onDownload: () -> Void

  @State private var coverImage: UIImage?

  private var contributors: [String] {
    var names = Set<String>()
    return (publication.authors + publication.creators + publication.artists)
      .map(\.name)
      .filter { names.insert($0).inserted }
  }

  private var downloadedSize: String {
    ByteCountFormatter.string(
      fromByteCount: download?.downloadedBytes ?? 0,
      countStyle: .file,
    )
  }

  private var totalSize: String {
    guard let totalBytes = download?.totalBytes?.int64Value else {
      return AppLocalization.localized(MR.strings().download_unknown_size)
    }
    return ByteCountFormatter.string(fromByteCount: totalBytes, countStyle: .file)
  }

  var body: some View {
    HStack(alignment: .top, spacing: 16) {
      Group {
        if let coverImage {
          Image(uiImage: coverImage)
            .resizable()
            .aspectRatio(contentMode: .fit)
        } else {
          coverPlaceholder
        }
      }
      .frame(width: 88, height: 132)
      .accessibilityLabel(
        AppLocalization.localizedFormat(
          MR.strings().publication_cover_accessibility,
          arguments: [
            publication.title ?? AppLocalization.localized(MR.strings().publication_untitled)
          ],
        ),
      )

      VStack(alignment: .leading, spacing: 4) {
        Text(publication.title ?? AppLocalization.localized(MR.strings().publication_untitled))
          .font(.headline)

        if let subtitle = publication.subtitle {
          Text(subtitle)
            .font(.subheadline)
        }

        if !contributors.isEmpty {
          Text(contributors.joined(separator: ", "))
            .font(.caption)
        }

        if let published = publication.published {
          Text(published)
            .font(.caption)
        }

        Text(publication.description)
          .font(.caption)
          .lineLimit(4)

        downloadStatus
      }
      .frame(maxWidth: .infinity, alignment: .leading)
    }
    .padding(12)
    .frame(maxWidth: .infinity, alignment: .leading)
    .background(.background, in: RoundedRectangle(cornerRadius: 12))
    .overlay {
      RoundedRectangle(cornerRadius: 12)
        .stroke(.quaternary, lineWidth: 1)
    }
    .task(id: publication.coverUrl) {
      coverImage = nil
      guard let coverUrl = publication.coverUrl else { return }
      coverImage = await onLoadCover(coverUrl)
    }
  }

  @ViewBuilder
  private var downloadStatus: some View {
    switch download?.status {
    case .queued:
      Label(
        AppLocalization.localized(MR.strings().publication_download_queued),
        systemImage: "clock",
      )
      .font(.subheadline.weight(.medium))

    case .downloading:
      VStack(alignment: .leading, spacing: 4) {
        Label(
          AppLocalization.localized(MR.strings().publication_download_downloading),
          systemImage: "arrow.down.circle",
        )
        .font(.subheadline.weight(.medium))

        if let totalBytes = download?.totalBytes?.int64Value, totalBytes > 0 {
          ProgressView(
            value: Double(download?.downloadedBytes ?? 0),
            total: Double(totalBytes),
          )
        } else {
          ProgressView()
        }

        Text(
          AppLocalization.localizedFormat(
            MR.strings().download_progress,
            arguments: [downloadedSize, totalSize],
          ),
        )
        .font(.caption)
        .foregroundStyle(.secondary)
      }

    case .completed:
      Label(
        AppLocalization.localized(MR.strings().publication_download_downloaded),
        systemImage: "checkmark.circle",
      )
      .font(.subheadline.weight(.medium))
      .foregroundStyle(.green)

    case .failed:
      VStack(alignment: .leading, spacing: 4) {
        Label(
          AppLocalization.localized(MR.strings().publication_download_failed),
          systemImage: "exclamationmark.triangle",
        )
        .font(.subheadline.weight(.medium))
        .foregroundStyle(.red)

        if let errorMessage = download?.errorMessage {
          Text(errorMessage)
            .font(.caption)
            .foregroundStyle(.red)
        }

        Button(
          AppLocalization.localized(MR.strings().publication_retry_download),
          action: onDownload,
        )
        .buttonStyle(.borderedProminent)
      }

    case .cancelled:
      VStack(alignment: .leading, spacing: 4) {
        Label(
          AppLocalization.localized(MR.strings().publication_download_cancelled),
          systemImage: "xmark.circle",
        )
        .font(.subheadline.weight(.medium))

        Button(
          AppLocalization.localized(MR.strings().publication_download_again),
          action: onDownload,
        )
        .buttonStyle(.borderedProminent)
      }

    default:
      Button(action: onDownload) {
        Label(
          AppLocalization.localized(MR.strings().publication_download),
          systemImage: "arrow.down.circle",
        )
      }
      .buttonStyle(.borderedProminent)
    }
  }

  private var coverPlaceholder: some View {
    RoundedRectangle(cornerRadius: 4)
      .fill(.quaternary)
      .overlay {
        Image(systemName: "book.closed")
          .font(.title)
          .foregroundStyle(.secondary)
      }
  }
}

#Preview {
  CatalogPublicationCard(
    publication: CatalogPublication(
      href: nil,
      identifier: nil,
      title: "The Amazing Adventures",
      subtitle: "Volume One",
      description: "An exciting collection of comic book adventures.",
      authors: [CatalogContributor(name: "A. Author", roles: [], position: nil)],
      creators: [],
      artists: [],
      publishers: [],
      series: [],
      published: "2026",
      coverUrl: nil,
      subjects: [],
      acquisitionLinks: [],
    ),
    download: nil,
    onLoadCover: { _ in nil },
    onDownload: {},
  )
  .padding()
}
