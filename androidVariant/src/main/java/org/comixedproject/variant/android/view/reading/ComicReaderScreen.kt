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

package org.comixedproject.variant.android.view.reading

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.comixedproject.variant.adaptor.ArchiveAPI
import org.comixedproject.variant.android.COMIC_BOOK_LIST
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.reading.ComicPageNavigation
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.reader_close
import org.comixedproject.variant.resources.reader_no_readable_pages
import org.comixedproject.variant.resources.reader_page_accessibility
import org.comixedproject.variant.resources.reader_page_indicator

@Composable
fun ComicReaderScreen(comic: ComicBook, onClose: () -> Unit, modifier: Modifier = Modifier) {
  var currentPageIndex by remember(comic.path) { mutableIntStateOf(0) }
  var controlsVisible by remember(comic.path) { mutableStateOf(false) }

  val page = comic.pages.getOrNull(currentPageIndex)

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
            val bytes = ArchiveAPI.loadPage(comic.path, page.filename)
            bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
          }
        }
    }

  Box(
    modifier =
      modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black).pointerInput(
        comic.path,
        currentPageIndex,
        controlsVisible,
      ) {
        detectTapGestures { offset ->
          when {
            offset.x < size.width / 3f -> {
              currentPageIndex =
                ComicPageNavigation.previousPageIndex(currentPageIndex, comic.pages.size)
            }

            offset.x > size.width * 2f / 3f -> {
              currentPageIndex =
                ComicPageNavigation.nextPageIndex(currentPageIndex, comic.pages.size)
            }

            else -> controlsVisible = !controlsVisible
          }
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    when {
      page == null -> {
        Text(
          text = stringResource(MR.strings.reader_no_readable_pages),
          color = androidx.compose.ui.graphics.Color.White,
        )
      }

      bitmap != null -> {
        Image(
          bitmap = bitmap!!.asImageBitmap(),
          contentDescription =
            stringResource(
              MR.strings.reader_page_accessibility,
              comic.filename,
              currentPageIndex + 1,
            ),
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Fit,
        )
      }

      else -> {
        CircularProgressIndicator(color = androidx.compose.ui.graphics.Color.White)
      }
    }

    if (controlsVisible) {
      Row(
        modifier =
          Modifier.align(Alignment.TopCenter)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onClose) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(MR.strings.reader_close),
          )
        }

        Text(
          text =
            stringResource(
              MR.strings.reader_page_indicator,
              currentPageIndex + 1,
              comic.pages.size,
            ),
          style = MaterialTheme.typography.titleMedium,
        )

        // Keeps the page indicator centered in the toolbar.
        Box(modifier = Modifier.padding(24.dp)) {}
      }
    }
  }
}

@Composable
@Preview
fun ComicReaderScreenPreview() {
  VariantTheme { ComicReaderScreen(comic = COMIC_BOOK_LIST.first(), onClose = {}) }
}
