/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2025, The ComiXed Project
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

struct ContentStateView: View {
  let title: String
  let message: String
  let image: String
  let action: (() -> Void)?

  var body: some View {
    VStack(spacing: 12) {
      Image(systemName: image)
        .font(.system(size: 42))
        .foregroundStyle(.secondary)

      Text(title)
        .font(.title3.weight(.semibold))

      Text(message)
        .font(.body)
        .foregroundStyle(.secondary)
        .multilineTextAlignment(.center)

      if let action {
        Button(
          Utils.shared.localizedString(
            stringRes: MR.strings().action_retry,
          ),
          action: action,
        )
        .buttonStyle(.borderedProminent)
        .padding(.top, 4)
      }
    }
    .padding(32)
    .frame(maxWidth: .infinity, maxHeight: .infinity)
  }
}

#Preview("Empty state") {
  ContentStateView(
    title: "No comics yet",
    message: "Your library is empty.",
    image: "books.vertical",
    action: nil,
  )
}

#Preview("With retry action") {
  ContentStateView(
    title: "Unable to load",
    message: "Check your connection and try again.",
    image: "exclamationmark.triangle",
    action: {},
  )
}
