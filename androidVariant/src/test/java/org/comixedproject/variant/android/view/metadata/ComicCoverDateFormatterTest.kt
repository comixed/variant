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

package org.comixedproject.variant.android.view.metadata

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class ComicCoverDateFormatterTest {

  @Test
  fun `formats full month and year using English locale`() {
    assertEquals("December 2013", formatComicCoverDate(2013, 12, Locale.US))
  }

  @Test
  fun `formats full month and year using French locale`() {
    assertEquals("décembre 2013", formatComicCoverDate(2013, 12, Locale.FRANCE))
  }

  @Test
  fun `returns empty string when year is missing`() {
    assertEquals("", formatComicCoverDate(0, 12, Locale.US))
  }

  @Test
  fun `returns empty string when year is negative`() {
    assertEquals("", formatComicCoverDate(-1, 12, Locale.US))
  }

  @Test
  fun `defaults invalid month to January`() {
    assertEquals("January 2013", formatComicCoverDate(2013, 13, Locale.US))
  }

  @Test
  fun `defaults missing month to January`() {
    assertEquals("January 2013", formatComicCoverDate(2013, 0, Locale.US))
  }
}
