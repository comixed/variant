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

package org.comixedproject.variant.android.view.downloads

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.comixedproject.variant.viewmodel.DownloadsViewModel
import org.koin.compose.koinInject

@Composable
fun DownloadsScreen(modifier: Modifier = Modifier) {
  val viewModel: DownloadsViewModel = koinInject()
  val state = viewModel.state.collectAsStateWithLifecycle()

  DownloadsContent(
    state = state.value,
    onRefresh = viewModel::refresh,
    onStart = viewModel::start,
    onCancel = viewModel::cancel,
    onRemove = viewModel::remove,
    modifier = modifier,
  )
}
