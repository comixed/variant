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

struct MetadataField: View {
  let label: StringResource
  let value: String
  let unavailable: String

  var body: some View {
    VStack(alignment: .leading, spacing: 4) {
      Text(AppLocalization.localized(label))
        .font(.caption)
        .foregroundStyle(.secondary)

      Text(value.isEmpty ? unavailable : value)
        .frame(maxWidth: .infinity, alignment: .leading)
        .fixedSize(horizontal: false, vertical: true)
        .textSelection(.enabled)
    }
  }
}

struct MetadataListField: View {
  let label: StringResource
  let values: [String]

  var body: some View {
    if !values.isEmpty {
      VStack(alignment: .leading, spacing: 4) {
        Text(AppLocalization.localized(label))
          .font(.caption)
          .foregroundStyle(.secondary)

        Text(values.joined(separator: ", "))
          .frame(maxWidth: .infinity, alignment: .leading)
          .fixedSize(horizontal: false, vertical: true)
          .textSelection(.enabled)
      }
    }
  }
}
