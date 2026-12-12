/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2025, The ComiXed Project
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
 * along with this program. If not, see <http://www.gnu.org/licenses\>
 */

package org.comixedproject.variant.android

import org.comixedproject.variant.model.library.ComicBook
import org.comixedproject.variant.model.library.ComicBookMetadata
import org.comixedproject.variant.model.library.ComicPage

val COMIC_BOOK_LIST =
  listOf(
    ComicBook(
      path = "/api/v1/comics/1",
      filename = "Amazing Spider-Man #75.cbz",
      size = 32L * 1024 * 1024,
      lastModified = System.currentTimeMillis(),
      metadata =
        ComicBookMetadata(
          publisher = "Marvel",
          series = "The Amazing Spider-Man",
          volume = "1963",
          issueNumber = "75",
        ),
      pages = mutableListOf(ComicPage("page-0.jpg")),
    )
  )
