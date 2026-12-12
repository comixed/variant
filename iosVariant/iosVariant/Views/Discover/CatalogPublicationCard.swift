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
 * along with this program. If not, see <http://www.gnu.org/licenses\>
 */

import SwiftUI
import shared

struct CatalogPublicationCard: View {
  let publication: CatalogPublication
  let onLoadCover: (String) async -> UIImage?

  @State private var coverImage: UIImage?

  private var contributors: [String] {
    var names = Set<String>()
    return (publication.authors + publication.creators + publication.artists)
      .map(\.name)
      .filter { names.insert($0).inserted }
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
      .accessibilityLabel("Cover of \(publication.title ?? "publication")")

      VStack(alignment: .leading, spacing: 4) {
        Text(publication.title ?? "Untitled publication")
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
      acquisitionLinks: []
    ),
    onLoadCover: { _ in nil }
  )
  .padding()
}
