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

enum class LibraryGrouping(val label: String) {
  PUBLISHER("Publisher"),
  SERIES("Series"),
  COVER_YEAR("Cover Year"),
  UNGROUPED("Ungrouped");

  fun group(comics: List<ComicBook>): List<LibraryComicGroup> {
    val grouped =
      comics.groupBy { comic ->
        when (this) {
          PUBLISHER -> comic.metadata.publisher
          SERIES -> comic.metadata.series
          COVER_YEAR -> comic.metadata.year.takeIf { it > 0 }?.toString().orEmpty()
          UNGROUPED -> label
        }.ifBlank { "Other" }
      }

    val orderedKeys =
      when (this) {
        COVER_YEAR ->
          grouped.keys.sortedWith(
            compareBy<String> { it == "Other" }.thenBy { it.toIntOrNull() ?: Int.MAX_VALUE }
          )
        UNGROUPED -> grouped.keys.toList()
        else -> grouped.keys.sortedBy { it.lowercase() }
      }

    return orderedKeys.map { key ->
      val groupComics = grouped.getValue(key)
      val sortedComics =
        when (this) {
          SERIES ->
            groupComics.sortedWith(
              compareBy<ComicBook> { issueNumber(it) == null }
                .thenBy { issueNumber(it) ?: Double.MAX_VALUE }
            )
          else ->
            groupComics.sortedWith(
              compareBy<ComicBook> { !hasValidCoverDate(it) }
                .thenBy { it.metadata.year }
                .thenBy { it.metadata.month }
            )
        }

      LibraryComicGroup(key, sortedComics)
    }
  }

  private fun hasValidCoverDate(comic: ComicBook): Boolean =
    comic.metadata.year > 0 && comic.metadata.month in 1..12

  private fun issueNumber(comic: ComicBook): Double? =
    comic.metadata.issueNumber.toDoubleOrNull()?.takeIf { it.isFinite() }
}

data class LibraryComicGroup(val title: String, val comics: List<ComicBook>)
