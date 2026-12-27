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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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
fun ComicListItem(
  comic: ComicBook,
  onClick: () -> Unit = {},
  onLongClick: () -> Unit = {},
  selected: Boolean = false,
) {
  val title = comic.metadata.series.ifBlank { comic.metadata.title.ifBlank { comic.filename } }

  val issueNumber = comic.metadata.issueNumber
  val issueLabel =
    if (issueNumber.isNotBlank()) {
      stringResource(MR.strings.comic_issue_number, issueNumber)
    } else {
      null
    }

  val details =
    listOfNotNull(
        issueLabel,
        comic.metadata.publisher.takeIf { it.isNotBlank() },
        comic.metadata.year.takeIf { it > 0 }?.toString(),
      )
      .joinToString(" · ")

  Card(
    modifier =
      Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (selected) MaterialTheme.colorScheme.secondaryContainer
          else MaterialTheme.colorScheme.surface
      ),
    border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ComicCover(comic, Modifier.size(width = 72.dp, height = 104.dp))

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (details.isNotBlank()) {
          Text(details, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
          comic.filename,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
@Preview
fun ComicListItemPreview() {
  VariantTheme { ComicListItem(COMIC_BOOK_LIST.first()) }
}
