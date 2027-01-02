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

package dev.lscythe.app.timbre.feature.player.lyrics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.lyrics_credit_added_by
import dev.lscythe.app.timbre.core.i18n.lyrics_credit_from
import dev.lscythe.app.timbre.core.model.LyricsCredit
import dev.lscythe.app.timbre.core.model.LyricsSource
import org.jetbrains.compose.resources.stringResource

private const val LRCLIB_URL = "https://lrclib.net"
private val LinkMinHeight = 48.dp

@Composable
internal fun LyricsCreditFooter(source: LyricsSource, credit: LyricsCredit) {
    if (source == LyricsSource.OWN) return
    val pageUrl = if (source == LyricsSource.LRCLIB) LRCLIB_URL else credit.pageUrl
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = TimbreSpacing.Compact)
                .padding(top = TimbreSpacing.Large),
        horizontalAlignment = Alignment.Start,
    ) {
        CreditLink(
            text =
                stringResource(
                    I18nRes.string.lyrics_credit_from,
                    stringResource(source.titleRes),
                ),
            url = pageUrl,
        )
        credit.submitterName?.let { name ->
            CreditLink(
                text = stringResource(I18nRes.string.lyrics_credit_added_by, name),
                url = credit.submitterUrl,
            )
        }
    }
}

@Composable
private fun CreditLink(text: String, url: String?) {
    val uriHandler = LocalUriHandler.current
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textDecoration = if (url == null) null else TextDecoration.Underline,
        modifier =
            if (url == null) {
                Modifier.padding(vertical = TimbreSpacing.Small)
            } else {
                Modifier.clickable(role = Role.Button) {
                        val _ = runCatching { uriHandler.openUri(url) }
                    }
                    .heightIn(min = LinkMinHeight)
                    .padding(vertical = TimbreSpacing.Compact)
            },
    )
}
