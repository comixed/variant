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

struct ComicMetadataView: View {
  let comic: ComicBook

  @Environment(\.dismiss) private var dismiss
  @State private var selectedTab = 0

  private var metadata: ComicBookMetadata {
    comic.metadata
  }

  var body: some View {
    NavigationStack {
      VStack(spacing: 0) {
        Picker("Metadata section", selection: $selectedTab) {
          Text(
            AppLocalization.localized(
              MR.strings().comic_metadata_publication,
            ),
          )
          .tag(0)

          Text(
            AppLocalization.localized(
              MR.strings().comic_metadata_story,
            ),
          )
          .tag(1)

          Text(
            AppLocalization.localized(
              MR.strings().comic_metadata_credits,
            ),
          )
          .tag(2)
        }
        .pickerStyle(.segmented)
        .padding()

        TabView(selection: $selectedTab) {
          PublicationMetadataView(comic: comic)
            .tag(0)

          StoryMetadataView(metadata: metadata)
            .tag(1)

          CreditsMetadataView(credits: metadata.credits)
            .tag(2)
        }
        .tabViewStyle(.page(indexDisplayMode: .never))
      }
      .navigationTitle(metadata.title.isEmpty ? comic.filename : metadata.title)
      .navigationBarTitleDisplayMode(.inline)
      .toolbar {
        ToolbarItem(placement: .topBarTrailing) {
          Button(
            AppLocalization.localized(
              MR.strings().comic_metadata_close,
            ),
          ) {
            dismiss()
          }
        }
      }
    }
    .presentationDetents([.medium, .large])
    .presentationDragIndicator(.visible)
  }
}
