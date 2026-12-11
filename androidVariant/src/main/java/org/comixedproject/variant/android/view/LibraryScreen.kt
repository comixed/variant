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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.comixedproject.variant.android.view.comics.ComicGridItem
import org.comixedproject.variant.android.view.comics.ComicListItem
import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.viewmodel.LibraryViewModel
import org.koin.androidx.compose.koinViewModel

private enum class ComicSortOption(val label: String) {
  RECENTLY_ADDED("Recently added"),
  SERIES("Series"),
  ISSUE_NUMBER("Issue number"),
  TITLE("Title"),
}

@Composable
fun LibraryScreen(modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val viewModel: LibraryViewModel = koinViewModel()

  val comics by viewModel.comicBookList.collectAsStateWithLifecycle()
  val loading by viewModel.loading.collectAsStateWithLifecycle()
  val error by viewModel.error.collectAsStateWithLifecycle()

  var gridLayout by rememberSaveable { mutableStateOf(true) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var sortOption by rememberSaveable { mutableStateOf(ComicSortOption.RECENTLY_ADDED) }
  var sortMenuExpanded by remember { mutableStateOf(false) }

  LaunchedEffect(viewModel) {
    val directory = context.filesDir.resolve("Variant")
    viewModel.setLibraryDirectory(directory.absolutePath)
  }

  val filteredComics =
    remember(comics, searchQuery, sortOption) {
      val query = searchQuery.trim().lowercase()

      val filtered =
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

      when (sortOption) {
        ComicSortOption.RECENTLY_ADDED -> filtered.sortedByDescending { it.lastModified }

        ComicSortOption.SERIES ->
          filtered.sortedBy {
            it.metadata.series.ifBlank { it.metadata.title.ifBlank { it.filename } }.lowercase()
          }

        ComicSortOption.ISSUE_NUMBER ->
          filtered.sortedWith(
            compareBy<ComicBook> { it.metadata.issueNumber.toDoubleOrNull() ?: Double.MAX_VALUE }
              .thenBy { it.metadata.issueNumber.lowercase() }
          )

        ComicSortOption.TITLE ->
          filtered.sortedBy {
            it.metadata.title.ifBlank { it.metadata.series.ifBlank { it.filename } }.lowercase()
          }
      }
    }

  Column(
    modifier = modifier.fillMaxSize().padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Text(text = "Your Library", style = MaterialTheme.typography.headlineMedium)
      Spacer(modifier = Modifier.weight(1f))
      IconButton(onClick = { gridLayout = !gridLayout }) {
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
        onValueChange = { searchQuery = it },
        modifier = Modifier.weight(1f),
        singleLine = true,
        placeholder = { Text("Search your library") },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search") },
      )

      Box {
        IconButton(onClick = { sortMenuExpanded = true }) {
          Icon(Icons.Outlined.Sort, contentDescription = "Sort library")
        }

        DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
          ComicSortOption.entries.forEach { option ->
            DropdownMenuItem(
              text = { Text(option.label) },
              onClick = {
                sortOption = option
                sortMenuExpanded = false
              },
            )
          }
        }
      }
    }

    if (error != null) {
      Text(text = error ?: "", color = MaterialTheme.colorScheme.error)
      Button(onClick = viewModel::refresh) { Text("Retry") }
    } else if (loading && comics.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    } else if (comics.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
          text = "Your library is empty. Add CBZ files to get started.",
          style = MaterialTheme.typography.bodyLarge,
        )
      }
    } else if (filteredComics.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = "No comics match \"$searchQuery\".", style = MaterialTheme.typography.bodyLarge)
      }
    } else {
      if (loading) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp))
      }

      if (gridLayout) {
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 160.dp),
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(filteredComics, key = { it.path }) { comic -> ComicGridItem(comic) }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(filteredComics, key = { it.path }) { comic -> ComicListItem(comic) }
        }
      }
    }
  }
}
