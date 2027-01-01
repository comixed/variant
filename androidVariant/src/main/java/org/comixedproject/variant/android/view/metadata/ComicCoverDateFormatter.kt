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

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun formatComicCoverDate(year: Int, month: Int, locale: Locale): String {
  if (year <= 0) return ""

  val validMonth = month.takeIf { it in 1..12 } ?: 1
  val date = LocalDate.of(year, validMonth, 1)

  return date.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
}
