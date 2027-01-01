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

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.library.ComicBookMetadata
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.comic_metadata_characters
import org.comixedproject.variant.resources.comic_metadata_description
import org.comixedproject.variant.resources.comic_metadata_locations
import org.comixedproject.variant.resources.comic_metadata_stories
import org.comixedproject.variant.resources.comic_metadata_teams
import org.comixedproject.variant.resources.comic_metadata_title

@Composable
fun StoryMetadata(metadata: ComicBookMetadata) {
  MetadataField(stringResource(MR.strings.comic_metadata_title), metadata.title)
  MetadataField(stringResource(MR.strings.comic_metadata_description), metadata.summary)
  MetadataListField(stringResource(MR.strings.comic_metadata_characters), metadata.characters)
  MetadataListField(stringResource(MR.strings.comic_metadata_teams), metadata.teams)
  MetadataListField(stringResource(MR.strings.comic_metadata_locations), metadata.locations)
  MetadataListField(stringResource(MR.strings.comic_metadata_stories), metadata.stories)
}

@Preview(showBackground = true)
@Composable
private fun StoryMetadataPreview() {
  VariantTheme { StoryMetadata(COMIC_METADATA_PREVIEW_COMIC.metadata) }
}
