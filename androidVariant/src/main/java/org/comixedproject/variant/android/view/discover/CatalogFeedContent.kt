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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.download.DownloadItem
import org.comixedproject.variant.model.catalog.CatalogFeed
import org.comixedproject.variant.model.catalog.CatalogFeedSearch
import org.comixedproject.variant.model.catalog.CatalogLink
import org.comixedproject.variant.model.catalog.CatalogPublication
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.catalog_browse
import org.comixedproject.variant.resources.catalog_no_browseable_entries
import org.comixedproject.variant.resources.catalog_publications
import org.comixedproject.variant.resources.discover_search_no_results

@Composable
internal fun CatalogFeedContent(
  feed: CatalogFeed,
  searchQuery: String = "",
  onLinkSelected: (CatalogLink) -> Unit,
  onDownload: (CatalogPublication) -> Unit,
  downloadForPublication: (CatalogPublication) -> DownloadItem?,
  loadCover: suspend (String) -> ByteArray?,
) {
  val filteredFeed = CatalogFeedSearch.filter(feed, searchQuery)
  val hasEntries =
    filteredFeed.navigation.isNotEmpty() ||
      filteredFeed.groups.isNotEmpty() ||
      filteredFeed.publications.isNotEmpty()

  Text(filteredFeed.title, style = MaterialTheme.typography.titleLarge)

  if (filteredFeed.navigation.isNotEmpty()) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(stringResource(MR.strings.catalog_browse), style = MaterialTheme.typography.titleMedium)
      filteredFeed.navigation.forEach { link ->
        CatalogNavigationCard(link = link, onClick = { onLinkSelected(link) })
      }
    }
  }

  filteredFeed.groups.forEach { group ->
    CatalogGroupContent(
      group = group,
      onLinkSelected = onLinkSelected,
      onDownload = onDownload,
      downloadForPublication = downloadForPublication,
      loadCover = loadCover,
    )
  }

  if (filteredFeed.publications.isNotEmpty()) {
    Text(
      stringResource(MR.strings.catalog_publications),
      style = MaterialTheme.typography.titleMedium,
    )
    filteredFeed.publications.forEach { publication ->
      CatalogPublicationCard(
        publication = publication,
        download = downloadForPublication(publication),
        loadCover = loadCover,
        onDownload = { onDownload(publication) },
      )
    }
  }

  if (!hasEntries) {
    Text(
      stringResource(
        if (searchQuery.isBlank()) {
          MR.strings.catalog_no_browseable_entries
        } else {
          MR.strings.discover_search_no_results
        }
      )
    )
  }
}
