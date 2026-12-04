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

package dev.lscythe.app.timbre.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File
import java.util.Properties

class JvmDatabaseDriverFactory(
    private val databaseFile: File?,
) : DatabaseDriverFactory {
    override fun createDriver(): SqlDriver {
        val url =
            if (databaseFile == null) {
                JdbcSqliteDriver.IN_MEMORY
            } else {
                databaseFile.parentFile?.mkdirs()
                "jdbc:sqlite:${databaseFile.absolutePath}"
            }
        val properties = Properties().apply { put("foreign_keys", "true") }
        return JdbcSqliteDriver(
            url = url,
            properties = properties,
            schema = TimbreDatabase.Schema,
        )
    }

    companion object {
        fun inMemory(): JvmDatabaseDriverFactory = JvmDatabaseDriverFactory(databaseFile = null)
    }
}
