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

package org.comixedproject.variant.test

import com.russhwolf.settings.Settings

class InMemorySettings : Settings {
  private val values = mutableMapOf<String, Any>()

  override val keys: Set<String>
    get() = values.keys.toSet()

  override val size: Int
    get() = values.size

  override fun clear() {
    values.clear()
  }

  override fun remove(key: String) {
    values.remove(key)
  }

  override fun hasKey(key: String): Boolean = values.containsKey(key)

  override fun putInt(key: String, value: Int) {
    values[key] = value
  }

  override fun getInt(key: String, defaultValue: Int): Int = values[key] as? Int ?: defaultValue

  override fun getIntOrNull(key: String): Int? = values[key] as? Int

  override fun putLong(key: String, value: Long) {
    values[key] = value
  }

  override fun getLong(key: String, defaultValue: Long): Long = values[key] as? Long ?: defaultValue

  override fun getLongOrNull(key: String): Long? = values[key] as? Long

  override fun putString(key: String, value: String) {
    values[key] = value
  }

  override fun getString(key: String, defaultValue: String): String =
    values[key] as? String ?: defaultValue

  override fun getStringOrNull(key: String): String? = values[key] as? String

  override fun putFloat(key: String, value: Float) {
    values[key] = value
  }

  override fun getFloat(key: String, defaultValue: Float): Float =
    values[key] as? Float ?: defaultValue

  override fun getFloatOrNull(key: String): Float? = values[key] as? Float

  override fun putDouble(key: String, value: Double) {
    values[key] = value
  }

  override fun getDouble(key: String, defaultValue: Double): Double =
    values[key] as? Double ?: defaultValue

  override fun getDoubleOrNull(key: String): Double? = values[key] as? Double

  override fun putBoolean(key: String, value: Boolean) {
    values[key] = value
  }

  override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
    values[key] as? Boolean ?: defaultValue

  override fun getBooleanOrNull(key: String): Boolean? = values[key] as? Boolean
}
