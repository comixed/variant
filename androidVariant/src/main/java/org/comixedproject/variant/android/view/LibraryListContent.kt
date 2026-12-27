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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.comixedproject.variant.android.COMIC_BOOK_LIST
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.android.view.comics.ComicListItem
import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.model.library.LibraryComicGroup
import org.comixedproject.variant.model.library.LibraryGrouping

@Composable
fun LibraryListContent(
  groups: List<LibraryComicGroup>,
  expandedGroups: Map<String, Boolean>,
  selectedPaths: Set<String>,
  onComicLongPressed: (ComicBook) -> Unit,
  onGroupToggle: (String, Boolean) -> Unit,
  onComicSelected: (ComicBook) -> Unit,
) {
  LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    groups.forEach { group ->
      val expanded = expandedGroups[group.title] ?: false

      item(key = "header-${group.title}") {
        LibraryGroupHeader(
          title = group.title,
          expanded = expanded,
          onToggle = { onGroupToggle(group.title, !expanded) },
        )
      }

      if (expanded) {
        items(group.comics, key = { it.path }) { comic ->
          ComicListItem(
            comic = comic,
            onClick = { onComicSelected(comic) },
            onLongClick = { onComicLongPressed(comic) },
            selected = comic.path in selectedPaths,
          )
        }
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
fun LibraryListContentPreview() {
  VariantTheme {
    val groups = LibraryGrouping.UNGROUPED.group(COMIC_BOOK_LIST)
    LibraryListContent(
      groups = groups,
      expandedGroups = groups.associate { it.title to true },
      selectedPaths = emptySet(),
      onComicLongPressed = {},
      onGroupToggle = { _, _ -> },
      onComicSelected = {},
    )
  }
}
