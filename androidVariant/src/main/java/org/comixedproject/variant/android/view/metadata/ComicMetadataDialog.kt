/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2027, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

package org.comixedproject.variant.android.view.metadata

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.comic_metadata_close
import org.comixedproject.variant.resources.comic_metadata_credits
import org.comixedproject.variant.resources.comic_metadata_publication
import org.comixedproject.variant.resources.comic_metadata_story

private enum class ComicMetadataTab {
  PUBLICATION,
  STORY,
  CREDITS,
}

@Composable
fun ComicMetadataDialog(comic: ComicBook, onDismiss: () -> Unit) {
  var selectedTab by remember { mutableIntStateOf(0) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(text = comic.metadata.series.ifBlank { comic.metadata.title.ifBlank { comic.filename } })
    },
    text = {
      Column {
        TabRow(selectedTabIndex = selectedTab) {
          Tab(
            selected = selectedTab == ComicMetadataTab.PUBLICATION.ordinal,
            onClick = { selectedTab = ComicMetadataTab.PUBLICATION.ordinal },
            text = { Text(stringResource(MR.strings.comic_metadata_publication)) },
          )
          Tab(
            selected = selectedTab == ComicMetadataTab.STORY.ordinal,
            onClick = { selectedTab = ComicMetadataTab.STORY.ordinal },
            text = { Text(stringResource(MR.strings.comic_metadata_story)) },
          )
          Tab(
            selected = selectedTab == ComicMetadataTab.CREDITS.ordinal,
            onClick = { selectedTab = ComicMetadataTab.CREDITS.ordinal },
            text = { Text(stringResource(MR.strings.comic_metadata_credits)) },
          )
        }

        Column(
          modifier =
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          when (selectedTab) {
            ComicMetadataTab.PUBLICATION.ordinal -> PublicationMetadata(comic)
            ComicMetadataTab.STORY.ordinal -> StoryMetadata(comic.metadata)
            ComicMetadataTab.CREDITS.ordinal -> CreditsMetadata(comic.metadata.credits)
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(MR.strings.comic_metadata_close)) }
    },
  )
}

@Preview(showBackground = true)
@Composable
private fun ComicMetadataDialogPreview() {
  VariantTheme { ComicMetadataDialog(comic = COMIC_METADATA_PREVIEW_COMIC, onDismiss = {}) }
}
