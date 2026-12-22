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

package dev.lscythe.app.timbre.core.model

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class PlainHttpPolicyTest :
    FunSpec({
        fun atHome(url: String) = plainHttpAvailability(url, PlainHttpPolicy.HOME_NETWORK)

        test("allows home network addresses under the home network policy") {
            listOf(
                    "http://localhost:4533",
                    "http://nas.local",
                    "http://nas.lan/music",
                    "http://127.0.0.1",
                    "http://127.8.9.1",
                    "http://10.0.0.1:4533",
                    "http://172.16.0.1",
                    "http://172.31.255.255",
                    "http://192.168.1.40:4533",
                    "HTTP://NAS.LOCAL",
                    "  http://192.168.1.40  ",
                )
                .forEach { url -> atHome(url) shouldBe PlainHttpAvailability.CAN_ALLOW }
        }

        test("refuses addresses that only look like the home network") {
            listOf(
                    "http://demo.navidrome.org",
                    "http://172.15.0.1",
                    "http://172.32.0.1",
                    "http://192.169.0.1",
                    "http://10.0.0.1.evil.com",
                    "http://10.0.0.1.5",
                    "http://10.0.0.256",
                    "http://10.0.0",
                    "http://10.0.0.+1",
                    "http://010.0.0.1",
                    "http://192.168.1.1@evil.com",
                    "http://evil.com?x=@192.168.1.1",
                    "http://evil.com#@192.168.1.1",
                    "http://evil.com\\@192.168.1.1",
                    "HTTP://evil.com",
                )
                .forEach { url -> atHome(url) shouldBe PlainHttpAvailability.BLOCKED_BY_POLICY }
        }

        test("never needs plain HTTP for https addresses") {
            PlainHttpPolicy.entries.forEach { policy ->
                plainHttpAvailability("https://demo.navidrome.org", policy) shouldBe
                    PlainHttpAvailability.NOT_NEEDED
                plainHttpAvailability("HTTPS://192.168.1.1", policy) shouldBe
                    PlainHttpAvailability.NOT_NEEDED
            }
        }

        test("applies the never and any server policies to every plain HTTP address") {
            plainHttpAvailability("http://10.0.0.2", PlainHttpPolicy.NEVER) shouldBe
                PlainHttpAvailability.BLOCKED_BY_POLICY
            plainHttpAvailability("http://demo.navidrome.org", PlainHttpPolicy.ANY_SERVER) shouldBe
                PlainHttpAvailability.CAN_ALLOW
        }

        test("reads the host an address connects to") {
            hostOfUrl("http://192.168.1.1@Evil.com:80/path") shouldBe "evil.com"
            hostOfUrl("http://evil.com?x=@192.168.1.1") shouldBe "evil.com"
            hostOfUrl("http://evil.com#@192.168.1.1") shouldBe "evil.com"
            hostOfUrl("http://evil.com\\@192.168.1.1") shouldBe "evil.com"
            hostOfUrl("http://user:pass@[::1]:4533/rest") shouldBe "::1"
        }
    })
