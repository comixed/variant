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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.view.discover.DiscoverScreen
import org.comixedproject.variant.android.view.downloads.DownloadsScreen
import org.comixedproject.variant.android.view.reading.ComicReaderScreen
import org.comixedproject.variant.android.view.settings.CatalogSettingsScreen
import org.comixedproject.variant.model.library.ComicBook

@Composable
fun AppShell() {
  var currentDestination by rememberSaveable { mutableStateOf(AppDestination.LIBRARY) }
  var selectedComic by remember { mutableStateOf<ComicBook?>(null) }
  var initialLibraryLoadComplete by remember { mutableStateOf(false) }
  var splashAnimationComplete by rememberSaveable { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxSize()) {
    NavigationSuiteScaffold(
      navigationSuiteItems = {
        AppDestination.entries.forEach { destination ->
          item(
            icon = {
              Icon(
                imageVector = destination.icon,
                contentDescription = stringResource(destination.label),
              )
            },
            label = { Text(stringResource(destination.label)) },
            selected = currentDestination == destination,
            onClick = { currentDestination = destination },
          )
        }
      }
    ) {
      Scaffold { contentPadding ->
        when (currentDestination) {
          AppDestination.LIBRARY ->
            LibraryScreen(
              onComicSelected = { selectedComic = it },
              onInitialLoadComplete = { initialLibraryLoadComplete = true },
              modifier = Modifier.padding(contentPadding),
            )

          AppDestination.DISCOVER ->
            DiscoverScreen(
              modifier = Modifier.padding(contentPadding),
              onViewDownloads = { currentDestination = AppDestination.DOWNLOADS },
            )

          AppDestination.DOWNLOADS -> DownloadsScreen(modifier = Modifier.padding(contentPadding))

          AppDestination.SETTINGS ->
            CatalogSettingsScreen(modifier = Modifier.padding(contentPadding))

          else ->
            Column(
              modifier = Modifier.fillMaxSize().padding(contentPadding).padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Text(
                text = stringResource(currentDestination.title),
                style = MaterialTheme.typography.headlineMedium,
              )
              Text(
                text = stringResource(currentDestination.description),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 8.dp),
              )
            }
        }
      }
    }

    selectedComic?.let { comic ->
      ComicReaderScreen(
        comic = comic,
        onClose = { selectedComic = null },
        modifier = Modifier.fillMaxSize(),
      )
    }

    if (!initialLibraryLoadComplete || !splashAnimationComplete) {
      SplashScreen(
        modifier = Modifier.fillMaxSize(),
        onAnimationFinished = { splashAnimationComplete = true },
      )
    }
  }
}
