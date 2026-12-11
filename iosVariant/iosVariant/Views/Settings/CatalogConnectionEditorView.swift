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

struct CatalogConnectionEditorView: View {
  @Environment(\.dismiss) private var dismiss

  let connection: CatalogConnection?
  let onSave:
    (
      CatalogConfiguration,
      CatalogCredentials?
    ) -> Void
  let onRemoveCredentials: (String) -> Void

  @State private var name: String
  @State private var rootUrl: String
  @State private var username: String
  @State private var password = ""
  @State private var errorMessage: String?

  @State private var credentialsRemoved = false

  private var existingCredentials: CatalogCredentials? {
    credentialsRemoved ? nil : connection?.credentials
  }

  init(
    connection: CatalogConnection?,
    onSave:
      @escaping (
        CatalogConfiguration,
        CatalogCredentials?
      ) -> Void,
    onRemoveCredentials: @escaping (String) -> Void
  ) {
    self.connection = connection
    self.onSave = onSave
    self.onRemoveCredentials = onRemoveCredentials
    _name = State(initialValue: connection?.configuration.name ?? "")
    _rootUrl = State(initialValue: connection?.configuration.rootUrl ?? "")
    _username = State(initialValue: connection?.credentials?.username ?? "")
  }

  var body: some View {
    Form {
      Section("Catalog") {
        TextField("Name", text: $name)
          .textInputAutocapitalization(.words)

        TextField("Root URL", text: $rootUrl)
          .keyboardType(.URL)
          .textInputAutocapitalization(.never)
          .autocorrectionDisabled()
      }

      Section {
        TextField("Username", text: $username)
          .textInputAutocapitalization(.never)
          .autocorrectionDisabled()

        SecureField(
          existingCredentials == nil
            ? "Password"
            : "New password (leave blank to keep current)",
          text: $password
        )

        if existingCredentials != nil {
          Button("Remove Saved Credentials", role: .destructive) {
            guard let id = connection?.configuration.id else { return }
            onRemoveCredentials(id)
            credentialsRemoved = true
            username = ""
            password = ""
          }
        }
      } header: {
        Text("Optional Credentials")
      } footer: {
        Text(
          "Leave both fields blank for an unauthenticated catalog. Existing passwords are never displayed."
        )
      }

      if let errorMessage {
        Section {
          Text(errorMessage)
            .foregroundStyle(.red)
        }
      }
    }
    .navigationTitle(connection == nil ? "Add Catalog" : "Edit Catalog")
    .navigationBarTitleDisplayMode(.inline)
    .toolbar {
      ToolbarItem(placement: .cancellationAction) {
        Button("Cancel") { dismiss() }
      }

      ToolbarItem(placement: .confirmationAction) {
        Button("Save", action: save)
          .disabled(
            name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
              || rootUrl.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
          )
      }
    }
  }

  private func save() {
    let cleanName = name.trimmingCharacters(in: .whitespacesAndNewlines)
    let cleanUrl = rootUrl.trimmingCharacters(in: .whitespacesAndNewlines)
    let cleanUsername = username.trimmingCharacters(in: .whitespacesAndNewlines)

    guard !cleanName.isEmpty, !cleanUrl.isEmpty else {
      errorMessage = "A catalog name and root URL are required."
      return
    }

    let newCredentials: CatalogCredentials?

    if password.isEmpty {
      if let existingCredentials,
        cleanUsername != existingCredentials.username
      {
        errorMessage = "Enter a new password when changing the username."
        return
      }

      if existingCredentials != nil && cleanUsername.isEmpty {
        errorMessage = "Use Remove Saved Credentials to clear the credentials."
        return
      }

      newCredentials = nil
    } else {
      guard !cleanUsername.isEmpty else {
        errorMessage = "A username is required when entering a password."
        return
      }

      newCredentials = CatalogCredentials(
        username: cleanUsername,
        password: password
      )
    }

    let configuration = CatalogConfiguration(
      id: connection?.configuration.id ?? UUID().uuidString,
      name: cleanName,
      rootUrl: cleanUrl
    )

    onSave(configuration, newCredentials)
    dismiss()
  }
}

#Preview("Edit Catalog") {
  CatalogConnectionEditorView(
    connection: CatalogConnection(
      configuration: CatalogConfiguration(
        id: "preview-catalog",
        name: "Sample Catalog",
        rootUrl: "https://catalog.example.com/opds"
      ),
      credentials: CatalogCredentials(username: "reader", password: "password")
    ),
    onSave: { _, _ in },
    onRemoveCredentials: { _ in }
  )
}
