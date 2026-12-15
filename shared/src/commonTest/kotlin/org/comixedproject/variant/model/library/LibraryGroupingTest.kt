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

package org.comixedproject.variant.model.library

import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryGroupingTest {
  @Test
  fun `publisher grouping sorts comics by cover year and month`() {
    val groups =
      LibraryGrouping.PUBLISHER.group(
        listOf(
          comic("Return of the Living Dead", publisher = "Publisher", year = 2025, month = 3),
          comic("Return of the Living Dead", publisher = "Publisher", year = 2024, month = 12),
          comic("Batman", publisher = "Another Publisher", year = 2025, month = 1),
        )
      )

    assertEquals(listOf("Another Publisher", "Publisher"), groups.map { it.title })
    assertEquals(
      listOf(2024 to 12, 2025 to 3),
      groups[1].comics.map { it.metadata.year to it.metadata.month },
    )
  }

  @Test
  fun `series grouping sorts comics by numeric issue number`() {
    val groups =
      LibraryGrouping.SERIES.group(
        listOf(
          comic("Batman", issueNumber = "10", filename = "Issue 10.cbz"),
          comic("Batman", issueNumber = "2", filename = "Issue 2.cbz"),
          comic("Batman", issueNumber = "1", filename = "Issue 1.cbz"),
        )
      )

    assertEquals(
      listOf("Issue 1.cbz", "Issue 2.cbz", "Issue 10.cbz"),
      groups.single().comics.map { it.filename },
    )
  }

  @Test
  fun `series grouping places comics without a numeric issue number last`() {
    val groups =
      LibraryGrouping.SERIES.group(
        listOf(
          comic("Batman", issueNumber = "", filename = "Unknown.cbz"),
          comic("Batman", issueNumber = "2", filename = "Issue 2.cbz"),
          comic("Batman", issueNumber = "Annual", filename = "Annual.cbz"),
        )
      )

    assertEquals(
      listOf("Issue 2.cbz", "Unknown.cbz", "Annual.cbz"),
      groups.single().comics.map { it.filename },
    )
  }

  @Test
  fun `cover year grouping sorts comics by cover year and month`() {
    val groups =
      LibraryGrouping.COVER_YEAR.group(
        listOf(
          comic("Zeta", year = 2024, month = 12),
          comic("Alpha", year = 2024, month = 3),
          comic("Beta", year = 2025, month = 1),
        )
      )

    assertEquals(listOf("2024", "2025"), groups.map { it.title })
    assertEquals(listOf(3, 12), groups[0].comics.map { it.metadata.month })
  }

  @Test
  fun `ungrouped sorts comics by cover year and month`() {
    val groups =
      LibraryGrouping.UNGROUPED.group(
        listOf(
          comic("Zeta", year = 2025, month = 3),
          comic("Alpha", year = 2024, month = 12),
          comic("Beta", year = 2025, month = 1),
        )
      )

    assertEquals("Ungrouped", groups.single().title)
    assertEquals(
      listOf(2024 to 12, 2025 to 1, 2025 to 3),
      groups.single().comics.map { it.metadata.year to it.metadata.month },
    )
  }

  @Test
  fun `non-series grouping places comics without a valid cover date last`() {
    val groups =
      LibraryGrouping.PUBLISHER.group(
        listOf(
          comic("Batman", publisher = "DC", year = 0, month = 0, filename = "Unknown.cbz"),
          comic("Batman", publisher = "DC", year = 2024, month = 6, filename = "Known.cbz"),
          comic("Batman", publisher = "DC", year = 2025, month = 13, filename = "Invalid.cbz"),
        )
      )

    assertEquals(
      listOf("Known.cbz", "Unknown.cbz", "Invalid.cbz"),
      groups.single().comics.map { it.filename },
    )
  }

  @Test
  fun `blank grouping values are placed in Other`() {
    val groups =
      LibraryGrouping.PUBLISHER.group(
        listOf(comic("Batman", publisher = ""), comic("Superman", publisher = "DC"))
      )

    assertEquals(setOf("DC", "Other"), groups.map { it.title }.toSet())
    assertEquals("Batman", groups.single { it.title == "Other" }.comics.single().metadata.series)
  }

  private fun comic(
    series: String,
    publisher: String = "",
    year: Int = 0,
    month: Int = 0,
    issueNumber: String = "",
    filename: String = "$series.cbz",
  ) =
    ComicBook(
      path = filename,
      filename = filename,
      size = 0,
      lastModified = 0,
      metadata =
        ComicBookMetadata(
          publisher = publisher,
          series = series,
          year = year,
          month = month,
          issueNumber = issueNumber,
        ),
      pages = mutableListOf(),
    )
}
