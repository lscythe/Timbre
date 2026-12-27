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

package dev.lscythe.app.timbre.feature.search.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.search_retry
import dev.lscythe.app.timbre.core.i18n.search_source_offline_subtitle
import dev.lscythe.app.timbre.core.i18n.search_source_offline_subtitle_radio
import dev.lscythe.app.timbre.core.i18n.search_source_offline_title
import dev.lscythe.app.timbre.feature.search.SearchSourceStatusUi
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private val BannerShape = RoundedCornerShape(20.dp)
private val RetryHeight = 36.dp

@Composable
internal fun SearchOfflineBanner(
    offlineSources: ImmutableList<SearchSourceStatusUi>,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val offlineSource = offlineSources.first()
    val subtitle =
        if (isOnlyRadioOffline(offlineSources)) {
            I18nRes.string.search_source_offline_subtitle_radio
        } else {
            I18nRes.string.search_source_offline_subtitle
        }
    Surface(
        shape = BannerShape,
        color = searchHeroSurfaceColor(),
        contentColor = Color.White,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SearchBlinkingDot()
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text =
                        stringResource(
                            I18nRes.string.search_source_offline_title,
                            offlineSource.label.asString(),
                        ),
                    style =
                        MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(subtitle),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = SearchDarkSubtleText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            RetryPill(onClick = onRetryClick)
        }
    }
}

@Composable
private fun RetryPill(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White,
        contentColor = SearchDarkInk,
    ) {
        Box(
            modifier = Modifier.height(RetryHeight).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(I18nRes.string.search_retry),
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
            )
        }
    }
}
