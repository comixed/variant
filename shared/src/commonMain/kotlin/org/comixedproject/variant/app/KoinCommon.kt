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

import org.comixedproject.variant.catalog.CatalogConfigurationRepository
import org.comixedproject.variant.catalog.CatalogConnectionService
import org.comixedproject.variant.catalog.CatalogRepository
import org.comixedproject.variant.database.CatalogCache
import org.comixedproject.variant.database.CatalogResponseStore
import org.comixedproject.variant.database.SqlDelightDownloadRecordStore
import org.comixedproject.variant.download.DownloadRecordStore
import org.comixedproject.variant.download.DownloadService
import org.comixedproject.variant.model.library.LibraryGroupingRepository
import org.comixedproject.variant.viewmodel.CatalogBrowsingViewModel
import org.comixedproject.variant.viewmodel.CatalogSettingsViewModel
import org.comixedproject.variant.viewmodel.DownloadsViewModel
import org.comixedproject.variant.viewmodel.LibraryViewModel
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module

object Modules {
  val core = module {
    single<CatalogResponseStore> { CatalogCache(get()) }
    single<DownloadRecordStore> { SqlDelightDownloadRecordStore(get()) }
    factory { DownloadService(get(), get(), get(), get()) }
  }

  val repositories = module {
    single { LibraryGroupingRepository(get()) }
    single { CatalogConfigurationRepository(get()) }
    single { CatalogConnectionService(get(), get()) }
    factory { CatalogRepository(get(), get(), get()) }
  }

  val viewModels = module {
    single { DownloadsViewModel(get()) }
    factory { CatalogBrowsingViewModel(get()) }
    factory { CatalogSettingsViewModel(get()) }
    factory { LibraryViewModel() }
  }
}

expect val platformModule: Module

fun initKoin(
  appModule: Module = module {},
  coreModule: Module = Modules.core,
  repositoriesModule: Module = Modules.repositories,
  viewModelsModule: Module = Modules.viewModels,
): KoinApplication = startKoin {
  modules(appModule, coreModule, repositoriesModule, viewModelsModule, platformModule)
}
