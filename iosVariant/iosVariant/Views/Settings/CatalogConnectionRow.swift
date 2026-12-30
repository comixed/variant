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

struct CatalogConnectionRow: View {
  let connection: CatalogConnection

  var body: some View {
    VStack(alignment: .leading, spacing: 5) {
      HStack {
        Text(connection.configuration.name)
          .font(.headline)

        Spacer()

        if connection.credentials != nil {
          Label(
            Utils.shared.localizedString(
              stringRes: MR.strings().connection_credentials,
            ),
            systemImage: "lock.fill",
          )
          .font(.caption)
          .foregroundStyle(.secondary)
        }
      }

      Text(connection.configuration.rootUrl)
        .font(.subheadline)
        .foregroundStyle(.secondary)
        .lineLimit(2)
        .textSelection(.enabled)
    }
    .padding(.vertical, 5)
    .contentShape(Rectangle())
  }
}

#Preview("Catalog Connection") {
  CatalogConnectionRow(
    connection: CatalogConnection(
      configuration: CatalogConfiguration(
        id: "preview-catalog",
        name: "Sample Catalog",
        rootUrl: "https://catalog.example.com/opds",
      ),
      credentials: CatalogCredentials(username: "reader", password: "password"),
    ),
  )
}
