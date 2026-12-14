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

package org.comixedproject.variant.android.view.discover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import org.comixedproject.variant.download.DownloadItem
import org.comixedproject.variant.model.catalog.CatalogGroup
import org.comixedproject.variant.model.catalog.CatalogLink
import org.comixedproject.variant.model.catalog.CatalogPublication

@Composable
internal fun CatalogGroupContent(
  group: CatalogGroup,
  onLinkSelected: (CatalogLink) -> Unit,
  onDownload: (CatalogPublication) -> Unit,
  downloadForPublication: (CatalogPublication) -> DownloadItem?,
  loadCover: suspend (String) -> ByteArray?,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    androidx.compose.material3.Text(
      group.title,
      style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
    )

    group.navigation.forEach { link ->
      CatalogNavigationCard(link = link, onClick = { onLinkSelected(link) })
    }

    group.publications.forEach { publication ->
      CatalogPublicationCard(
        publication = publication,
        download = downloadForPublication(publication),
        loadCover = loadCover,
        onDownload = { onDownload(publication) },
      )
    }
  }
}
