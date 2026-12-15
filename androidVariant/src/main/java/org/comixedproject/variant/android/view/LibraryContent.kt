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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.comixedproject.variant.android.COMIC_BOOK_LIST
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.model.library.LibraryGroupingRepository
import org.comixedproject.variant.model.library.LibraryLayoutPreference
import org.koin.compose.koinInject

@Composable
fun LibraryContent(
  comics: List<ComicBook>,
  loading: Boolean,
  error: String?,
  onRefresh: () -> Unit,
  onComicSelected: (ComicBook) -> Unit,
  modifier: Modifier = Modifier,
) {
  val groupingRepository: LibraryGroupingRepository = koinInject()
  var gridLayout by remember {
    mutableStateOf(groupingRepository.getLayout() == LibraryLayoutPreference.GRID)
  }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var grouping by remember { mutableStateOf(groupingRepository.getGrouping()) }
  val expandedGroups = remember(grouping) { mutableStateMapOf<String, Boolean>() }

  val filteredComics =
    remember(comics, searchQuery) {
      val query = searchQuery.trim().lowercase()
      comics.filter { comic ->
        query.isBlank() ||
          listOf(
              comic.metadata.series,
              comic.metadata.title,
              comic.metadata.issueNumber,
              comic.metadata.publisher,
              comic.filename,
            )
            .any { it.lowercase().contains(query) }
      }
    }
  val groups = remember(filteredComics, grouping) { grouping.group(filteredComics) }

  Column(
    modifier = modifier.fillMaxSize().padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    LibraryToolbar(
      grouping = grouping,
      onGroupingChange = { newGrouping ->
        if (grouping != newGrouping) {
          grouping = newGrouping
          groupingRepository.saveGrouping(newGrouping)
        }
      },
      gridLayout = gridLayout,
      onGridLayoutChange = {
        gridLayout = !gridLayout
        groupingRepository.saveLayout(
          if (gridLayout) LibraryLayoutPreference.GRID else LibraryLayoutPreference.LIST
        )
      },
      searchQuery = searchQuery,
      onSearchQueryChange = { searchQuery = it },
    )

    LibraryContentState(
      error = error,
      loading = loading,
      libraryEmpty = comics.isEmpty(),
      filteredEmpty = filteredComics.isEmpty(),
      searchQuery = searchQuery,
      onRefresh = onRefresh,
    ) {
      val groupExpansion =
        groups.associate { group ->
          group.title to
            (expandedGroups[group.title]
              ?: groupingRepository.isGroupExpanded(grouping, group.title))
        }

      val onGroupToggle: (String, Boolean) -> Unit = { title, expanded ->
        expandedGroups[title] = expanded
        groupingRepository.saveGroupExpanded(grouping, title, expanded)
      }

      if (gridLayout) {
        LibraryGridContent(
          groups = groups,
          expandedGroups = groupExpansion,
          onGroupToggle = onGroupToggle,
          onComicSelected = onComicSelected,
        )
      } else {
        LibraryListContent(
          groups = groups,
          expandedGroups = groupExpansion,
          onGroupToggle = onGroupToggle,
          onComicSelected = onComicSelected,
        )
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
fun LibraryContentPreview() {
  VariantTheme {
    LibraryContent(
      comics = COMIC_BOOK_LIST,
      loading = false,
      error = null,
      onRefresh = {},
      onComicSelected = {},
    )
  }
}
