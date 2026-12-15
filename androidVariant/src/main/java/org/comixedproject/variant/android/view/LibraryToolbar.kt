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
import androidx.compose.material.icons.outlined.GridView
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
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.library.LibraryGrouping

@Composable
fun LibraryToolbar(
  grouping: LibraryGrouping,
  onGroupingChange: (LibraryGrouping) -> Unit,
  gridLayout: Boolean,
  onGridLayoutChange: () -> Unit,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
) {
  var groupingMenuExpanded by remember { mutableStateOf(false) }

  Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(text = "Your Library", style = MaterialTheme.typography.headlineMedium)
    Spacer(modifier = Modifier.weight(1f))
    IconButton(onClick = onGridLayoutChange) {
      Icon(
        imageVector = if (gridLayout) Icons.Outlined.ViewList else Icons.Outlined.GridView,
        contentDescription = if (gridLayout) "Switch to list view" else "Switch to grid view",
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
      placeholder = { Text("Search your library") },
      leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search") },
    )

    Box {
      IconButton(onClick = { groupingMenuExpanded = true }) {
        Icon(Icons.Outlined.Sort, contentDescription = "Group library")
      }

      DropdownMenu(
        expanded = groupingMenuExpanded,
        onDismissRequest = { groupingMenuExpanded = false },
      ) {
        LibraryGrouping.entries.forEach { option ->
          DropdownMenuItem(
            text = { Text(option.label) },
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
