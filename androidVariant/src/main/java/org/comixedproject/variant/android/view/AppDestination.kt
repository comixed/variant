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

package org.comixedproject.variant.android.view

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import org.comixedproject.variant.android.R

enum class AppDestination(
  val icon: ImageVector,
  @StringRes val label: Int,
  @StringRes val title: Int,
  @StringRes val description: Int,
) {
  LIBRARY(
    Icons.Outlined.MenuBook,
    R.string.destination_library,
    R.string.library_title,
    R.string.library_description,
  ),
  DISCOVER(
    Icons.Outlined.Explore,
    R.string.destination_discover,
    R.string.discover_title,
    R.string.discover_description,
  ),
  DOWNLOADS(
    Icons.Outlined.Download,
    R.string.destination_downloads,
    R.string.downloads_title,
    R.string.downloads_description,
  ),
  SETTINGS(
    Icons.Outlined.Settings,
    R.string.destination_settings,
    R.string.settings_title,
    R.string.settings_description,
  ),
}
