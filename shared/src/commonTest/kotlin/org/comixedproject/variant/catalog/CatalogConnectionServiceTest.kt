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

package org.comixedproject.variant.catalog

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.comixedproject.variant.test.InMemoryCatalogCredentialStore
import org.comixedproject.variant.test.InMemorySettings

class CatalogConnectionServiceTest {
  private val settings = InMemorySettings()
  private val configurationRepository = CatalogConfigurationRepository(settings)
  private val credentialStore = InMemoryCatalogCredentialStore()
  private val service = CatalogConnectionService(configurationRepository, credentialStore)

  @Test
  fun `getAll returns configured connections with credentials`() {
    val configuration =
      CatalogConfiguration(
        id = "catalog-1",
        name = "ComiXed",
        rootUrl = "https://comixed.example.com/opds",
      )
    val credentials = CatalogCredentials("reader", "secret")
    service.save(configuration, credentials)

    assertEquals(listOf(CatalogConnection(configuration, credentials)), service.getAll())
  }

  @Test
  fun `getAll returns connections without credentials`() {
    val configuration =
      CatalogConfiguration(
        id = "catalog-1",
        name = "Public Catalog",
        rootUrl = "https://catalog.example.com/opds",
      )
    service.save(configuration)

    assertEquals(listOf(CatalogConnection(configuration)), service.getAll())
  }

  @Test
  fun `findById returns matching connection`() {
    val configuration =
      CatalogConfiguration(
        id = "catalog-1",
        name = "ComiXed",
        rootUrl = "https://comixed.example.com/opds",
      )
    val credentials = CatalogCredentials("reader", "secret")
    service.save(configuration, credentials)

    assertEquals(CatalogConnection(configuration, credentials), service.findById("catalog-1"))
  }

  @Test
  fun `findById returns null for unknown configuration`() {
    assertNull(service.findById("missing"))
  }

  @Test
  fun `save updates configuration and credentials`() {
    val original =
      CatalogConfiguration(
        id = "catalog-1",
        name = "Old Name",
        rootUrl = "https://old.example.com/opds",
      )
    service.save(original, CatalogCredentials("reader", "old-secret"))

    val updated = original.copy(name = "New Name", rootUrl = "https://new.example.com/opds")
    val updatedCredentials = CatalogCredentials("reader", "new-secret")
    service.save(updated, updatedCredentials)

    assertEquals(CatalogConnection(updated, updatedCredentials), service.findById("catalog-1"))
    assertEquals(1, service.getAll().size)
  }

  @Test
  fun `save without credentials removes previously stored credentials`() {
    val configuration =
      CatalogConfiguration(
        id = "catalog-1",
        name = "ComiXed",
        rootUrl = "https://comixed.example.com/opds",
      )
    service.save(configuration, CatalogCredentials("reader", "secret"))

    service.save(configuration)

    assertEquals(CatalogConnection(configuration), service.findById("catalog-1"))
    assertNull(credentialStore.get(configuration.id))
  }

  @Test
  fun `saveConfiguration preserves previously stored credentials`() {
    val original =
      CatalogConfiguration(
        id = "catalog-1",
        name = "Old Name",
        rootUrl = "https://old.example.com/opds",
      )
    val credentials = CatalogCredentials("reader", "secret")
    service.save(original, credentials)

    val updated = original.copy(name = "New Name")
    service.saveConfiguration(updated)

    assertEquals(CatalogConnection(updated, credentials), service.findById(original.id))
  }

  @Test
  fun `saveCredentials stores and removes credentials independently`() {
    val configuration =
      CatalogConfiguration(
        id = "catalog-1",
        name = "ComiXed",
        rootUrl = "https://comixed.example.com/opds",
      )
    service.saveConfiguration(configuration)

    val credentials = CatalogCredentials("reader", "secret")
    service.saveCredentials(configuration.id, credentials)
    assertEquals(credentials, service.findById(configuration.id)?.credentials)

    service.saveCredentials(configuration.id, null)
    assertNull(service.findById(configuration.id)?.credentials)
  }

  @Test
  fun `remove deletes configuration and credentials`() {
    val configuration =
      CatalogConfiguration(
        id = "catalog-1",
        name = "ComiXed",
        rootUrl = "https://comixed.example.com/opds",
      )
    service.save(configuration, CatalogCredentials("reader", "secret"))

    service.remove(configuration.id)

    assertNull(service.findById(configuration.id))
    assertNull(credentialStore.get(configuration.id))
    assertEquals(emptyList(), service.getAll())
  }
}
