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
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.comixedproject.variant.test.InMemorySettings

class LibraryGroupingRepositoryTest {
  private val settings = InMemorySettings()
  private val repository = LibraryGroupingRepository(settings)

  @Test
  fun `getGrouping defaults to ungrouped`() {
    assertEquals(LibraryGrouping.UNGROUPED, repository.getGrouping())
  }

  @Test
  fun `saveGrouping persists the selected grouping`() {
    repository.saveGrouping(LibraryGrouping.COVER_YEAR)

    assertEquals(LibraryGrouping.COVER_YEAR, repository.getGrouping())
  }

  @Test
  fun `getGrouping defaults to ungrouped for an unknown stored value`() {
    settings.putString("library.grouping", "UNKNOWN")

    assertEquals(LibraryGrouping.UNGROUPED, repository.getGrouping())
  }

  @Test
  fun `getLayout defaults to grid`() {
    assertEquals(LibraryLayoutPreference.GRID, repository.getLayout())
  }

  @Test
  fun `saveLayout persists the selected layout`() {
    repository.saveLayout(LibraryLayoutPreference.LIST)

    assertEquals(LibraryLayoutPreference.LIST, repository.getLayout())
  }

  @Test
  fun `getLayout defaults to grid for an unknown stored value`() {
    settings.putString("library.layout", "UNKNOWN")

    assertEquals(LibraryLayoutPreference.GRID, repository.getLayout())
  }

  @Test
  fun `groups default to collapsed`() {
    assertFalse(repository.isGroupExpanded(LibraryGrouping.SERIES, "Batman"))
  }

  @Test
  fun `group expansion state is persisted independently`() {
    repository.saveGroupExpanded(LibraryGrouping.SERIES, "Batman", true)
    repository.saveGroupExpanded(LibraryGrouping.SERIES, "Superman", false)

    assertTrue(repository.isGroupExpanded(LibraryGrouping.SERIES, "Batman"))
    assertFalse(repository.isGroupExpanded(LibraryGrouping.SERIES, "Superman"))
  }

  @Test
  fun `changing grouping clears saved group expansion states`() {
    repository.saveGroupExpanded(LibraryGrouping.SERIES, "Batman", true)
    repository.saveGroupExpanded(LibraryGrouping.SERIES, "Superman", true)

    repository.saveGrouping(LibraryGrouping.PUBLISHER)

    assertFalse(repository.isGroupExpanded(LibraryGrouping.SERIES, "Batman"))
    assertFalse(repository.isGroupExpanded(LibraryGrouping.SERIES, "Superman"))
  }

  @Test
  fun `saving the current grouping preserves group expansion states`() {
    repository.saveGroupExpanded(LibraryGrouping.UNGROUPED, "Ungrouped", true)

    repository.saveGrouping(LibraryGrouping.UNGROUPED)

    assertTrue(repository.isGroupExpanded(LibraryGrouping.UNGROUPED, "Ungrouped"))
  }
}
