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

package dev.lscythe.app.timbre.feature.settings.sources

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class ServerConnectionWarningTest :
    FunSpec({
        test("stays quiet for https and for a URL still being typed") {
            serverConnectionWarning(
                "https://music.example.com",
                isLegacyAuthEnabled = true,
            ) shouldBe null
            serverConnectionWarning("", isLegacyAuthEnabled = false) shouldBe null
            serverConnectionWarning("htt", isLegacyAuthEnabled = true) shouldBe null
        }

        test("warns that plain http is unencrypted") {
            serverConnectionWarning(
                " HTTP://192.168.1.20:4533",
                isLegacyAuthEnabled = false,
            ) shouldBe ServerConnectionWarning.UnencryptedConnection
        }

        test("warns harder when legacy auth sends the password over plain http") {
            serverConnectionWarning("http://nas.local", isLegacyAuthEnabled = true) shouldBe
                ServerConnectionWarning.PasswordInClearText
        }
    })
