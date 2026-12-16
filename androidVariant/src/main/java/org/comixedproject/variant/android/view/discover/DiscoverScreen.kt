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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.icerock.moko.resources.compose.stringResource
import java.util.Locale
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.download_queued_confirmation
import org.comixedproject.variant.resources.publication_queued_confirmation
import org.comixedproject.variant.viewmodel.CatalogBrowsingViewModel
import org.comixedproject.variant.viewmodel.CatalogSettingsViewModel
import org.comixedproject.variant.viewmodel.DownloadsViewModel
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun DiscoverScreen(onViewDownloads: () -> Unit, modifier: Modifier = Modifier) {
  val settingsViewModel: CatalogSettingsViewModel = koinInject()
  val browsingViewModel: CatalogBrowsingViewModel = koinViewModel()
  val downloadsViewModel: DownloadsViewModel = koinInject()

  val settingsState by settingsViewModel.state.collectAsStateWithLifecycle()
  val browsingState by browsingViewModel.state.collectAsStateWithLifecycle()
  val downloadsState by downloadsViewModel.state.collectAsStateWithLifecycle()

  var selectedConnectionId by rememberSaveable { mutableStateOf<String?>(null) }
  var downloadConfirmation by rememberSaveable { mutableStateOf<String?>(null) }

  val connections = settingsState.connections
  val selectedConnection = connections.firstOrNull { it.configuration.id == selectedConnectionId }

  LaunchedEffect(Unit) { downloadsViewModel.reconcileCompletedDownloads() }

  LaunchedEffect(connections) {
    if (connections.none { it.configuration.id == selectedConnectionId }) {
      selectedConnectionId = connections.firstOrNull()?.configuration?.id
    }
  }

  LaunchedEffect(selectedConnection) {
    if (selectedConnection == null) {
      browsingViewModel.reset()
    } else {
      browsingViewModel.loadCatalog(selectedConnection)
    }
  }

  val publicationQueuedFormat = stringResource(MR.strings.publication_queued_confirmation)
  val genericQueuedConfirmation = stringResource(MR.strings.download_queued_confirmation)

  DiscoverContent(
    connections = connections,
    selectedConnection = selectedConnection,
    state = browsingState,
    downloads = downloadsState.downloads,
    downloadConfirmation = downloadConfirmation,
    onViewDownloads = onViewDownloads,
    onCatalogSelected = { selectedConnectionId = it.configuration.id },
    onLinkSelected = browsingViewModel::followLink,
    onDownload = { publication ->
      selectedConnection?.let { connection ->
        val queued = downloadsViewModel.queueAndStart(connection.configuration.id, publication)
        downloadConfirmation =
          queued?.publication?.title?.let { title ->
            String.format(Locale.getDefault(), publicationQueuedFormat, title)
          } ?: queued?.let { genericQueuedConfirmation }
      }
    },
    downloadError = downloadsState.error,
    onRefresh = browsingViewModel::refresh,
    onBack = browsingViewModel::goBack,
    loadCover = browsingViewModel::loadCover,
    modifier = modifier,
  )
}
