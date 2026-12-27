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

package org.comixedproject.variant.android.view.comics

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.COMIC_BOOK_LIST
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.comic_issue_number

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ComicGridItem(
  comic: ComicBook,
  onClick: () -> Unit = {},
  onLongClick: () -> Unit = {},
  selected: Boolean = false,
) {
  Card(
    modifier =
      Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (selected) MaterialTheme.colorScheme.secondaryContainer
          else MaterialTheme.colorScheme.surface
      ),
    border =
      if (selected) {
        androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
      } else {
        null
      },
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ComicCover(comic = comic, modifier = Modifier.fillMaxWidth().height(220.dp))

      Text(
        text = comic.metadata.series.ifBlank { comic.metadata.title.ifBlank { comic.filename } },
        style = MaterialTheme.typography.titleSmall,
        maxLines = 2,
      )

      if (comic.metadata.issueNumber.isNotBlank()) {
        Text(
          text = stringResource(MR.strings.comic_issue_number, comic.metadata.issueNumber),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
@Preview
fun ComicGridItemPreview() {
  VariantTheme { ComicGridItem(COMIC_BOOK_LIST.first()) }
}
