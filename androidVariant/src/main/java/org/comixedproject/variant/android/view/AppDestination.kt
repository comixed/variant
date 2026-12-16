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

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import dev.icerock.moko.resources.StringResource
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.destination_discover
import org.comixedproject.variant.resources.destination_downloads
import org.comixedproject.variant.resources.destination_library
import org.comixedproject.variant.resources.destination_settings
import org.comixedproject.variant.resources.discover_description
import org.comixedproject.variant.resources.discover_title
import org.comixedproject.variant.resources.downloads_description
import org.comixedproject.variant.resources.downloads_title
import org.comixedproject.variant.resources.library_description
import org.comixedproject.variant.resources.library_title
import org.comixedproject.variant.resources.settings_description
import org.comixedproject.variant.resources.settings_title

enum class AppDestination(
  val icon: ImageVector,
  val label: StringResource,
  val title: StringResource,
  val description: StringResource,
) {
  LIBRARY(
    Icons.Outlined.MenuBook,
    MR.strings.destination_library,
    MR.strings.library_title,
    MR.strings.library_description,
  ),
  DISCOVER(
    Icons.Outlined.Explore,
    MR.strings.destination_discover,
    MR.strings.discover_title,
    MR.strings.discover_description,
  ),
  DOWNLOADS(
    Icons.Outlined.Download,
    MR.strings.destination_downloads,
    MR.strings.downloads_title,
    MR.strings.downloads_description,
  ),
  SETTINGS(
    Icons.Outlined.Settings,
    MR.strings.destination_settings,
    MR.strings.settings_title,
    MR.strings.settings_description,
  ),
}
