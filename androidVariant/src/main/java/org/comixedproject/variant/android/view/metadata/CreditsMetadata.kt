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
import org.comixedproject.variant.model.library.ComicBookCredits
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.comic_metadata_colorist
import org.comixedproject.variant.resources.comic_metadata_cover_artist
import org.comixedproject.variant.resources.comic_metadata_editor
import org.comixedproject.variant.resources.comic_metadata_inker
import org.comixedproject.variant.resources.comic_metadata_letterer
import org.comixedproject.variant.resources.comic_metadata_penciller
import org.comixedproject.variant.resources.comic_metadata_translator
import org.comixedproject.variant.resources.comic_metadata_writer

@Composable
fun CreditsMetadata(credits: ComicBookCredits) {
  MetadataListField(stringResource(MR.strings.comic_metadata_writer), credits.writer)
  MetadataListField(stringResource(MR.strings.comic_metadata_penciller), credits.penciller)
  MetadataListField(stringResource(MR.strings.comic_metadata_inker), credits.inker)
  MetadataListField(stringResource(MR.strings.comic_metadata_colorist), credits.colorist)
  MetadataListField(stringResource(MR.strings.comic_metadata_letterer), credits.letterer)
  MetadataListField(stringResource(MR.strings.comic_metadata_cover_artist), credits.coverArtist)
  MetadataListField(stringResource(MR.strings.comic_metadata_editor), credits.editor)
  MetadataListField(stringResource(MR.strings.comic_metadata_translator), credits.translator)
}

@Preview(showBackground = true)
@Composable
private fun CreditsMetadataPreview() {
  VariantTheme { CreditsMetadata(COMIC_METADATA_PREVIEW_COMIC.metadata.credits) }
}
