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

package dev.lscythe.app.timbre.feature.home.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.home_cd_search
import dev.lscythe.app.timbre.core.i18n.home_title_timbre
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.navigation.sharedSearchBar
import dev.lscythe.app.timbre.core.resources.icons.Search
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.domain.library.curation.TimeOfDayBucket
import dev.lscythe.app.timbre.feature.home.greetingText
import org.jetbrains.compose.resources.stringResource

private val SearchButtonSize = 48.dp
private val SearchIconSize = 20.dp

/**
 * Top Home header with time-of-day Space Mono eyebrow, Doto `TIMBRE` wordmark, and search button.
 */
@Composable
internal fun HomeHeaderSection(
    timeOfDay: TimeOfDayBucket,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = HomeHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = timeOfDay.greetingText().asString(),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.8.sp),
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(I18nRes.string.home_title_timbre),
                style =
                    MaterialTheme.typography.displayMedium.copy(
                        fontSize = 36.sp,
                        lineHeight = 40.sp,
                        letterSpacing = 1.5.sp,
                    ),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(
            onClick = onSearchClick,
            shape = CircleShape,
            color = colorScheme.surfaceContainerHigh,
            contentColor = colorScheme.onSurface,
            modifier = Modifier.sharedSearchBar(sharedTransitionHost).size(SearchButtonSize),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                PixelIcon(
                    imageVector = TimbreIcons.Search,
                    contentDescription = stringResource(I18nRes.string.home_cd_search),
                    tint = colorScheme.onSurface,
                    modifier = Modifier.size(SearchIconSize),
                )
            }
        }
    }
}
