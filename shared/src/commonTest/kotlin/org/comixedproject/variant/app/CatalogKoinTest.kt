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

import com.russhwolf.settings.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import org.comixedproject.variant.catalog.CatalogConnectionService
import org.comixedproject.variant.catalog.CatalogCredentialStore
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.comixedproject.variant.test.InMemoryCatalogCredentialStore
import org.comixedproject.variant.test.InMemorySettings
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class CatalogKoinTest {
  @Test
  fun `repositories module provides catalog connection service`() {
    val testPlatformModule = module {
      single<Settings> { InMemorySettings() }
      single<CatalogCredentialStore> { InMemoryCatalogCredentialStore() }
    }

    val application = koinApplication { modules(Modules.repositories, testPlatformModule) }

    try {
      val service = application.koin.get<CatalogConnectionService>()
      val configuration =
        CatalogConfiguration(
          id = "catalog-1",
          name = "ComiXed",
          rootUrl = "https://comixed.example.com/opds",
        )
      val credentials = CatalogCredentials("reader", "secret")

      service.save(configuration, credentials)

      assertEquals(listOf(CatalogConnection(configuration, credentials)), service.getAll())
    } finally {
      application.close()
    }
  }
}
