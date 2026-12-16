/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 */

package org.comixedproject.variant.android.view.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.comixedproject.variant.android.VariantTheme

@Composable
fun CatalogStorageSection(
  location: String?,
  onChooseStorage: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text("Storage", style = MaterialTheme.typography.headlineSmall)
    Text(
      location ?: "Choose a folder where Variant will store downloaded comics.",
      style = MaterialTheme.typography.bodyMedium,
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
      Button(onClick = onChooseStorage) {
        Text(if (location == null) "Choose folder" else "Change folder")
      }
    }
  }
}

@Composable
@Preview(showBackground = true)
fun CatalogStorageSectionPreview() {
  VariantTheme { CatalogStorageSection(location = "Variant", onChooseStorage = {}) }
}
