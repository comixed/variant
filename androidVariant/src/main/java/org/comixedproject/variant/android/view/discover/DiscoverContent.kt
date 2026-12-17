/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License
 * as published by the Free Software Foundation, either version 3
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

package org.comixedproject.variant.android.view.discover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.download.DownloadItem
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogContributor
import org.comixedproject.variant.model.catalog.CatalogFeed
import org.comixedproject.variant.model.catalog.CatalogGroup
import org.comixedproject.variant.model.catalog.CatalogLink
import org.comixedproject.variant.model.catalog.CatalogPublication
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.discover_add_catalog_description
import org.comixedproject.variant.resources.discover_catalog_label
import org.comixedproject.variant.resources.discover_choose_catalog
import org.comixedproject.variant.resources.discover_go_back
import org.comixedproject.variant.resources.discover_no_catalogs
import org.comixedproject.variant.resources.discover_refresh_catalog
import org.comixedproject.variant.resources.discover_retry
import org.comixedproject.variant.resources.discover_search_placeholder
import org.comixedproject.variant.resources.discover_title
import org.comixedproject.variant.resources.discover_view_downloads
import org.comixedproject.variant.viewmodel.CatalogBrowsingState

@Composable
fun DiscoverContent(
  connections: List<CatalogConnection>,
  selectedConnection: CatalogConnection?,
  state: CatalogBrowsingState,
  downloads: List<DownloadItem>,
  downloadConfirmation: String?,
  onViewDownloads: () -> Unit,
  onCatalogSelected: (CatalogConnection) -> Unit,
  onLinkSelected: (CatalogLink) -> Unit,
  onRefresh: () -> Unit,
  onBack: () -> Unit,
  loadCover: suspend (String) -> ByteArray?,
  onDownload: (CatalogPublication) -> Unit,
  downloadError: String?,
  modifier: Modifier = Modifier,
) {
  var catalogMenuExpanded by remember { mutableStateOf(false) }
  var searchQueries by rememberSaveable { mutableStateOf(emptyMap<String, String>()) }

  val error = state.error
  val feed = state.feed
  val catalogId = selectedConnection?.configuration?.id

  val downloadForPublication: (CatalogPublication) -> DownloadItem? = { publication ->
    downloads.firstOrNull { download ->
      if (download.catalogId != catalogId) {
        return@firstOrNull false
      }

      val publicationIdentifier = publication.identifier?.takeIf { it.isNotBlank() }
      val downloadIdentifier = download.publication.identifier?.takeIf { it.isNotBlank() }

      if (publicationIdentifier != null && downloadIdentifier != null) {
        return@firstOrNull publicationIdentifier == downloadIdentifier
      }

      val publicationHref = publication.href?.takeIf { it.isNotBlank() }
      val downloadHref = download.publication.href?.takeIf { it.isNotBlank() }

      if (publicationHref != null && downloadHref != null) {
        return@firstOrNull publicationHref == downloadHref
      }

      val publicationAcquisitionHrefs =
        publication.acquisitionLinks.mapNotNull { it.href.takeIf(String::isNotBlank) }.toSet()
      val downloadAcquisitionHrefs =
        download.publication.acquisitionLinks
          .mapNotNull { it.href.takeIf(String::isNotBlank) }
          .toSet()

      publicationAcquisitionHrefs.intersect(downloadAcquisitionHrefs).isNotEmpty()
    }
  }

  Column(
    modifier = modifier.fillMaxSize().padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (state.canGoBack) {
        IconButton(onClick = onBack) {
          Icon(
            Icons.Outlined.ArrowBack,
            contentDescription = stringResource(MR.strings.discover_go_back),
          )
        }
      }

      Text(
        text = stringResource(MR.strings.discover_title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.weight(1f),
      )

      if (feed != null) {
        IconButton(onClick = onRefresh, enabled = !state.isLoading) {
          Icon(
            Icons.Outlined.Refresh,
            contentDescription = stringResource(MR.strings.discover_refresh_catalog),
          )
        }
      }
    }

    if (connections.isEmpty()) {
      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            stringResource(MR.strings.discover_no_catalogs),
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            stringResource(MR.strings.discover_add_catalog_description),
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          stringResource(MR.strings.discover_catalog_label),
          style = MaterialTheme.typography.labelLarge,
        )

        OutlinedButton(
          onClick = { catalogMenuExpanded = true },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text =
              selectedConnection?.configuration?.name
                ?: stringResource(MR.strings.discover_choose_catalog),
            modifier = Modifier.weight(1f),
          )
        }

        DropdownMenu(
          expanded = catalogMenuExpanded,
          onDismissRequest = { catalogMenuExpanded = false },
        ) {
          connections.forEach { connection ->
            DropdownMenuItem(
              text = { Text(connection.configuration.name) },
              onClick = {
                catalogMenuExpanded = false
                onCatalogSelected(connection)
              },
            )
          }
        }
      }
    }

    downloadConfirmation?.let { message ->
      Card(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(message, modifier = Modifier.weight(1f))
          Button(onClick = onViewDownloads) {
            Text(stringResource(MR.strings.discover_view_downloads))
          }
        }
      }
    }

    downloadError?.let { Text(it, color = MaterialTheme.colorScheme.error) }

    when {
      connections.isEmpty() -> Unit

      state.isLoading && feed == null -> {
        Spacer(modifier = Modifier.weight(1f))
        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.weight(1f))
      }

      error != null && feed == null -> {
        Column(
          modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(error, color = MaterialTheme.colorScheme.error)
          Button(onClick = onRefresh) { Text(stringResource(MR.strings.discover_retry)) }
        }
      }

      feed == null -> {
        Spacer(modifier = Modifier.weight(1f))
        Text(
          stringResource(MR.strings.discover_choose_catalog),
          modifier = Modifier.align(Alignment.CenterHorizontally),
          style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(modifier = Modifier.weight(1f))
      }

      else -> {
        if (state.isLoading) {
          CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        val searchKey = "$catalogId|${state.currentUrl ?: feed.href}"
        val searchQuery = searchQueries[searchKey].orEmpty()

        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQueries = searchQueries + (searchKey to it) },
          modifier = Modifier.fillMaxWidth(),
          placeholder = { Text(stringResource(MR.strings.discover_search_placeholder)) },
          leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
          singleLine = true,
        )

        Column(
          modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          CatalogFeedContent(
            feed = feed,
            searchQuery = searchQuery,
            onLinkSelected = onLinkSelected,
            onDownload = onDownload,
            downloadForPublication = downloadForPublication,
            loadCover = loadCover,
          )
        }
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 600, heightDp = 900)
@Composable
private fun DiscoverContentPreview() {
  val connection =
    CatalogConnection(
      configuration =
        CatalogConfiguration(name = "Example Comics", rootUrl = "https://example.com/opds")
    )

  val feed =
    CatalogFeed(
      title = "Featured Comics",
      href = "https://example.com/opds",
      navigation =
        listOf(
          CatalogLink(href = "https://example.com/new", title = "New Releases"),
          CatalogLink(href = "https://example.com/popular", title = "Popular"),
        ),
      groups =
        listOf(
          CatalogGroup(
            title = "Staff Picks",
            publications =
              listOf(
                CatalogPublication(
                  title = "The Amazing Adventures",
                  authors = listOf(CatalogContributor(name = "A. Author")),
                  published = "2026",
                  description = "A sample comic publication.",
                )
              ),
          )
        ),
      publications =
        listOf(
          CatalogPublication(
            title = "Another World",
            authors = listOf(CatalogContributor(name = "B. Creator")),
            published = "2025",
          )
        ),
    )

  VariantTheme {
    DiscoverContent(
      connections = listOf(connection),
      selectedConnection = connection,
      state = CatalogBrowsingState(feed = feed),
      downloads = emptyList(),
      downloadConfirmation = null,
      onViewDownloads = {},
      onCatalogSelected = {},
      onLinkSelected = {},
      onRefresh = {},
      onBack = {},
      loadCover = { null },
      onDownload = {},
      downloadError = null,
    )
  }
}
