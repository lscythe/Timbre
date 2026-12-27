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

package dev.lscythe.app.timbre.feature.settings.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.sheet.SheetCloseButton
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreBottomSheet
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreDarkColorScheme
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.settings_bento_radio_home_eyebrow
import dev.lscythe.app.timbre.core.i18n.settings_radio_home_badge
import dev.lscythe.app.timbre.core.i18n.settings_radio_home_clear
import dev.lscythe.app.timbre.core.i18n.settings_radio_home_no_match
import dev.lscythe.app.timbre.core.i18n.settings_radio_home_open_radio
import dev.lscythe.app.timbre.core.i18n.settings_radio_home_search
import dev.lscythe.app.timbre.core.i18n.settings_radio_home_sheet_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_radio_home_sheet_title
import dev.lscythe.app.timbre.core.ui.layout.SheetSearchField
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.domain.radio.RadioCity
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private val RadioSheetSurfaceColor = Color(0xFF141414)
private val RadioSheetRowColor = Color(0xFF1F1F1F)
private val RadioSheetBorderColor = Color(0xFF2B2B2B)
private val RadioSheetSubtleText = Color(0xFFA0A0A0)
private val RadioSheetMaxHeight = 620.dp
private val RadioSheetRowCorner = 18.dp
private val RadioSheetButtonCorner = 28.dp
private val RadioSheetFooterButtonHeight = 52.dp
private val RadioSheetDotSize = 8.dp
private val RadioSheetBadgeCorner = 999.dp
private val RadioSheetListSpacing = 8.dp
private val RadioSheetHorizontalPadding = 20.dp

private val RadioHomeSheetColors =
    TimbreDarkColorScheme.copy(
        background = RadioSheetSurfaceColor,
        surface = RadioSheetSurfaceColor,
        surfaceContainerLowest = RadioSheetRowColor,
        surfaceContainerHigh = RadioSheetBorderColor,
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RadioHomeCitySheet(
    cities: ImmutableList<RadioCity>,
    homeCity: RadioCity?,
    onSelectCity: (String?) -> Unit,
    onOpenRadio: () -> Unit,
    onDismiss: () -> Unit,
) {
    MaterialTheme(colorScheme = RadioHomeSheetColors) {
        CompositionLocalProvider(LocalTimbreDarkTheme provides true) {
            TimbreBottomSheet(
                onDismissRequest = onDismiss,
                containerColor = RadioSheetSurfaceColor,
                contentColor = Color.White,
            ) {
                RadioHomeCitySheetBody(
                    cities = cities,
                    homeCity = homeCity,
                    onSelectCity = onSelectCity,
                    onOpenRadio = onOpenRadio,
                    onDismiss = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun RadioHomeCitySheetBody(
    cities: ImmutableList<RadioCity>,
    homeCity: RadioCity?,
    onSelectCity: (String?) -> Unit,
    onOpenRadio: () -> Unit,
    onDismiss: () -> Unit,
) {
    val listState = rememberLazyListState()
    val searchState = rememberTextFieldState()
    val query = searchState.text.toString()
    val shownCities =
        remember(cities, homeCity, query) { cities.withHomeFirst(homeCity).matchingSearch(query) }
    LaunchedEffect(query) { listState.scrollToItem(0) }
    TrackScrollJank(scrollableState = listState, stateName = "settings:radio_home_cities")

    Column(
        modifier =
            Modifier.fillMaxWidth().heightIn(max = RadioSheetMaxHeight).navigationBarsPadding(),
    ) {
        RadioHomeSheetHeader(onDismiss = onDismiss)
        SheetSearchField(
            searchState = searchState,
            placeholder = stringResource(I18nRes.string.settings_radio_home_search),
            modifier =
                Modifier.padding(
                    horizontal = RadioSheetHorizontalPadding,
                    vertical = TimbreSpacing.ExtraSmall,
                ),
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
            contentPadding =
                PaddingValues(
                    horizontal = RadioSheetHorizontalPadding,
                    vertical = TimbreSpacing.Small,
                ),
            verticalArrangement = Arrangement.spacedBy(RadioSheetListSpacing),
        ) {
            if (shownCities.isEmpty() && query.isNotBlank()) {
                item(key = "no_match", contentType = "no_match") {
                    Text(
                        text = stringResource(I18nRes.string.settings_radio_home_no_match),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RadioSheetSubtleText,
                    )
                }
            }
            items(
                items = shownCities,
                key = { city -> city.id },
                contentType = { "radio_city" },
            ) { city ->
                RadioCityRow(
                    city = city,
                    isSelected = city.id == homeCity?.id,
                    onClick = { onSelectCity(city.id) },
                )
            }
        }
        RadioHomeSheetFooter(
            hasSelection = homeCity != null,
            onClear = { onSelectCity(null) },
            onOpenRadio = onOpenRadio,
        )
    }
}

@Composable
private fun RadioHomeSheetHeader(onDismiss: () -> Unit) {
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = RadioSheetHorizontalPadding)
                .padding(top = TimbreSpacing.ExtraSmall, bottom = TimbreSpacing.Small),
        verticalArrangement = Arrangement.spacedBy(TimbreSpacing.ExtraSmall),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(I18nRes.string.settings_bento_radio_home_eyebrow),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        ),
                    color = RadioSheetSubtleText,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(I18nRes.string.settings_radio_home_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SheetCloseButton(onClick = onDismiss)
        }
        Text(
            text = stringResource(I18nRes.string.settings_radio_home_sheet_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = RadioSheetSubtleText,
        )
    }
}

@Composable
private fun RadioCityRow(
    city: RadioCity,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val border =
        if (isSelected) {
            BorderStroke(width = 1.dp, color = accentColor)
        } else {
            BorderStroke(width = 1.dp, color = RadioSheetBorderColor)
        }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(RadioSheetRowCorner),
        color = RadioSheetRowColor,
        contentColor = Color.White,
        border = border,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = TimbreSpacing.Medium, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = city.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = city.country,
                    style = MaterialTheme.typography.labelSmall,
                    color = RadioSheetSubtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isSelected) {
                RadioHomeSelectedBadge(accentColor = accentColor)
            }
        }
    }
}

@Composable
private fun RadioHomeSelectedBadge(accentColor: Color) {
    Row(
        modifier =
            Modifier.clip(RoundedCornerShape(RadioSheetBadgeCorner))
                .background(RadioSheetBorderColor)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(RadioSheetDotSize).clip(CircleShape).background(accentColor),
        )
        Text(
            text = stringResource(I18nRes.string.settings_radio_home_badge),
            style =
                MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
private fun RadioHomeSheetFooter(
    hasSelection: Boolean,
    onClear: () -> Unit,
    onOpenRadio: () -> Unit,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = RadioSheetHorizontalPadding, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasSelection) {
            Surface(
                onClick = onClear,
                shape = RoundedCornerShape(RadioSheetButtonCorner),
                color = RadioSheetBorderColor,
                contentColor = Color.White,
                modifier = Modifier.height(RadioSheetFooterButtonHeight),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(I18nRes.string.settings_radio_home_clear),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }
        }
        Surface(
            onClick = onOpenRadio,
            shape = RoundedCornerShape(RadioSheetButtonCorner),
            color = Color.White,
            contentColor = RadioSheetSurfaceColor,
            modifier = Modifier.weight(1f).height(RadioSheetFooterButtonHeight),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(I18nRes.string.settings_radio_home_open_radio),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }
    }
}
