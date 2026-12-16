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

package org.comixedproject.variant.android.view.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.action_cancel
import org.comixedproject.variant.resources.action_remove
import org.comixedproject.variant.resources.settings_add_catalog
import org.comixedproject.variant.resources.settings_catalog_connections
import org.comixedproject.variant.resources.settings_catalog_connections_description
import org.comixedproject.variant.resources.settings_no_catalogs
import org.comixedproject.variant.resources.settings_remove_catalog_message
import org.comixedproject.variant.resources.settings_remove_catalog_title

@Composable
fun CatalogSettingsContent(
  connections: List<CatalogConnection>,
  onSaveConfiguration: (CatalogConfiguration) -> Unit,
  onSaveCredentials: (String, CatalogCredentials?) -> Unit,
  onRemoveConnection: (String) -> Unit,
  storageLocation: String?,
  onChooseStorage: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var editingConnection by remember { mutableStateOf<CatalogConnection?>(null) }
  var addingConnection by rememberSaveable { mutableStateOf(false) }
  var removingConnection by remember { mutableStateOf<CatalogConnection?>(null) }

  val catalogConnectionsTitle = stringResource(MR.strings.settings_catalog_connections)
  val description = stringResource(MR.strings.settings_catalog_connections_description)
  val addLabel = stringResource(MR.strings.settings_add_catalog)
  val noCatalogsMessage = stringResource(MR.strings.settings_no_catalogs)
  val removeTitle = stringResource(MR.strings.settings_remove_catalog_title)
  val removeLabel = stringResource(MR.strings.action_remove)
  val cancelLabel = stringResource(MR.strings.action_cancel)

  LazyColumn(
    modifier = modifier.fillMaxSize().padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
          Text(catalogConnectionsTitle, style = MaterialTheme.typography.headlineSmall)
          Text(description, style = MaterialTheme.typography.bodyMedium)
        }
        Button(onClick = { addingConnection = true }) { Text(addLabel) }
      }
    }

    if (connections.isEmpty()) {
      item { Text(noCatalogsMessage, style = MaterialTheme.typography.bodyLarge) }
    } else {
      items(connections, key = { it.configuration.id }) { connection ->
        CatalogConnectionCard(
          connection = connection,
          onEdit = { editingConnection = connection },
          onRemove = { removingConnection = connection },
        )
      }
    }

    item { CatalogStorageSection(location = storageLocation, onChooseStorage = onChooseStorage) }
  }

  if (addingConnection) {
    CatalogConnectionEditor(
      onDismiss = { addingConnection = false },
      onSave = { configuration, credentials ->
        onSaveConfiguration(configuration)
        if (credentials != null) {
          onSaveCredentials(configuration.id, credentials)
        }
        addingConnection = false
      },
    )
  }

  editingConnection?.let { connection ->
    CatalogConnectionEditor(
      connection = connection,
      onDismiss = { editingConnection = null },
      onSave = { configuration, credentials ->
        onSaveConfiguration(configuration)
        if (credentials != null) {
          onSaveCredentials(configuration.id, credentials)
        }
        editingConnection = null
      },
      onRemoveCredentials = {
        onSaveCredentials(connection.configuration.id, null)
        editingConnection = null
      },
    )
  }

  removingConnection?.let { connection ->
    AlertDialog(
      onDismissRequest = { removingConnection = null },
      title = { Text(removeTitle) },
      text = {
        Text(
          stringResource(MR.strings.settings_remove_catalog_message, connection.configuration.name)
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onRemoveConnection(connection.configuration.id)
            removingConnection = null
          }
        ) {
          Text(removeLabel)
        }
      },
      dismissButton = { TextButton(onClick = { removingConnection = null }) { Text(cancelLabel) } },
    )
  }
}

@Composable
@Preview
fun CatalogSettingsContentPreview() {
  VariantTheme {
    CatalogSettingsContent(
      connections =
        listOf(
          CatalogConnection(
            configuration =
              CatalogConfiguration(
                id = "preview",
                name = "ComiXed",
                rootUrl = "https://comixed.example.com/opds",
              ),
            credentials = CatalogCredentials("reader", "password"),
          )
        ),
      onSaveConfiguration = {},
      onSaveCredentials = { _, _ -> },
      onRemoveConnection = {},
      storageLocation = "Variant",
      onChooseStorage = {},
    )
  }
}
