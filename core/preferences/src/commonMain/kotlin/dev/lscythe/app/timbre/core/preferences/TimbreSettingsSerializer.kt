/*
 * Copyright (C) 2026 Lscythe
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package dev.lscythe.app.timbre.core.preferences

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.okio.OkioSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okio.BufferedSink
import okio.BufferedSource

internal object TimbreSettingsSerializer : OkioSerializer<TimbreSettings> {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }

    override val defaultValue: TimbreSettings = TimbreSettings()

    override suspend fun readFrom(source: BufferedSource): TimbreSettings {
        val raw = source.readUtf8()
        if (raw.isBlank()) {
            return defaultValue
        }
        return try {
            json.decodeFromString(TimbreSettingsDto.serializer(), raw).toDomain()
        } catch (exception: SerializationException) {
            throw CorruptionException("Unable to decode TimbreSettings JSON", exception)
        }
    }

    @Suppress("MissingUseCall")
    override suspend fun writeTo(t: TimbreSettings, sink: BufferedSink) {
        sink.writeUtf8(json.encodeToString(TimbreSettingsDto.serializer(), t.toDto()))
    }
}
