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

struct CatalogSettingsContent: View {
  let connections: [CatalogConnection]
  let onSave: (CatalogConfiguration, CatalogCredentials?) -> Void
  let onRemoveCredentials: (String) -> Void
  let onRemoveConnection: (String) -> Void

  @State private var editingConnection: CatalogConnection?
  @State private var isAddingConnection = false
  @State private var connectionToRemove: CatalogConnection?
  @State private var isConfirmingRemoval = false

  var body: some View {
    List {
      CatalogStorageSection()

      Section {
        if connections.isEmpty {
          VStack(spacing: 12) {
            Image(systemName: "books.vertical")
              .font(.largeTitle)
              .foregroundStyle(.secondary)
            Text(AppLocalization.localized(MR.strings().settings_no_catalogs))
              .font(.headline)
            Text(AppLocalization.localized(MR.strings().settings_add_catalog_description))
              .foregroundStyle(.secondary)
          }
          .frame(maxWidth: .infinity)
          .padding(.vertical, 32)
        } else {
          ForEach(connections, id: \.configuration.id) { connection in
            Button {
              editingConnection = connection
            } label: {
              CatalogConnectionRow(connection: connection)
            }
            .buttonStyle(.plain)
            .swipeActions {
              Button(role: .destructive) {
                connectionToRemove = connection
                isConfirmingRemoval = true
              } label: {
                Label(
                  AppLocalization.localized(MR.strings().action_remove),
                  systemImage: "trash",
                )
              }
            }
          }
        }
      } header: {
        Text(AppLocalization.localized(MR.strings().settings_opds_catalogs))
      } footer: {
        Text(AppLocalization.localized(MR.strings().settings_catalog_credentials_notice))
      }
    }
    .navigationTitle(AppLocalization.localized(MR.strings().settings_catalog_connections))
    .navigationSubtitle(
      AppLocalization.localized(MR.strings().settings_catalog_connections_description),
    )
    .toolbar {
      ToolbarItem(placement: .primaryAction) {
        Button {
          isAddingConnection = true
        } label: {
          Label(
            AppLocalization.localized(MR.strings().settings_add_catalog),
            systemImage: "plus",
          )
        }
      }
    }
    .sheet(isPresented: $isAddingConnection) {
      NavigationStack {
        CatalogConnectionEditorView(
          connection: nil,
          onSave: onSave,
          onRemoveCredentials: onRemoveCredentials,
        )
      }
    }
    .sheet(
      isPresented: Binding(
        get: { editingConnection != nil },
        set: { if !$0 { editingConnection = nil } },
      ),
    ) {
      if let connection = editingConnection {
        NavigationStack {
          CatalogConnectionEditorView(
            connection: connection,
            onSave: onSave,
            onRemoveCredentials: onRemoveCredentials,
          )
        }
      }
    }
    .confirmationDialog(
      AppLocalization.localized(MR.strings().settings_remove_catalog_title),
      isPresented: $isConfirmingRemoval,
      titleVisibility: .visible,
    ) {
      Button(
        AppLocalization.localized(MR.strings().action_remove),
        role: .destructive,
      ) {
        if let connection = connectionToRemove {
          onRemoveConnection(connection.configuration.id)
        }
        connectionToRemove = nil
      }
      Button(
        AppLocalization.localized(MR.strings().action_cancel),
        role: .cancel,
      ) {
        connectionToRemove = nil
      }
    } message: {
      if let connection = connectionToRemove {
        Text(
          AppLocalization.localizedFormat(
            MR.strings().settings_remove_catalog_message,
            arguments: [connection.configuration.name],
          ),
        )
      }
    }
  }
}

#Preview("Empty catalogs") {
  NavigationStack {
    CatalogSettingsContent(
      connections: [],
      onSave: { _, _ in },
      onRemoveCredentials: { _ in },
      onRemoveConnection: { _ in },
    )
  }
}

#Preview("Configured catalogs") {
  NavigationStack {
    CatalogSettingsContent(
      connections: [
        CatalogConnection(
          configuration: CatalogConfiguration(
            id: "preview-catalog",
            name: "Sample Catalog",
            rootUrl: "https://catalog.example.com/opds",
          ),
          credentials: CatalogCredentials(username: "reader", password: "password"),
        )
      ],
      onSave: { _, _ in },
      onRemoveCredentials: { _ in },
      onRemoveConnection: { _ in },
    )
  }
}
