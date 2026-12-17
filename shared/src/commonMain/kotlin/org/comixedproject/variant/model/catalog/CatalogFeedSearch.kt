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

package org.comixedproject.variant.model.catalog

object CatalogFeedSearch {
  fun filter(feed: CatalogFeed, searchQuery: String): CatalogFeed {
    val query = searchQuery.trim()

    if (query.isEmpty()) return feed

    val navigation =
      feed.navigation.filter { link -> link.title?.contains(query, ignoreCase = true) == true }

    val groups =
      feed.groups.mapNotNull { group ->
        val groupNavigation =
          group.navigation.filter { link -> link.title?.contains(query, ignoreCase = true) == true }
        val groupPublications = group.publications.filter { it.matches(query) }

        if (groupNavigation.isEmpty() && groupPublications.isEmpty()) {
          null
        } else {
          group.copy(navigation = groupNavigation, publications = groupPublications)
        }
      }

    val publications = feed.publications.filter { it.matches(query) }

    return feed.copy(navigation = navigation, groups = groups, publications = publications)
  }

  private fun CatalogPublication.matches(query: String): Boolean {
    val searchableValues =
      listOfNotNull(title, subtitle, description, published) +
        authors.map { it.name } +
        creators.map { it.name } +
        artists.map { it.name } +
        publishers.map { it.name } +
        series.map { it.name } +
        subjects

    return searchableValues.any { it.contains(query, ignoreCase = true) }
  }
}
