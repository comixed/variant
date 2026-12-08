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

package org.comixedproject.variant.app

import io.ktor.client.HttpClient
import kotlin.test.Test
import kotlin.test.assertNotNull
import org.comixedproject.variant.catalog.CatalogRepository
import org.comixedproject.variant.database.CatalogCacheEntry
import org.comixedproject.variant.database.CatalogResponseStore
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class CatalogKoinTest {
  @Test
  fun `platform module provides catalog repository dependencies`() {
    val testCacheModule = module { single<CatalogResponseStore> { TestCatalogResponseStore() } }

    val application = koinApplication {
      modules(Modules.repositories, platformModule, testCacheModule)
    }

    val httpClient = application.koin.get<HttpClient>()

    try {
      val repository = application.koin.get<CatalogRepository>()

      assertNotNull(repository)
    } finally {
      httpClient.close()
      application.close()
    }
  }

  private class TestCatalogResponseStore : CatalogResponseStore {
    override fun find(url: String): CatalogCacheEntry? = null

    override fun save(entry: CatalogCacheEntry) {}

    override fun delete(url: String) {}

    override fun clear() {}
  }
}
