/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 */

package org.comixedproject.variant.android.view.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.comixedproject.variant.download.AndroidLibraryStorage
import org.comixedproject.variant.viewmodel.CatalogSettingsViewModel
import org.koin.compose.koinInject

@Composable
fun CatalogSettingsScreen(
  modifier: Modifier = Modifier,
  viewModel: CatalogSettingsViewModel = koinInject(),
  storage: AndroidLibraryStorage = koinInject(),
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val context = LocalContext.current
  var storageLocation by remember(storage) { mutableStateOf(storage.locationDescription()) }

  val folderPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
      if (uri != null) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(uri, flags)
        storage.setLocation(uri)
        storageLocation = storage.locationDescription()
      }
    }

  CatalogSettingsContent(
    modifier = modifier,
    connections = state.connections,
    onSaveConfiguration = viewModel::saveConfiguration,
    onSaveCredentials = viewModel::saveCredentials,
    onRemoveConnection = viewModel::removeConnection,
    storageLocation = storageLocation,
    onChooseStorage = { folderPicker.launch(null) },
  )
}
