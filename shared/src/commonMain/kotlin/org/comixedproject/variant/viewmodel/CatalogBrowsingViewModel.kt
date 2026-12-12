/*
 * Variant - A digital comic book reading application for the iPad and Android tablets.
 * Copyright (C) 2026, The ComiXed Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License
 * as published by the Free Software Foundation, either version 3 of the License,
 * or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

package org.comixedproject.variant.viewmodel

import com.rickclephas.kmp.nativecoroutines.NativeCoroutinesState
import com.rickclephas.kmp.observableviewmodel.MutableStateFlow
import com.rickclephas.kmp.observableviewmodel.ViewModel
import com.rickclephas.kmp.observableviewmodel.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.comixedproject.variant.catalog.CatalogHttpException
import org.comixedproject.variant.catalog.CatalogNetworkException
import org.comixedproject.variant.catalog.CatalogRepository
import org.comixedproject.variant.catalog.InvalidCatalogException
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogLink

private const val TAG = "CatalogBrowsingViewModel"

class CatalogBrowsingViewModel(private val catalogRepository: CatalogRepository) : ViewModel() {

  private val _state = MutableStateFlow(viewModelScope, CatalogBrowsingState())

  @NativeCoroutinesState val state: StateFlow<CatalogBrowsingState> = _state.asStateFlow()

  private var loadJob: Job? = null
  private var activeConnection: CatalogConnection? = null

  fun loadCatalog(connection: CatalogConnection) {
    activeConnection = connection
    navigate(connection.configuration.rootUrl, Navigation.Root)
  }

  fun refresh() {
    val url = _state.value.currentUrl ?: return
    navigate(url, Navigation.Refresh)
  }

  suspend fun loadCover(imageUrl: String): ByteArray? {
    val connection = activeConnection ?: return null

    return try {
      catalogRepository.loadCover(connection, imageUrl)
    } catch (exception: CancellationException) {
      throw exception
    } catch (exception: Exception) {
      org.comixedproject.variant.platform.Log.error(
        TAG,
        "Failed to load catalog cover: ${exception.message}",
      )
      null
    }
  }

  fun followLink(link: CatalogLink) {
    if (link.templated) {
      _state.value = _state.value.copy(error = "Templated catalog links are not supported yet.")
      return
    }

    navigate(link.href, Navigation.Forward)
  }

  fun goBack() {
    val currentState = _state.value
    if (currentState.history.isEmpty()) return

    val previousUrl = currentState.history.last()
    val previousFeed = catalogRepository.loadCachedCatalog(previousUrl)

    if (previousFeed == null) {
      navigate(previousUrl, Navigation.Back)
      return
    }

    loadJob?.cancel()

    val newHistory = currentState.history.dropLast(1)
    _state.value =
      currentState.copy(
        currentUrl = previousUrl,
        feed = previousFeed,
        history = newHistory,
        isLoading = false,
        error = null,
      )

    refreshInBackground(previousUrl)
  }

  fun reset() {
    loadJob?.cancel()
    loadJob = null
    activeConnection = null
    _state.value = CatalogBrowsingState()
  }

  private fun refreshInBackground(url: String) {
    val connection = activeConnection ?: return
    loadJob =
      viewModelScope.launch {
        try {
          val feed = catalogRepository.loadCatalog(connection, url, forceRefresh = true)
          currentCoroutineContext().ensureActive()

          val currentState = _state.value
          if (currentState.currentUrl == url) {
            _state.value = currentState.copy(feed = feed, error = null)
          }
        } catch (exception: CancellationException) {
          throw exception
        } catch (exception: Exception) {
          // Keep the cached feed visible if the background refresh fails.
        }
      }
  }

  private fun navigate(url: String, navigation: Navigation) {
    val connection = activeConnection ?: return
    loadJob?.cancel()

    loadJob =
      viewModelScope.launch {
        _state.value = _state.value.copy(isLoading = true, error = null)

        try {
          val feed =
            catalogRepository.loadCatalog(
              connection,
              url,
              forceRefresh = navigation == Navigation.Refresh,
            )
          currentCoroutineContext().ensureActive()

          val previousState = _state.value
          val newHistory =
            when (navigation) {
              Navigation.Root -> emptyList()
              Navigation.Forward -> previousState.history + listOfNotNull(previousState.currentUrl)

              Navigation.Back -> previousState.history.dropLast(1)
              Navigation.Refresh -> previousState.history
            }

          _state.value =
            previousState.copy(
              currentUrl = url,
              feed = feed,
              history = newHistory,
              isLoading = false,
              error = null,
            )
        } catch (exception: CancellationException) {
          throw exception
        } catch (exception: Exception) {
          currentCoroutineContext().ensureActive()

          _state.value = _state.value.copy(isLoading = false, error = exception.toUserMessage())
        }
      }
  }

  private fun Exception.toUserMessage(): String =
    when (this) {
      is CatalogNetworkException -> "Unable to connect to this catalog."
      is CatalogHttpException -> "The catalog request failed (HTTP $statusCode)."
      is InvalidCatalogException -> "The response is not a valid OPDS catalog."
      else -> message ?: "Unable to load the catalog."
    }

  private enum class Navigation {
    Root,
    Forward,
    Back,
    Refresh,
  }
}
