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

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import dev.icerock.moko.resources.compose.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.comixedproject.variant.adaptor.ArchiveAPI
import org.comixedproject.variant.android.COMIC_BOOK_LIST
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.comic_cover_accessibility
import org.comixedproject.variant.resources.comic_file_type_cbz

@Composable
fun ComicCover(comic: ComicBook, modifier: Modifier = Modifier) {
  val page = comic.pages.firstOrNull()

  val bitmap by
    produceState<Bitmap?>(
      initialValue = null,
      key1 = comic.path,
      key2 = comic.lastModified,
      key3 = page?.filename,
    ) {
      value =
        if (page == null) {
          null
        } else {
          withContext(Dispatchers.IO) {
            val bytes = ArchiveAPI.loadCover(comic.path, page.filename)
            bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
          }
        }
    }

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    if (bitmap != null) {
      Image(
        bitmap = bitmap!!.asImageBitmap(),
        contentDescription = stringResource(MR.strings.comic_cover_accessibility, comic.filename),
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Fit,
      )
    } else {
      Text(
        stringResource(MR.strings.comic_file_type_cbz),
        style = MaterialTheme.typography.labelMedium,
      )
    }
  }
}

@Composable
@Preview
fun ComicCoverPreview() {
  VariantTheme { ComicCover(COMIC_BOOK_LIST.first()) }
}
