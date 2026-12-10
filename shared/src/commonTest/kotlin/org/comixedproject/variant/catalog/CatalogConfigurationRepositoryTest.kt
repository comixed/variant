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
import org.comixedproject.variant.test.InMemorySettings

class CatalogConfigurationRepositoryTest {
  private val settings = InMemorySettings()
  private val repository = CatalogConfigurationRepository(settings)

  @Test
  fun `getAll returns empty list when no configurations are stored`() {
    assertEquals(emptyList(), repository.getAll())
  }

  @Test
  fun `save stores multiple configurations`() {
    val first =
      CatalogConfiguration(id = "first", name = "First", rootUrl = "https://first.example.com")
    val second =
      CatalogConfiguration(id = "second", name = "Second", rootUrl = "https://second.example.com")

    repository.save(first)
    repository.save(second)

    assertEquals(listOf(first, second), repository.getAll())
  }

  @Test
  fun `save updates existing configuration without creating a duplicate`() {
    val original =
      CatalogConfiguration(id = "catalog", name = "Original", rootUrl = "https://example.com")
    val updated = original.copy(name = "Updated", rootUrl = "https://updated.example.com")

    repository.save(original)
    repository.save(updated)

    assertEquals(listOf(updated), repository.getAll())
  }

  @Test
  fun `findById returns matching configuration`() {
    val configuration =
      CatalogConfiguration(id = "catalog", name = "Catalog", rootUrl = "https://example.com")
    repository.save(configuration)

    assertEquals(configuration, repository.findById("catalog"))
    assertNull(repository.findById("missing"))
  }

  @Test
  fun `remove deletes configuration with matching ID`() {
    val first =
      CatalogConfiguration(id = "first", name = "First", rootUrl = "https://first.example.com")
    val second =
      CatalogConfiguration(id = "second", name = "Second", rootUrl = "https://second.example.com")
    repository.save(first)
    repository.save(second)

    repository.remove("first")

    assertEquals(listOf(second), repository.getAll())
    assertNull(repository.findById("first"))
  }

  @Test
  fun `configurations remain available to a new repository using the same settings`() {
    val configuration =
      CatalogConfiguration(id = "catalog", name = "Catalog", rootUrl = "https://example.com")
    repository.save(configuration)

    val reopenedRepository = CatalogConfigurationRepository(settings)

    assertEquals(listOf(configuration), reopenedRepository.getAll())
  }
}
