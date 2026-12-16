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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.storage_change_folder
import org.comixedproject.variant.resources.storage_choose_folder
import org.comixedproject.variant.resources.storage_choose_folder_description
import org.comixedproject.variant.resources.storage_description
import org.comixedproject.variant.resources.storage_title

@Composable
fun CatalogStorageSection(
  location: String?,
  onChooseStorage: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val title = stringResource(MR.strings.storage_title)
  val description =
    stringResource(
      if (location == null) MR.strings.storage_choose_folder_description
      else MR.strings.storage_description
    )
  val buttonLabel =
    stringResource(
      if (location == null) MR.strings.storage_choose_folder else MR.strings.storage_change_folder
    )

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(title, style = MaterialTheme.typography.headlineSmall)
    Text(location ?: description, style = MaterialTheme.typography.bodyMedium)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
      Button(onClick = onChooseStorage) { Text(buttonLabel) }
    }
  }
}

@Composable
@Preview(showBackground = true)
fun CatalogStorageSectionPreview() {
  VariantTheme { CatalogStorageSection(location = "Variant", onChooseStorage = {}) }
}
