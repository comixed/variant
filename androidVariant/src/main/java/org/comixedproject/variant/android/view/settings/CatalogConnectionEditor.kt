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

package org.comixedproject.variant.android.view.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import org.comixedproject.variant.android.VariantTheme
import org.comixedproject.variant.model.catalog.CatalogConfiguration
import org.comixedproject.variant.model.catalog.CatalogConnection
import org.comixedproject.variant.model.catalog.CatalogCredentials
import org.comixedproject.variant.resources.MR
import org.comixedproject.variant.resources.connection_cancel
import org.comixedproject.variant.resources.connection_catalog_url
import org.comixedproject.variant.resources.connection_credentials_required_error
import org.comixedproject.variant.resources.connection_name
import org.comixedproject.variant.resources.connection_new_password_keep_current
import org.comixedproject.variant.resources.connection_optional_credentials
import org.comixedproject.variant.resources.connection_password
import org.comixedproject.variant.resources.connection_remove_saved_credentials
import org.comixedproject.variant.resources.connection_required_fields_error
import org.comixedproject.variant.resources.connection_save
import org.comixedproject.variant.resources.connection_username
import org.comixedproject.variant.resources.connection_username_change_password_error
import org.comixedproject.variant.resources.settings_add_catalog
import org.comixedproject.variant.resources.settings_edit_catalog

@Composable
fun CatalogConnectionEditor(
  connection: CatalogConnection? = null,
  onDismiss: () -> Unit,
  onSave: (CatalogConfiguration, CatalogCredentials?) -> Unit,
  onRemoveCredentials: (() -> Unit)? = null,
) {
  var name by
    rememberSaveable(connection?.configuration?.id) {
      mutableStateOf(connection?.configuration?.name.orEmpty())
    }
  var rootUrl by
    rememberSaveable(connection?.configuration?.id) {
      mutableStateOf(connection?.configuration?.rootUrl.orEmpty())
    }
  var username by
    rememberSaveable(connection?.configuration?.id) {
      mutableStateOf(connection?.credentials?.username.orEmpty())
    }
  var password by rememberSaveable(connection?.configuration?.id) { mutableStateOf("") }
  var error by rememberSaveable(connection?.configuration?.id) { mutableStateOf<String?>(null) }

  val title =
    stringResource(
      if (connection == null) MR.strings.settings_add_catalog else MR.strings.settings_edit_catalog
    )
  val nameLabel = stringResource(MR.strings.connection_name)
  val catalogUrlLabel = stringResource(MR.strings.connection_catalog_url)
  val optionalCredentialsLabel = stringResource(MR.strings.connection_optional_credentials)
  val usernameLabel = stringResource(MR.strings.connection_username)
  val passwordLabel = stringResource(MR.strings.connection_password)
  val newPasswordLabel = stringResource(MR.strings.connection_new_password_keep_current)
  val removeCredentialsLabel = stringResource(MR.strings.connection_remove_saved_credentials)
  val saveLabel = stringResource(MR.strings.connection_save)
  val cancelLabel = stringResource(MR.strings.connection_cancel)
  val requiredFieldsError = stringResource(MR.strings.connection_required_fields_error)
  val credentialsRequiredError = stringResource(MR.strings.connection_credentials_required_error)
  val usernameChangePasswordError =
    stringResource(MR.strings.connection_username_change_password_error)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(nameLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = rootUrl,
          onValueChange = { rootUrl = it },
          label = { Text(catalogUrlLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(optionalCredentialsLabel, style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
          value = username,
          onValueChange = { username = it },
          label = { Text(usernameLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = {
            Text(if (connection?.credentials != null) newPasswordLabel else passwordLabel)
          },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          modifier = Modifier.fillMaxWidth(),
        )
        if (connection?.credentials != null && onRemoveCredentials != null) {
          TextButton(onClick = onRemoveCredentials) { Text(removeCredentialsLabel) }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          val cleanName = name.trim()
          val cleanUrl = rootUrl.trim()
          val cleanUsername = username.trim()

          val existingCredentials = connection?.credentials

          when {
            cleanName.isEmpty() || cleanUrl.isEmpty() -> error = requiredFieldsError

            (cleanUsername.isEmpty() && password.isNotEmpty()) ||
              (existingCredentials == null && cleanUsername.isNotEmpty() && password.isEmpty()) ->
              error = credentialsRequiredError

            existingCredentials != null &&
              password.isEmpty() &&
              cleanUsername != existingCredentials.username -> error = usernameChangePasswordError

            else -> {
              val configuration =
                CatalogConfiguration(
                  id =
                    connection?.configuration?.id
                      ?: CatalogConfiguration(name = cleanName, rootUrl = cleanUrl).id,
                  name = cleanName,
                  rootUrl = cleanUrl,
                )
              val credentials =
                if (cleanUsername.isNotEmpty() && password.isNotEmpty()) {
                  CatalogCredentials(cleanUsername, password)
                } else {
                  null
                }
              onSave(configuration, credentials)
            }
          }
        }
      ) {
        Text(saveLabel)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(cancelLabel) } },
  )
}

@Composable
@Preview
fun CatalogConnectionEditorPreview() {
  VariantTheme { CatalogConnectionEditor(onDismiss = {}, onSave = { _, _ -> }) }
}
