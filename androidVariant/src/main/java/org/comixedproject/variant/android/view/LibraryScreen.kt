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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.viewmodel.LibraryViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun LibraryScreen(
  onComicSelected: (ComicBook) -> Unit = {},
  onInitialLoadComplete: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val viewModel: LibraryViewModel = koinViewModel()

  val comics by viewModel.comicBookList.collectAsStateWithLifecycle()
  val loading by viewModel.loading.collectAsStateWithLifecycle()
  val error by viewModel.error.collectAsStateWithLifecycle()
  val coroutineScope = rememberCoroutineScope()

  LaunchedEffect(viewModel) {
    android.util.Log.d("VariantSplash", "Initial library load started")

    try {
      viewModel.refresh()
      delay(1500)
    } finally {
      android.util.Log.d("VariantSplash", "Initial library load completed")
      onInitialLoadComplete()
    }
  }

  LibraryContent(
    comics = comics,
    loading = loading,
    error = error,
    onRefresh = { coroutineScope.launch { viewModel.refresh() } },
    onComicSelected = onComicSelected,
    onDeleteComics = viewModel::deleteComicArchives,
    modifier = modifier,
  )
}

@Composable
@Preview(showBackground = true)
fun LibraryScreenPreview() {
  VariantTheme {
    LibraryContent(
      comics = org.comixedproject.variant.android.COMIC_BOOK_LIST,
      loading = false,
      error = null,
      onRefresh = {},
      onComicSelected = {},
    )
  }
}
