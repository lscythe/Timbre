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

package dev.lscythe.app.timbre.feature.player.audiodetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bit_perfect_subtitle
import dev.lscythe.app.timbre.core.i18n.player_audio_details_bit_perfect_title
import dev.lscythe.app.timbre.core.i18n.player_audio_details_copy
import dev.lscythe.app.timbre.core.i18n.player_audio_details_guide_title
import dev.lscythe.app.timbre.core.i18n.player_audio_details_title
import dev.lscythe.app.timbre.core.ui.PixelSheetDragHandle
import dev.lscythe.app.timbre.core.ui.PlayingIndicator
import dev.lscythe.app.timbre.feature.player.nowplaying.SheetTitleHeader
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private val DetailsSheetCornerRadius = 28.dp
private val DetailsCardCornerRadius = 22.dp
private val DetailsHorizontalPadding = 20.dp
private val DetailsBottomPadding = 28.dp
private val DetailsSectionSpacing = 18.dp
private val HeroCardPadding = 20.dp
private val HeroInnerSpacing = 8.dp
private val HeroCaptionLetterSpacing = 1.2.sp
private val HeroIndicatorSize = 16.dp
private val HeroIndicatorSpacing = 8.dp
private val ToggleCardHorizontalPadding = 18.dp
private val ToggleCardVerticalPadding = 14.dp
private val ToggleRowSpacing = 14.dp
private val GuideCardPadding = 18.dp
private val GuideItemSpacing = 12.dp
private val GuideBadgeRadius = 8.dp
private val GuideBadgeHorizontalPadding = 8.dp
private val GuideBadgeVerticalPadding = 3.dp
private val CopyButtonHeight = 52.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AudioDetailsSheet(
    details: AudioDetailsUi,
    isPlaying: Boolean,
    isBitPerfectEnabled: Boolean,
    onToggleBitPerfectMode: (Boolean) -> Unit,
    onCopyDetails: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    @Suppress("DEPRECATION")
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape =
            RoundedCornerShape(
                topStart = DetailsSheetCornerRadius,
                topEnd = DetailsSheetCornerRadius,
            ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { PixelSheetDragHandle() },
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = DetailsHorizontalPadding,
                        end = DetailsHorizontalPadding,
                        bottom = DetailsBottomPadding,
                    ),
            verticalArrangement = Arrangement.spacedBy(DetailsSectionSpacing),
        ) {
            SheetTitleHeader(
                title = stringResource(I18nRes.string.player_audio_details_title),
                modifier = Modifier.fillMaxWidth(),
            )

            AudioDetailsHeroCard(
                isPlaying = isPlaying,
                status = details.heroStatus,
                headline = details.heroHeadline,
                description = details.heroDescription,
                modifier = Modifier.fillMaxWidth(),
            )

            BitPerfectToggleCard(
                isEnabled = isBitPerfectEnabled,
                onCheckedChange = onToggleBitPerfectMode,
                modifier = Modifier.fillMaxWidth(),
            )

            SignalPathSection(
                stages = details.signalPath,
                modifier = Modifier.fillMaxWidth(),
            )

            TelemetryCardsRow(
                bitrateTitle = details.bitrateTitle,
                bitrateValue = details.bitrateValue,
                bitrateCaption = details.bitrateCaption,
                deliveryValue = details.deliveryValue,
                deliveryCaption = details.deliveryCaption,
                modifier = Modifier.fillMaxWidth(),
            )

            OutputLevelMeterCard(
                isPlaying = isPlaying,
                modifier = Modifier.fillMaxWidth(),
            )

            FileSpecSection(
                specs = details.fileSpecs,
                modifier = Modifier.fillMaxWidth(),
            )

            AudioGuideCard(
                items = details.guideItems,
                modifier = Modifier.fillMaxWidth(),
            )

            val copyableSummary = details.copyableSummary.asString()
            Surface(
                onClick = {
                    clipboardManager.setText(AnnotatedString(copyableSummary))
                    onCopyDetails()
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().height(CopyButtonHeight),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(I18nRes.string.player_audio_details_copy),
                        style =
                            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioDetailsHeroCard(
    isPlaying: Boolean,
    status: UiText,
    headline: UiText,
    description: UiText,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(DetailsCardCornerRadius),
        color = MaterialTheme.colorScheme.onSurface,
        contentColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(HeroCardPadding),
            verticalArrangement = Arrangement.spacedBy(HeroInnerSpacing),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HeroIndicatorSpacing),
            ) {
                PlayingIndicator(
                    isPlaying = isPlaying,
                    modifier = Modifier.size(HeroIndicatorSize),
                )
                Text(
                    text = status.asString(),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = HeroCaptionLetterSpacing,
                        ),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                )
            }
            Text(
                text = headline.asString().uppercase(),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.surface,
            )
            Text(
                text = description.asString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
            )
        }
    }
}

@Composable
private fun BitPerfectToggleCard(
    isEnabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(DetailsCardCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(
                        horizontal = ToggleCardHorizontalPadding,
                        vertical = ToggleCardVerticalPadding,
                    ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ToggleRowSpacing),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(I18nRes.string.player_audio_details_bit_perfect_title),
                    style =
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(I18nRes.string.player_audio_details_bit_perfect_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = isEnabled, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun AudioGuideCard(
    items: ImmutableList<AudioGuideItemUi>,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(DetailsCardCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(GuideCardPadding),
            verticalArrangement = Arrangement.spacedBy(GuideItemSpacing),
        ) {
            AudioSectionCaption(
                text = stringResource(I18nRes.string.player_audio_details_guide_title),
            )
            items.forEachIndexed { index, item ->
                AudioGuideRow(item = item, modifier = Modifier.fillMaxWidth())
                if (index < items.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun AudioGuideRow(
    item: AudioGuideItemUi,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(GuideBadgeRadius),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Text(
                    text = item.token,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    modifier =
                        Modifier.padding(
                            horizontal = GuideBadgeHorizontalPadding,
                            vertical = GuideBadgeVerticalPadding,
                        ),
                )
            }
            Text(
                text = item.title.asString(),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = item.explanation.asString(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
