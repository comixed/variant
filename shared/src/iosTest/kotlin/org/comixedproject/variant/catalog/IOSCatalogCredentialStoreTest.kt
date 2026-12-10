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

package org.comixedproject.variant.catalog

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid
import org.comixedproject.variant.model.catalog.CatalogCredentials

class IOSCatalogCredentialStoreTest {
  private val store = IOSCatalogCredentialStore()

  private fun newConfigurationId() = "ios-test-${Uuid.random()}"

  @Test
  fun `get returns null when credentials do not exist`() {
    assertNull(store.get(newConfigurationId()))
  }

  @Test
  fun `save stores credentials for a configuration`() {
    val configurationId = newConfigurationId()
    val credentials = CatalogCredentials("reader", "secret")

    try {
      store.save(configurationId, credentials)

      assertEquals(credentials, store.get(configurationId))
    } finally {
      store.remove(configurationId)
    }
  }

  @Test
  fun `save replaces existing credentials`() {
    val configurationId = newConfigurationId()
    val original = CatalogCredentials("reader", "old-secret")
    val updated = CatalogCredentials("reader", "new-secret")

    try {
      store.save(configurationId, original)
      store.save(configurationId, updated)

      assertEquals(updated, store.get(configurationId))
    } finally {
      store.remove(configurationId)
    }
  }

  @Test
  fun `remove deletes credentials for only the specified configuration`() {
    val firstId = newConfigurationId()
    val secondId = newConfigurationId()
    val first = CatalogCredentials("reader1", "secret1")
    val second = CatalogCredentials("reader2", "secret2")

    try {
      store.save(firstId, first)
      store.save(secondId, second)

      store.remove(firstId)

      assertNull(store.get(firstId))
      assertEquals(second, store.get(secondId))
    } finally {
      store.remove(firstId)
      store.remove(secondId)
    }
  }

  @Test
  fun `remove succeeds when credentials do not exist`() {
    store.remove(newConfigurationId())
  }
}
