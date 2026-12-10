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

package org.comixedproject.variant.viewmodel

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.comixedproject.variant.catalog.CatalogRepository
import org.comixedproject.variant.database.CatalogCacheEntry
import org.comixedproject.variant.database.CatalogResponseStore
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.comixedproject.variant.model.catalog.CatalogFeed
import org.comixedproject.variant.model.catalog.CatalogLink
import org.comixedproject.variant.opds.CatalogParser

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogBrowsingViewModelTest {

  @Test
  fun `mock engine completes request under test dispatcher`() = runViewModelTest {
    var requestReceived = false

    val client =
      HttpClient(
        MockEngine {
          requestReceived = true
          respond(
            content = "test",
            status = HttpStatusCode.OK,
            headers = headersOf("Content-Type", "text/plain"),
          )
        }
      )

    val response = client.get(ROOT_URL)

    assertTrue(requestReceived)
    assertEquals(HttpStatusCode.OK, response.status)

    client.close()
  }

  @Test
  fun `loadCatalog loads root feed and clears history`() = runViewModelTest {
    val fixture = createViewModel()

    fixture.viewModel.loadCatalog(fixture.connection)
    advanceUntilIdle()

    val state = fixture.viewModel.state.value

    assertEquals(ROOT_URL, state.currentUrl)
    assertEquals(ROOT_URL, state.feed?.title)
    assertTrue(state.history.isEmpty())
    assertFalse(state.canGoBack)
    assertFalse(state.isLoading)
    assertNull(state.error)

    fixture.client.close()
  }

  @Test
  fun `followLink loads feed and records previous URL`() = runViewModelTest {
    val fixture = createViewModel()

    fixture.viewModel.loadCatalog(fixture.connection)
    advanceUntilIdle()

    fixture.viewModel.followLink(CatalogLink(href = SECOND_URL))
    advanceUntilIdle()

    val state = fixture.viewModel.state.value

    assertEquals(SECOND_URL, state.currentUrl)
    assertEquals(SECOND_URL, state.feed?.title)
    assertEquals(listOf(ROOT_URL), state.history)
    assertTrue(state.canGoBack)
    assertFalse(state.isLoading)
    assertNull(state.error)

    fixture.client.close()
  }

  @Test
  fun `goBack restores previous feed`() = runViewModelTest {
    val fixture = createViewModel()

    fixture.viewModel.loadCatalog(fixture.connection)
    advanceUntilIdle()

    fixture.viewModel.followLink(CatalogLink(href = SECOND_URL))
    advanceUntilIdle()

    fixture.viewModel.goBack()
    advanceUntilIdle()

    val state = fixture.viewModel.state.value

    assertEquals(ROOT_URL, state.currentUrl)
    assertEquals(ROOT_URL, state.feed?.title)
    assertTrue(state.history.isEmpty())
    assertFalse(state.canGoBack)
    assertFalse(state.isLoading)
    assertNull(state.error)

    fixture.client.close()
  }

  @Test
  fun `goBack restores cached feed before starting forced refresh`() = runViewModelTest {
    val fixture = createViewModel()

    fixture.viewModel.loadCatalog(fixture.connection)
    advanceUntilIdle()

    fixture.viewModel.followLink(CatalogLink(href = SECOND_URL))
    advanceUntilIdle()

    fixture.requests.clear()

    fixture.viewModel.goBack()

    // Cached content is restored synchronously, without waiting for the network.
    val restoredState = fixture.viewModel.state.value

    assertEquals(ROOT_URL, restoredState.currentUrl)
    assertEquals(ROOT_URL, restoredState.feed?.title)
    assertTrue(restoredState.history.isEmpty())
    assertFalse(restoredState.isLoading)
    assertNull(restoredState.error)
    assertTrue(fixture.requests.isEmpty())

    // The forced refresh runs asynchronously after restoration.
    advanceUntilIdle()

    assertEquals(listOf(ROOT_URL), fixture.requests)
    assertEquals(ROOT_URL, fixture.viewModel.state.value.feed?.title)

    fixture.client.close()
  }

  @Test
  fun `failed navigation preserves current feed and history`() = runViewModelTest {
    val fixture = createViewModel()

    fixture.viewModel.loadCatalog(fixture.connection)
    advanceUntilIdle()

    fixture.viewModel.followLink(CatalogLink(href = SECOND_URL))
    advanceUntilIdle()

    val previousState = fixture.viewModel.state.value

    fixture.viewModel.followLink(CatalogLink(href = MISSING_URL))
    advanceUntilIdle()

    val state = fixture.viewModel.state.value

    assertEquals(previousState.currentUrl, state.currentUrl)
    assertEquals(previousState.feed, state.feed)
    assertEquals(previousState.history, state.history)
    assertFalse(state.isLoading)
    assertEquals("The catalog request failed (HTTP 404).", state.error)

    fixture.client.close()
  }

  @Test
  fun `failed refresh preserves current feed and history`() = runViewModelTest {
    val fixture = createViewModel()

    fixture.viewModel.loadCatalog(fixture.connection)
    advanceUntilIdle()

    fixture.viewModel.followLink(CatalogLink(href = SECOND_URL))
    advanceUntilIdle()

    val previousState = fixture.viewModel.state.value
    fixture.requestFailure.next = true

    fixture.viewModel.refresh()
    advanceUntilIdle()

    val state = fixture.viewModel.state.value

    assertEquals(previousState.currentUrl, state.currentUrl)
    assertEquals(previousState.feed, state.feed)
    assertEquals(previousState.history, state.history)
    assertFalse(state.isLoading)
    assertEquals("Unable to connect to this catalog.", state.error)

    fixture.client.close()
  }

  @Test
  fun `successful refresh reloads current feed and preserves history`() = runViewModelTest {
    val fixture = createViewModel()

    fixture.viewModel.loadCatalog(fixture.connection)
    advanceUntilIdle()

    fixture.viewModel.followLink(CatalogLink(href = SECOND_URL))
    advanceUntilIdle()

    val previousState = fixture.viewModel.state.value
    fixture.requests.clear()

    fixture.viewModel.refresh()
    advanceUntilIdle()

    val state = fixture.viewModel.state.value

    assertEquals(listOf(SECOND_URL), fixture.requests)
    assertEquals(previousState.currentUrl, state.currentUrl)
    assertEquals(previousState.history, state.history)
    assertEquals(SECOND_URL, state.feed?.title)
    assertFalse(state.isLoading)
    assertNull(state.error)

    fixture.client.close()
  }

  @Test
  fun `followLink rejects templated links`() = runViewModelTest {
    val fixture = createViewModel()

    fixture.viewModel.loadCatalog(fixture.connection)
    advanceUntilIdle()

    fixture.viewModel.followLink(
      CatalogLink(href = "https://example.com/opds/{page}", templated = true)
    )

    val state = fixture.viewModel.state.value

    assertEquals(ROOT_URL, state.currentUrl)
    assertEquals("Templated catalog links are not supported yet.", state.error)

    fixture.client.close()
  }

  @Test
  fun `reset clears browsing state`() = runViewModelTest {
    val fixture = createViewModel()

    fixture.viewModel.loadCatalog(fixture.connection)
    advanceUntilIdle()

    fixture.viewModel.followLink(CatalogLink(href = SECOND_URL))
    advanceUntilIdle()

    fixture.viewModel.reset()

    assertEquals(CatalogBrowsingState(), fixture.viewModel.state.value)

    fixture.client.close()
  }

  @Test
  fun `navigation retains catalog authentication`() = runViewModelTest {
    val fixture = createViewModel()
    val expectedAuthorization = "Basic cmVhZGVyOnNlY3JldA=="

    fixture.viewModel.loadCatalog(fixture.connection)
    advanceUntilIdle()

    fixture.viewModel.followLink(CatalogLink(href = SECOND_URL))
    advanceUntilIdle()

    fixture.viewModel.refresh()
    advanceUntilIdle()

    fixture.viewModel.goBack()
    advanceUntilIdle()

    assertEquals(listOf(ROOT_URL, SECOND_URL, SECOND_URL, ROOT_URL), fixture.requests)
    assertEquals(
      listOf<String?>(
        expectedAuthorization,
        expectedAuthorization,
        expectedAuthorization,
        expectedAuthorization,
      ),
      fixture.authorizations,
    )

    fixture.client.close()
  }

  private fun TestScope.createViewModel(): Fixture {
    val requests = mutableListOf<String>()
    val authorizations = mutableListOf<String?>()
    val requestFailure = RequestFailure()

    val engine =
      MockEngine(
        MockEngineConfig().apply {
          dispatcher = StandardTestDispatcher(testScheduler)

          addHandler { request ->
            val url = request.url.toString()
            requests += url
            authorizations += request.headers[HttpHeaders.Authorization]

            if (requestFailure.next) {
              requestFailure.next = false
              throw IllegalStateException("Simulated network failure")
            }

            val status =
              if (url == MISSING_URL) {
                HttpStatusCode.NotFound
              } else {
                HttpStatusCode.OK
              }

            respond(
              content = url,
              status = status,
              headers = headersOf("Content-Type", "application/octet-stream"),
            )
          }
        }
      )

    val client = HttpClient(engine)

    val parser =
      object : CatalogParser {
        override fun parse(bytes: ByteArray, catalogUrl: String): CatalogFeed {
          return CatalogFeed(title = catalogUrl, href = catalogUrl)
        }
      }

    val connection =
      CatalogConnection(
        configuration = CatalogConfiguration(name = "Test catalog", rootUrl = ROOT_URL),
        credentials = CatalogCredentials(username = "reader", password = "secret"),
      )

    return Fixture(
      connection = connection,
      viewModel =
        CatalogBrowsingViewModel(
          CatalogRepository(client, parser, InMemoryCatalogResponseStore()),
          this,
        ),
      client = client,
      requests = requests,
      authorizations = authorizations,
      requestFailure = requestFailure,
    )
  }

  private data class Fixture(
    val connection: CatalogConnection,
    val viewModel: CatalogBrowsingViewModel,
    val client: HttpClient,
    val requests: MutableList<String>,
    val authorizations: MutableList<String?>,
    val requestFailure: RequestFailure,
  )

  private class RequestFailure {
    var next = false
  }

  private companion object {
    const val ROOT_URL = "https://example.com/opds"
    const val SECOND_URL = "https://example.com/opds/second"
    const val MISSING_URL = "https://example.com/opds/missing"
  }
}

@OptIn(ExperimentalCoroutinesApi::class)
private fun runViewModelTest(block: suspend TestScope.() -> Unit) = runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler))
  try {
    block()
  } finally {
    Dispatchers.resetMain()
  }
}

private class InMemoryCatalogResponseStore : CatalogResponseStore {
  private val entries = mutableMapOf<String, CatalogCacheEntry>()

  override fun find(url: String): CatalogCacheEntry? = entries[url]

  override fun save(entry: CatalogCacheEntry) {
    entries[entry.url] = entry
  }

  override fun delete(url: String) {
    entries.remove(url)
  }

  override fun clear() {
    entries.clear()
  }
}
