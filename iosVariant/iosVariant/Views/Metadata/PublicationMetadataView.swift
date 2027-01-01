/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2027, The ComiXed Project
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

struct PublicationMetadataView: View {
  let comic: ComicBook

  private var metadata: ComicBookMetadata {
    comic.metadata
  }

  private var unavailable: String {
    AppLocalization.localized(
      MR.strings().comic_metadata_unavailable,
    )
  }

  private var publicationDate: String {
    ComicPublicationDateFormatter.format(
      year: metadata.year,
      month: metadata.month,
    ) ?? unavailable
  }

  var body: some View {
    ScrollView {
      VStack(alignment: .leading, spacing: 16) {
        MetadataField(
          label: MR.strings().comic_metadata_publisher,
          value: metadata.publisher,
          unavailable: unavailable,
        )

        MetadataField(
          label: MR.strings().comic_metadata_series,
          value: metadata.series,
          unavailable: unavailable,
        )

        MetadataField(
          label: MR.strings().comic_metadata_volume,
          value: metadata.volume,
          unavailable: unavailable,
        )

        MetadataField(
          label: MR.strings().comic_metadata_issue,
          value: metadata.issueNumber,
          unavailable: unavailable,
        )

        MetadataField(
          label: MR.strings().comic_metadata_cover_date,
          value: publicationDate,
          unavailable: unavailable,
        )

        MetadataField(
          label: MR.strings().comic_metadata_filename,
          value: comic.filename,
          unavailable: unavailable,
        )
      }
      .padding()
    }
  }
}
