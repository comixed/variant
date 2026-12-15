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

import com.russhwolf.settings.Settings

enum class LibraryLayoutPreference {
  GRID,
  LIST,
}

class LibraryGroupingRepository(private val settings: Settings) {
  fun getGrouping(): LibraryGrouping =
    settings.getStringOrNull(GROUPING_KEY)?.let { stored ->
      LibraryGrouping.entries.firstOrNull { it.name == stored }
    } ?: LibraryGrouping.UNGROUPED

  fun saveGrouping(grouping: LibraryGrouping) {
    if (getGrouping() != grouping) {
      clearGroupExpansionStates()
      settings.putString(GROUPING_KEY, grouping.name)
    }
  }

  fun getLayout(): LibraryLayoutPreference =
    settings.getStringOrNull(LAYOUT_KEY)?.let { stored ->
      LibraryLayoutPreference.entries.firstOrNull { it.name == stored }
    } ?: LibraryLayoutPreference.GRID

  fun saveLayout(layout: LibraryLayoutPreference) {
    settings.putString(LAYOUT_KEY, layout.name)
  }

  fun isGroupExpanded(grouping: LibraryGrouping, title: String): Boolean =
    settings.getBoolean(groupExpansionKey(grouping, title), false)

  fun saveGroupExpanded(grouping: LibraryGrouping, title: String, expanded: Boolean) {
    settings.putBoolean(groupExpansionKey(grouping, title), expanded)
  }

  private fun clearGroupExpansionStates() {
    settings.keys.filter { it.startsWith(GROUP_EXPANSION_PREFIX) }.forEach(settings::remove)
  }

  private fun groupExpansionKey(grouping: LibraryGrouping, title: String): String =
    "$GROUP_EXPANSION_PREFIX${grouping.name}.$title"

  private companion object {
    const val GROUPING_KEY = "library.grouping"
    const val LAYOUT_KEY = "library.layout"
    const val GROUP_EXPANSION_PREFIX = "library.group.expanded."
  }
}
