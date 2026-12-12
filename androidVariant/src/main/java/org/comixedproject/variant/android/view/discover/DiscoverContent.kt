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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogContributor
import org.comixedproject.variant.model.catalog.CatalogFeed
import org.comixedproject.variant.model.catalog.CatalogGroup
import org.comixedproject.variant.model.catalog.CatalogLink
import org.comixedproject.variant.model.catalog.CatalogPublication
import org.comixedproject.variant.viewmodel.CatalogBrowsingState

@Composable
fun DiscoverContent(
  connections: List<CatalogConnection>,
  selectedConnection: CatalogConnection?,
  state: CatalogBrowsingState,
  onCatalogSelected: (CatalogConnection) -> Unit,
  onLinkSelected: (CatalogLink) -> Unit,
  onRefresh: () -> Unit,
  onBack: () -> Unit,
  loadCover: suspend (String) -> ByteArray?,
  modifier: Modifier = Modifier,
) {
  var catalogMenuExpanded by remember { mutableStateOf(false) }
  val error = state.error
  val feed = state.feed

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
          Icon(Icons.Outlined.ArrowBack, contentDescription = "Go back")
        }
      }

      Text(
        text = "Discover",
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.weight(1f),
      )

      if (feed != null) {
        IconButton(onClick = onRefresh, enabled = !state.isLoading) {
          Icon(Icons.Outlined.Refresh, contentDescription = "Refresh catalog")
        }
      }
    }

    if (connections.isEmpty()) {
      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("No catalogs configured", style = MaterialTheme.typography.titleMedium)
          Text(
            "Add an OPDS catalog in Settings to browse its publications.",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Catalog", style = MaterialTheme.typography.labelLarge)

        OutlinedButton(
          onClick = { catalogMenuExpanded = true },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = selectedConnection?.configuration?.name ?: "Choose a catalog",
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
          Button(onClick = onRefresh) { Text("Retry") }
        }
      }

      feed == null -> {
        Spacer(modifier = Modifier.weight(1f))
        Text(
          "Choose a catalog to start browsing.",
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

        Column(
          modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          CatalogFeedContent(feed = feed, onLinkSelected = onLinkSelected, loadCover = loadCover)
        }
      }
    }
  }
}

@Composable
private fun CatalogFeedContent(
  feed: CatalogFeed,
  onLinkSelected: (CatalogLink) -> Unit,
  loadCover: suspend (String) -> ByteArray?,
) {
  Text(feed.title, style = MaterialTheme.typography.titleLarge)

  if (feed.navigation.isNotEmpty()) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("Browse", style = MaterialTheme.typography.titleMedium)
      feed.navigation.forEach { link ->
        CatalogNavigationCard(link = link, onClick = { onLinkSelected(link) })
      }
    }
  }

  feed.groups.forEach { group ->
    CatalogGroupContent(group = group, onLinkSelected = onLinkSelected, loadCover = loadCover)
  }

  if (feed.publications.isNotEmpty()) {
    Text("Publications", style = MaterialTheme.typography.titleMedium)
    feed.publications.forEach { publication ->
      CatalogPublicationCard(publication = publication, loadCover = loadCover)
    }
  }

  if (feed.navigation.isEmpty() && feed.groups.isEmpty() && feed.publications.isEmpty()) {
    Text("This catalog contains no browseable entries.")
  }
}

@Composable
private fun CatalogGroupContent(
  group: CatalogGroup,
  onLinkSelected: (CatalogLink) -> Unit,
  loadCover: suspend (String) -> ByteArray?,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(group.title, style = MaterialTheme.typography.titleMedium)

    group.navigation.forEach { link ->
      CatalogNavigationCard(link = link, onClick = { onLinkSelected(link) })
    }

    group.publications.forEach { publication ->
      CatalogPublicationCard(publication = publication, loadCover = loadCover)
    }
  }
}

@Composable
private fun CatalogNavigationCard(link: CatalogLink, onClick: () -> Unit) {
  OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
    Text(text = link.title ?: link.href, modifier = Modifier.weight(1f))
  }
}

@Preview(showBackground = true, widthDp = 600, heightDp = 900)
@Composable
private fun DiscoverContentPreview() {
  val connection =
    CatalogConnection(
      configuration =
        org.comixedproject.variant.model.catalog.CatalogConfiguration(
          name = "Example Comics",
          rootUrl = "https://example.com/opds",
        )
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
      onCatalogSelected = {},
      onLinkSelected = {},
      onRefresh = {},
      onBack = {},
      loadCover = { null },
    )
  }
}
