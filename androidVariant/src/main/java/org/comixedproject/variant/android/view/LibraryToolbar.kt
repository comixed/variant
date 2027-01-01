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

package org.comixedproject.variant.android.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.library.LibraryGrouping
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.comic_metadata_action
import org.comixedproject.variant.resources.library_group
import org.comixedproject.variant.resources.library_group_cover_year
import org.comixedproject.variant.resources.library_group_publisher
import org.comixedproject.variant.resources.library_group_series
import org.comixedproject.variant.resources.library_group_ungrouped
import org.comixedproject.variant.resources.library_search_accessibility
import org.comixedproject.variant.resources.library_search_placeholder
import org.comixedproject.variant.resources.library_selection_cancel
import org.comixedproject.variant.resources.library_selection_count
import org.comixedproject.variant.resources.library_selection_delete
import org.comixedproject.variant.resources.library_switch_to_grid
import org.comixedproject.variant.resources.library_switch_to_list
import org.comixedproject.variant.resources.library_title

@Composable
fun LibraryToolbar(
  grouping: LibraryGrouping,
  onGroupingChange: (LibraryGrouping) -> Unit,
  gridLayout: Boolean,
  onGridLayoutChange: () -> Unit,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  selectedCount: Int? = null,
  onCancelSelection: () -> Unit = {},
  onDeleteSelected: () -> Unit = {},
  onShowMetadata: () -> Unit = {},
) {
  var groupingMenuExpanded by remember { mutableStateOf(false) }

  if (selectedCount != null) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onCancelSelection) {
        Icon(
          imageVector = Icons.Outlined.Close,
          contentDescription = stringResource(MR.strings.library_selection_cancel),
        )
      }

      Text(
        text = stringResource(MR.strings.library_selection_count, selectedCount),
        style = MaterialTheme.typography.titleLarge,
      )

      Spacer(modifier = Modifier.weight(1f))

      if (selectedCount == 1) {
        IconButton(onClick = onShowMetadata) {
          Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = stringResource(MR.strings.comic_metadata_action),
          )
        }
      }

      IconButton(onClick = onDeleteSelected) {
        Icon(
          imageVector = Icons.Outlined.Delete,
          contentDescription = stringResource(MR.strings.library_selection_delete),
        )
      }
    }
  } else {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = stringResource(MR.strings.library_title),
        style = MaterialTheme.typography.headlineMedium,
      )
      Spacer(modifier = Modifier.weight(1f))
      IconButton(onClick = onGridLayoutChange) {
        Icon(
          imageVector = if (gridLayout) Icons.Outlined.ViewList else Icons.Outlined.GridView,
          contentDescription =
            stringResource(
              if (gridLayout) MR.strings.library_switch_to_list
              else MR.strings.library_switch_to_grid
            ),
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        modifier = Modifier.weight(1f),
        singleLine = true,
        placeholder = { Text(stringResource(MR.strings.library_search_placeholder)) },
        leadingIcon = {
          Icon(
            Icons.Outlined.Search,
            contentDescription = stringResource(MR.strings.library_search_accessibility),
          )
        },
      )

      Box {
        IconButton(onClick = { groupingMenuExpanded = true }) {
          Icon(Icons.Outlined.Sort, contentDescription = stringResource(MR.strings.library_group))
        }

        DropdownMenu(
          expanded = groupingMenuExpanded,
          onDismissRequest = { groupingMenuExpanded = false },
        ) {
          LibraryGrouping.entries.forEach { option ->
            DropdownMenuItem(
              text = {
                Text(
                  stringResource(
                    when (option) {
                      LibraryGrouping.PUBLISHER -> MR.strings.library_group_publisher
                      LibraryGrouping.SERIES -> MR.strings.library_group_series
                      LibraryGrouping.COVER_YEAR -> MR.strings.library_group_cover_year
                      LibraryGrouping.UNGROUPED -> MR.strings.library_group_ungrouped
                    }
                  )
                )
              },
              onClick = {
                onGroupingChange(option)
                groupingMenuExpanded = false
              },
            )
          }
        }
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
fun LibraryToolbarPreview() {
  VariantTheme {
    LibraryToolbar(
      grouping = LibraryGrouping.UNGROUPED,
      onGroupingChange = {},
      gridLayout = true,
      onGridLayoutChange = {},
      searchQuery = "",
      onSearchQueryChange = {},
    )
  }
}
