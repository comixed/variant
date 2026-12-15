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

package org.comixedproject.variant.reading

import kotlin.test.Test
import kotlin.test.assertEquals

class ComicPageNavigationTest {
  @Test
  fun `previous page stops at first page`() {
    assertEquals(0, ComicPageNavigation.previousPageIndex(0, 5))
  }

  @Test
  fun `previous page decrements index`() {
    assertEquals(2, ComicPageNavigation.previousPageIndex(3, 5))
  }

  @Test
  fun `next page stops at last page`() {
    assertEquals(4, ComicPageNavigation.nextPageIndex(4, 5))
  }

  @Test
  fun `next page increments index`() {
    assertEquals(3, ComicPageNavigation.nextPageIndex(2, 5))
  }

  @Test
  fun `empty comic remains at index zero`() {
    assertEquals(0, ComicPageNavigation.previousPageIndex(0, 0))
    assertEquals(0, ComicPageNavigation.nextPageIndex(0, 0))
  }

  @Test
  fun `out of range indexes are normalized`() {
    assertEquals(0, ComicPageNavigation.previousPageIndex(-1, 5))
    assertEquals(4, ComicPageNavigation.nextPageIndex(10, 5))
  }
}
