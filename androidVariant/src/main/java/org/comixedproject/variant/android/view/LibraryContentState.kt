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

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.library_empty
import org.comixedproject.variant.resources.library_no_search_results
import org.comixedproject.variant.resources.library_retry

@Composable
fun LibraryContentState(
  error: String?,
  loading: Boolean,
  libraryEmpty: Boolean,
  filteredEmpty: Boolean,
  searchQuery: String,
  onRefresh: () -> Unit,
  content: @Composable () -> Unit,
) {
  when {
    error != null -> {
      Text(text = error, color = MaterialTheme.colorScheme.error)
      Button(onClick = onRefresh) { Text(stringResource(MR.strings.library_retry)) }
    }

    loading && libraryEmpty -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }

    libraryEmpty -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
          text = stringResource(MR.strings.library_empty),
          style = MaterialTheme.typography.bodyLarge,
        )
      }
    }

    filteredEmpty -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
          text = stringResource(MR.strings.library_no_search_results, searchQuery),
          style = MaterialTheme.typography.bodyLarge,
        )
      }
    }

    else -> {
      if (loading) {
        CircularProgressIndicator(modifier = Modifier.size(24.dp))
      }
      content()
    }
  }
}

@Preview(showBackground = true)
@Composable
fun LibraryContentStatePreview() {
  VariantTheme {
    LibraryContentState(
      error = null,
      loading = false,
      libraryEmpty = true,
      filteredEmpty = false,
      searchQuery = "",
      onRefresh = {},
      content = {},
    )
  }
}
