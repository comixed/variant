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
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.comixedproject.variant.test.InMemoryCatalogCredentialStore

class CatalogCredentialStoreTest {
  private val store = InMemoryCatalogCredentialStore()

  @Test
  fun `get returns null when credentials do not exist`() {
    assertNull(store.get("catalog-1"))
  }

  @Test
  fun `save stores credentials for a configuration`() {
    val credentials = CatalogCredentials("reader", "secret")

    store.save("catalog-1", credentials)

    assertEquals(credentials, store.get("catalog-1"))
  }

  @Test
  fun `save replaces existing credentials`() {
    store.save("catalog-1", CatalogCredentials("reader", "old-secret"))
    val updated = CatalogCredentials("reader", "new-secret")

    store.save("catalog-1", updated)

    assertEquals(updated, store.get("catalog-1"))
  }

  @Test
  fun `remove deletes credentials for only the specified configuration`() {
    val first = CatalogCredentials("reader1", "secret1")
    val second = CatalogCredentials("reader2", "secret2")
    store.save("catalog-1", first)
    store.save("catalog-2", second)

    store.remove("catalog-1")

    assertNull(store.get("catalog-1"))
    assertEquals(second, store.get("catalog-2"))
  }

  @Test
  fun `remove succeeds when credentials do not exist`() {
    store.remove("catalog-1")
  }
}
