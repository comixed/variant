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

package org.comixedproject.variant.app

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import org.comixedproject.variant.catalog.AndroidCatalogCredentialStore
import org.comixedproject.variant.catalog.CatalogCredentialStore
import org.comixedproject.variant.database.VariantDb
import org.comixedproject.variant.download.AndroidLibraryStorage
import org.comixedproject.variant.download.DownloadFileStore
import org.comixedproject.variant.opds.CatalogParser
import org.comixedproject.variant.opds.ReadiumCatalogParserAdapter
import org.comixedproject.variant.storage.LibraryStorage
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
  single<Settings> { SharedPreferencesSettings(get()) }

  single { AndroidLibraryStorage(context = VariantAppContext.get(), settings = get()) }
  single<DownloadFileStore> { get<AndroidLibraryStorage>() }
  single<LibraryStorage> { get<AndroidLibraryStorage>() }

  single<SqlDriver> { AndroidSqliteDriver(VariantDb.Schema, get(), "VariantDb") }

  single<HttpClient> { HttpClient(Android) { expectSuccess = false } }

  single<CatalogParser> { ReadiumCatalogParserAdapter }

  single<CatalogCredentialStore> { AndroidCatalogCredentialStore(get()) }
}
