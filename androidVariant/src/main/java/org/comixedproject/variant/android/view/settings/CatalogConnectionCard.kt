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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.connection_credentials_configured
import org.comixedproject.variant.resources.connection_edit
import org.comixedproject.variant.resources.connection_no_credentials
import org.comixedproject.variant.resources.connection_remove

@Composable
fun CatalogConnectionCard(connection: CatalogConnection, onEdit: () -> Unit, onRemove: () -> Unit) {
  Card(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(connection.configuration.name, style = MaterialTheme.typography.titleMedium)
      Text(connection.configuration.rootUrl, style = MaterialTheme.typography.bodyMedium)
      Text(
        stringResource(
          if (connection.credentials != null) {
            MR.strings.connection_credentials_configured
          } else {
            MR.strings.connection_no_credentials
          }
        ),
        style = MaterialTheme.typography.bodySmall,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onEdit) { Text(stringResource(MR.strings.connection_edit)) }
        TextButton(onClick = onRemove) { Text(stringResource(MR.strings.connection_remove)) }
      }
    }
  }
}

@Composable
@Preview
fun CatalogConnectionCardPreview() {
  VariantTheme {
    CatalogConnectionCard(
      connection =
        CatalogConnection(
          configuration =
            CatalogConfiguration(
              id = "preview",
              name = "ComiXed",
              rootUrl = "https://comixed.example.com/opds",
            ),
          credentials = CatalogCredentials("reader", "password"),
        ),
      onEdit = {},
      onRemove = {},
    )
  }
}
