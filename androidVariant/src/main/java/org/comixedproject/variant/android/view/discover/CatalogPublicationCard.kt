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

package org.comixedproject.variant.android.view.discover

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.catalog.CatalogContributor
import org.comixedproject.variant.model.catalog.CatalogPublication

@Composable
fun CatalogPublicationCard(
  publication: CatalogPublication,
  loadCover: suspend (String) -> ByteArray?,
  modifier: Modifier = Modifier,
) {
  val coverUrl = publication.coverUrl
  val coverImage =
    produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, coverUrl) {
        value =
          coverUrl?.let { url ->
            runCatching {
                loadCover(url)?.let { bytes ->
                  BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }
              }
              .getOrNull()
          }
      }
      .value
  Card(modifier = modifier.fillMaxWidth()) {
    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
      if (coverImage != null) {
        Image(
          bitmap = coverImage,
          contentDescription = publication.title?.let { "Cover of $it" } ?: "Publication cover",
          modifier = Modifier.width(88.dp).height(132.dp),
          contentScale = ContentScale.Fit,
        )
      } else {
        Icon(
          imageVector = Icons.Outlined.BrokenImage,
          contentDescription = "Cover unavailable",
          modifier = Modifier.width(88.dp).height(132.dp).padding(24.dp),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = publication.title ?: "Untitled publication",
          style = MaterialTheme.typography.titleMedium,
        )

        publication.subtitle?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium) }

        val contributors =
          (publication.authors + publication.creators + publication.artists).distinctBy { it.name }

        if (contributors.isNotEmpty()) {
          Text(
            text = contributors.joinToString { it.name },
            style = MaterialTheme.typography.bodySmall,
          )
        }

        publication.published?.let { Text(text = it, style = MaterialTheme.typography.bodySmall) }

        publication.description?.let {
          Text(text = it, style = MaterialTheme.typography.bodySmall, maxLines = 4)
        }
      }
    }
  }
}

@Preview
@Composable
private fun CatalogPublicationCardPreview() {
  VariantTheme {
    CatalogPublicationCard(
      CatalogPublication(
        title = "The Amazing Adventures",
        subtitle = "Volume One",
        authors = listOf(CatalogContributor(name = "A. Author")),
        published = "2026",
        description = "An exciting collection of comic book adventures.",
      ),
      loadCover = { null },
      modifier = Modifier.padding(16.dp),
    )
  }
}
