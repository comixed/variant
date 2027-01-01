/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2027, The ComiXed Project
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

/**
 * Contributor credits associated with a comic book.
 *
 * Each role contains a list of contributor names because a comic can have multiple contributors in
 * the same role.
 */
data class ComicBookCredits(
  var writer: List<String> = emptyList(),
  var penciller: List<String> = emptyList(),
  var inker: List<String> = emptyList(),
  var colorist: List<String> = emptyList(),
  var letterer: List<String> = emptyList(),
  var coverArtist: List<String> = emptyList(),
  var editor: List<String> = emptyList(),
  var translator: List<String> = emptyList(),
)
