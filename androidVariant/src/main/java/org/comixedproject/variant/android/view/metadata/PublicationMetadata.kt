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
import java.util.Locale
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.comic_metadata_cover_date
import org.comixedproject.variant.resources.comic_metadata_filename
import org.comixedproject.variant.resources.comic_metadata_issue
import org.comixedproject.variant.resources.comic_metadata_publisher
import org.comixedproject.variant.resources.comic_metadata_series
import org.comixedproject.variant.resources.comic_metadata_volume

@Composable
fun PublicationMetadata(comic: ComicBook) {
  val metadata = comic.metadata
  val coverDate =
    formatComicCoverDate(year = metadata.year, month = metadata.month, locale = Locale.getDefault())

  MetadataField(stringResource(MR.strings.comic_metadata_publisher), metadata.publisher)
  MetadataField(stringResource(MR.strings.comic_metadata_series), metadata.series)
  MetadataField(stringResource(MR.strings.comic_metadata_volume), metadata.volume)
  MetadataField(stringResource(MR.strings.comic_metadata_issue), metadata.issueNumber)
  MetadataField(stringResource(MR.strings.comic_metadata_cover_date), coverDate)
  MetadataField(stringResource(MR.strings.comic_metadata_filename), comic.filename)
}

@Preview(showBackground = true)
@Composable
private fun PublicationMetadataPreview() {
  VariantTheme { PublicationMetadata(COMIC_METADATA_PREVIEW_COMIC) }
}
