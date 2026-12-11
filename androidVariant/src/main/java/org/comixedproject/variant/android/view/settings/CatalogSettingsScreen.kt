/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package org.comixedproject.variant.android.view.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.comixedproject.variant.viewmodel.CatalogSettingsViewModel
import org.koin.compose.koinInject

@Composable
fun CatalogSettingsScreen(
  modifier: Modifier = Modifier,
  viewModel: CatalogSettingsViewModel = koinInject(),
) {
  val state by viewModel.state.collectAsStateWithLifecycle()

  CatalogSettingsContent(
    modifier = modifier,
    connections = state.connections,
    onSaveConfiguration = viewModel::saveConfiguration,
    onSaveCredentials = viewModel::saveCredentials,
    onRemoveConnection = viewModel::removeConnection,
  )
}
