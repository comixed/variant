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

package org.comixedproject.variant.catalog

sealed class CatalogLoadException(message: String, cause: Throwable? = null) :
  Exception(message, cause)

class CatalogNetworkException(val catalogUrl: String, cause: Throwable) :
  CatalogLoadException("Unable to retrieve catalog: $catalogUrl", cause)

class CatalogHttpException(val catalogUrl: String, val statusCode: Int) :
  CatalogLoadException("Catalog request failed with HTTP status $statusCode: $catalogUrl")

class InvalidCatalogException(val catalogUrl: String, cause: Throwable? = null) :
  CatalogLoadException("The response is not a valid OPDS catalog: $catalogUrl", cause)
