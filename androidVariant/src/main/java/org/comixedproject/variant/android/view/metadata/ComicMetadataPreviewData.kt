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

import org.comixedproject.variant.android.COMIC_BOOK_LIST
import org.comixedproject.variant.model.library.ComicBookCredits
import org.comixedproject.variant.model.library.ComicBookMetadata

internal val COMIC_METADATA_PREVIEW_COMIC =
  COMIC_BOOK_LIST.first()
    .copy(
      metadata =
        ComicBookMetadata(
          publisher = "Marvel",
          series = "The Amazing Spider-Man",
          volume = "1963",
          issueNumber = "75",
          title = "The Goblin's Last Stand!",
          summary = "Spider-Man faces one of his most challenging adventures.",
          year = 1969,
          month = 8,
          day = 1,
          characters = listOf("Spider-Man", "Green Goblin", "Mary Jane Watson"),
          teams = listOf("Daily Bugle"),
          locations = listOf("New York City"),
          stories = listOf("The Goblin's Last Stand!"),
          credits =
            ComicBookCredits(
              writer = listOf("Stan Lee"),
              penciller = listOf("John Romita"),
              inker = listOf("Jim Mooney"),
              colorist = listOf("Barry Grossman"),
              letterer = listOf("Sam Rosen"),
              coverArtist = listOf("John Romita"),
              editor = listOf("Stan Lee"),
            ),
        )
    )
