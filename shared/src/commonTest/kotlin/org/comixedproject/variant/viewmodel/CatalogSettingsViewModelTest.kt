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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.comixedproject.variant.catalog.CatalogConfigurationRepository
import org.comixedproject.variant.catalog.CatalogConnectionService
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.comixedproject.variant.test.InMemoryCatalogCredentialStore
import org.comixedproject.variant.test.InMemorySettings

class CatalogSettingsViewModelTest {
  private val settings = InMemorySettings()
  private val credentialStore = InMemoryCatalogCredentialStore()
  private val connectionService =
    CatalogConnectionService(CatalogConfigurationRepository(settings), credentialStore)
  private val viewModel = CatalogSettingsViewModel(connectionService)

  @Test
  fun `initial state contains configured connections`() {
    val configuration = createConfiguration()
    val credentials = CatalogCredentials("reader", "secret")
    connectionService.save(configuration, credentials)

    val initializedViewModel = CatalogSettingsViewModel(connectionService)

    assertEquals(
      listOf(CatalogConnection(configuration, credentials)),
      initializedViewModel.state.value.connections,
    )
  }

  @Test
  fun `saveConfiguration adds a connection`() {
    val configuration = createConfiguration()

    viewModel.saveConfiguration(configuration)

    assertEquals(listOf(CatalogConnection(configuration)), viewModel.state.value.connections)
  }

  @Test
  fun `saveConfiguration updates configuration and preserves credentials`() {
    val original = createConfiguration()
    val credentials = CatalogCredentials("reader", "secret")
    connectionService.save(original, credentials)

    val updated =
      original.copy(name = "Updated Catalog", rootUrl = "https://updated.example.com/opds")

    viewModel.saveConfiguration(updated)

    assertEquals(listOf(CatalogConnection(updated, credentials)), viewModel.state.value.connections)
  }

  @Test
  fun `saveCredentials adds credentials to a connection`() {
    val configuration = createConfiguration()
    viewModel.saveConfiguration(configuration)

    val credentials = CatalogCredentials("reader", "secret")
    viewModel.saveCredentials(configuration.id, credentials)

    assertEquals(
      listOf(CatalogConnection(configuration, credentials)),
      viewModel.state.value.connections,
    )
  }

  @Test
  fun `saveCredentials removes credentials from a connection`() {
    val configuration = createConfiguration()
    val credentials = CatalogCredentials("reader", "secret")
    connectionService.save(configuration, credentials)

    viewModel.saveCredentials(configuration.id, null)

    assertEquals(listOf(CatalogConnection(configuration)), viewModel.state.value.connections)
    assertNull(credentialStore.get(configuration.id))
  }

  @Test
  fun `removeConnection removes configuration and credentials`() {
    val configuration = createConfiguration()
    connectionService.save(configuration, CatalogCredentials("reader", "secret"))

    viewModel.removeConnection(configuration.id)

    assertEquals(emptyList(), viewModel.state.value.connections)
    assertNull(credentialStore.get(configuration.id))
  }

  @Test
  fun `refresh reloads configured connections`() {
    val configuration = createConfiguration()

    connectionService.saveConfiguration(configuration)
    viewModel.refresh()

    assertEquals(listOf(CatalogConnection(configuration)), viewModel.state.value.connections)
  }

  private fun createConfiguration() =
    CatalogConfiguration(
      id = "catalog-1",
      name = "Test Catalog",
      rootUrl = "https://catalog.example.com/opds",
    )
}
