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
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

import shared

@MainActor
public let COMIC_BOOK_LIST = [
  ComicBook(
    path: "/api/v1/comics/1",
    filename: "Amazing Spider-Man #75.cbz",
    size: 32 * Int64(BYTES_PER_MB),
    lastModified: Int64(Date().timeIntervalSince1970),
    metadata: ComicBookMetadata(
      publisher: "Marvel",
      series: "The Amazing Spider-Man",
      volume: "1963",
      issueNumber: "75",
      coverDate: 0,
      title: "The Title",
      notes: "The Notes",
      summary: "The Summary",
      year: 1963,
      month: 5,
      day: 1,
      characters: [],
      teams: [],
      locations: [],
      stories: [],
      storyArcNumber: "",
      seriesGroup: "",
      credits: ComicBookCredits(
        writer: [],
        penciller: [],
        inker: [],
        colorist: [],
        letterer: [],
        coverArtist: [],
        editor: [],
        translator: [],
      ),
    ),
    pages: [],
  )
]
