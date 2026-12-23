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

package dev.lscythe.app.timbre.architecture

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

private const val CLEARTEXT_ATTRIBUTE = "cleartextTrafficPermitted"

private fun networkSecurityConfig(relativePath: String): Element {
    val file = File(ArchitectureScopes.rootDir, relativePath)
    check(file.exists()) { "Expected network security config at ${file.path}" }
    return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
}

private fun Element.children(tag: String): List<Element> {
    val nodes = getElementsByTagName(tag)
    return List(nodes.length) { index -> nodes.item(index) as Element }
}

class NetworkSecurityArchitectureTest :
    FunSpec({
        val releaseConfig = "app/android/src/main/res/xml/network_security_config.xml"

        test("release network security config leaves cleartext blocking to the app policy") {
            val config = networkSecurityConfig(releaseConfig)
            val baseConfig = config.children("base-config").single()
            baseConfig.getAttribute(CLEARTEXT_ATTRIBUTE) shouldBe "true"
            config.children("domain-config") shouldBe emptyList()
        }

        test("release network security config never trusts user-installed certificates") {
            val userTrustAnchors =
                networkSecurityConfig(releaseConfig).children("certificates").filter { anchor ->
                    anchor.getAttribute("src") == "user"
                }
            userTrustAnchors shouldBe emptyList()
        }
    })
