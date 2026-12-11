/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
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
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials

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
        if (connection.credentials != null) "Credentials configured" else "No credentials",
        style = MaterialTheme.typography.bodySmall,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onEdit) { Text("Edit") }
        TextButton(onClick = onRemove) { Text("Remove") }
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
