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

struct CatalogConnectionEditorView: View {
  @Environment(\.dismiss) private var dismiss

  let connection: CatalogConnection?
  let onSave:
    (
      CatalogConfiguration,
      CatalogCredentials?,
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
        CatalogCredentials?,
      ) -> Void,
    onRemoveCredentials: @escaping (String) -> Void,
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
      Section(
        AppLocalization.localized(MR.strings().discover_catalog_label),
      ) {
        TextField(
          AppLocalization.localized(MR.strings().connection_name),
          text: $name,
        )
        .textInputAutocapitalization(.words)

        TextField(
          AppLocalization.localized(MR.strings().connection_root_url),
          text: $rootUrl,
        )
        .keyboardType(.URL)
        .textInputAutocapitalization(.never)
        .autocorrectionDisabled()
      }

      Section {
        TextField(
          AppLocalization.localized(MR.strings().connection_username),
          text: $username,
        )
        .textInputAutocapitalization(.never)
        .autocorrectionDisabled()

        SecureField(
          existingCredentials == nil
            ? AppLocalization.localized(MR.strings().connection_password)
            : AppLocalization.localized(
              MR.strings().connection_new_password_keep_current,
            ),
          text: $password,
        )

        if existingCredentials != nil {
          Button(
            AppLocalization.localized(
              MR.strings().connection_remove_saved_credentials,
            ),
            role: .destructive,
          ) {
            guard let id = connection?.configuration.id else { return }
            onRemoveCredentials(id)
            credentialsRemoved = true
            username = ""
            password = ""
          }
        }
      } header: {
        Text(
          AppLocalization.localized(
            MR.strings().connection_optional_credentials,
          ),
        )
      } footer: {
        Text(
          AppLocalization.localized(
            MR.strings().connection_credentials_footer,
          ),
        )
      }

      if let errorMessage {
        Section {
          Text(errorMessage)
            .foregroundStyle(.red)
        }
      }
    }
    .navigationTitle(
      AppLocalization.localized(
        connection == nil
          ? MR.strings().settings_add_catalog
          : MR.strings().settings_edit_catalog,
      ),
    )
    .navigationBarTitleDisplayMode(.inline)
    .toolbar {
      ToolbarItem(placement: .cancellationAction) {
        Button(
          AppLocalization.localized(MR.strings().connection_cancel),
        ) {
          dismiss()
        }
      }

      ToolbarItem(placement: .confirmationAction) {
        Button(
          AppLocalization.localized(MR.strings().connection_save),
          action: save,
        )
        .disabled(
          name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
            || rootUrl.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
        )
      }
    }
  }

  private func save() {
    let cleanName = name.trimmingCharacters(in: .whitespacesAndNewlines)
    let cleanUrl = rootUrl.trimmingCharacters(in: .whitespacesAndNewlines)
    let cleanUsername = username.trimmingCharacters(in: .whitespacesAndNewlines)

    guard !cleanName.isEmpty, !cleanUrl.isEmpty else {
      errorMessage = AppLocalization.localized(
        MR.strings().connection_required_fields_error,
      )
      return
    }

    let newCredentials: CatalogCredentials?

    if password.isEmpty {
      if let existingCredentials,
        cleanUsername != existingCredentials.username
      {
        errorMessage = AppLocalization.localized(
          MR.strings().connection_username_change_password_error,
        )
        return
      }

      if existingCredentials != nil, cleanUsername.isEmpty {
        errorMessage = AppLocalization.localized(
          MR.strings().connection_remove_credentials_error,
        )
        return
      }

      newCredentials = nil
    } else {
      guard !cleanUsername.isEmpty else {
        errorMessage = AppLocalization.localized(
          MR.strings().connection_password_username_error,
        )
        return
      }

      newCredentials = CatalogCredentials(
        username: cleanUsername,
        password: password,
      )
    }

    let configuration = CatalogConfiguration(
      id: connection?.configuration.id ?? UUID().uuidString,
      name: cleanName,
      rootUrl: cleanUrl,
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
        rootUrl: "https://catalog.example.com/opds",
      ),
      credentials: CatalogCredentials(username: "reader", password: "password"),
    ),
    onSave: { _, _ in },
    onRemoveCredentials: { _ in },
  )
}
