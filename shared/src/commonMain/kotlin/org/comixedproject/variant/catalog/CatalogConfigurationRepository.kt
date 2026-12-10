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

import com.russhwolf.settings.Settings
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.comixedproject.variant.model.catalog.CatalogConfiguration

class CatalogConfigurationRepository(
  private val settings: Settings,
  private val json: Json = Json,
) {
  fun getAll(): List<CatalogConfiguration> {
    val stored = settings.getStringOrNull(CONFIGURATIONS_KEY) ?: return emptyList()
    return json.decodeFromString(ListSerializer(CatalogConfiguration.serializer()), stored)
  }

  fun findById(id: String): CatalogConfiguration? = getAll().firstOrNull { it.id == id }

  fun save(configuration: CatalogConfiguration) {
    val configurations = getAll().toMutableList()
    val existingIndex = configurations.indexOfFirst { it.id == configuration.id }

    if (existingIndex >= 0) {
      configurations[existingIndex] = configuration
    } else {
      configurations.add(configuration)
    }

    persist(configurations)
  }

  fun remove(id: String) {
    val configurations = getAll().filterNot { it.id == id }
    persist(configurations)
  }

  private fun persist(configurations: List<CatalogConfiguration>) {
    settings.putString(
      CONFIGURATIONS_KEY,
      json.encodeToString(ListSerializer(CatalogConfiguration.serializer()), configurations),
    )
  }

  private companion object {
    const val CONFIGURATIONS_KEY = "catalog.configurations"
  }
}
