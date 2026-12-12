/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License
 * as published by the Free Software Foundation, either version 3 of the License,
 * or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

import KMPObservableViewModelSwiftUI
import SwiftUI
import shared

struct DiscoverView: View {
  @StateViewModel private var settingsViewModel: CatalogSettingsViewModel =
    Koin.instance.get()
  @StateViewModel private var browsingViewModel: CatalogBrowsingViewModel =
    Koin.instance.get()

  @State private var selectedCatalogID: String?

  private var connections: [CatalogConnection] {
    settingsViewModel.state.connections
  }

  private var selectedConnection: CatalogConnection? {
    connections.first {
      $0.configuration.id == selectedCatalogID
    }
  }

  var body: some View {
    DiscoverContent(
      connections: connections,
      selectedConnection: selectedConnection,
      state: browsingViewModel.state,
      onCatalogSelected: selectCatalog,
      onLinkSelected: browsingViewModel.followLink,
      onRefresh: browsingViewModel.refresh,
      onBack: browsingViewModel.goBack,
      onLoadCover: loadCover
    )
    .onAppear(perform: selectInitialCatalog)
    .onChange(of: connections.map { $0.configuration.id }) { _, _ in
      selectInitialCatalog()
    }
    .onDisappear {
      browsingViewModel.reset()
    }
  }

  private func loadCover(_ imageUrl: String) async -> UIImage? {
    do {
      guard let bytes = try await browsingViewModel.loadCover(imageUrl: imageUrl) else {
        return nil
      }
      return bytes.toUIImage()
    } catch {
      return nil
    }
  }

  private func selectInitialCatalog() {
    guard !connections.isEmpty else {
      selectedCatalogID = nil
      browsingViewModel.reset()
      return
    }

    guard selectedConnection == nil, let connection = connections.first else {
      return
    }

    selectCatalog(connection)
  }

  private func selectCatalog(_ connection: CatalogConnection) {
    selectedCatalogID = connection.configuration.id
    browsingViewModel.loadCatalog(connection: connection)
  }
}
