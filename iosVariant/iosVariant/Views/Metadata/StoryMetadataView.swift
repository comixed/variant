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

struct StoryMetadataView: View {
  let metadata: ComicBookMetadata

  private var unavailable: String {
    AppLocalization.localized(
      MR.strings().comic_metadata_unavailable,
    )
  }

  var body: some View {
    ScrollView {
      VStack(alignment: .leading, spacing: 16) {
        MetadataField(
          label: MR.strings().comic_metadata_title,
          value: metadata.title,
          unavailable: unavailable,
        )

        MetadataField(
          label: MR.strings().comic_metadata_description,
          value: metadata.summary,
          unavailable: unavailable,
        )

        MetadataListField(
          label: MR.strings().comic_metadata_characters,
          values: metadata.characters,
        )

        MetadataListField(
          label: MR.strings().comic_metadata_teams,
          values: metadata.teams,
        )

        MetadataListField(
          label: MR.strings().comic_metadata_locations,
          values: metadata.locations,
        )

        MetadataListField(
          label: MR.strings().comic_metadata_stories,
          values: metadata.stories,
        )
      }
      .padding()
    }
  }
}
