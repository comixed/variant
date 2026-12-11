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

package org.comixedproject.variant.viewmodel

import com.rickclephas.kmp.nativecoroutines.NativeCoroutinesState
import com.rickclephas.kmp.observableviewmodel.MutableStateFlow
import com.rickclephas.kmp.observableviewmodel.ViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.comixedproject.variant.catalog.CatalogConnectionService
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials

data class CatalogSettingsState(val connections: List<CatalogConnection> = emptyList())

class CatalogSettingsViewModel(private val connectionService: CatalogConnectionService) :
  ViewModel() {

  private val _state = MutableStateFlow(viewModelScope, CatalogSettingsState())

  @NativeCoroutinesState val state: StateFlow<CatalogSettingsState> = _state.asStateFlow()

  init {
    refresh()
  }

  fun refresh() {
    _state.value = CatalogSettingsState(connections = connectionService.getAll())
  }

  fun saveConfiguration(configuration: CatalogConfiguration) {
    connectionService.saveConfiguration(configuration)
    refresh()
  }

  fun saveCredentials(id: String, credentials: CatalogCredentials?) {
    connectionService.saveCredentials(id, credentials)
    refresh()
  }

  fun removeConnection(id: String) {
    connectionService.remove(id)
    refresh()
  }
}
