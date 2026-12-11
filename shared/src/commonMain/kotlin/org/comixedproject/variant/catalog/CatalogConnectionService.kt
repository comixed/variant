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

import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials

class CatalogConnectionService(
  private val configurationRepository: CatalogConfigurationRepository,
  private val credentialStore: CatalogCredentialStore,
) {
  fun getAll(): List<CatalogConnection> = configurationRepository.getAll().map(::toConnection)

  fun findById(id: String): CatalogConnection? =
    configurationRepository.findById(id)?.let(::toConnection)

  fun save(configuration: CatalogConfiguration, credentials: CatalogCredentials? = null) {
    configurationRepository.save(configuration)

    if (credentials == null) {
      credentialStore.remove(configuration.id)
    } else {
      credentialStore.save(configuration.id, credentials)
    }
  }

  fun saveConfiguration(configuration: CatalogConfiguration) {
    configurationRepository.save(configuration)
  }

  fun saveCredentials(id: String, credentials: CatalogCredentials?) {
    if (credentials == null) {
      credentialStore.remove(id)
    } else {
      credentialStore.save(id, credentials)
    }
  }

  fun remove(id: String) {
    configurationRepository.remove(id)
    credentialStore.remove(id)
  }

  private fun toConnection(configuration: CatalogConfiguration): CatalogConnection =
    CatalogConnection(
      configuration = configuration,
      credentials = credentialStore.get(configuration.id),
    )
}
